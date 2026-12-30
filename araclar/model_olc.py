#!/usr/bin/env python3
"""GitHub'da calisir. hazirla: FLEURS'tan ornek kayit alir. <id>: modeli indirir, olcer, sonuc/<id>.json yazar."""
import hashlib, json, os, re, resource, sys, tarfile, time, unicodedata, urllib.request, wave
from pathlib import Path
import numpy as np

KOK = Path(__file__).resolve().parent
FL = {"uz": "uz_uz", "tr": "tr_tr", "ar": "ar_eg", "ru": "ru_ru"}
ADET = 15

def ac(u):
    for i in range(4):
        try: return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "SuperApp"}), timeout=120)
        except urllib.error.HTTPError as e:
            if e.code in (401, 403, 404): raise
        except OSError: pass
        time.sleep(5 * (i + 1))
    raise SystemExit("ulasilamadi: " + u)

def hazirla():
    import soundfile as sf
    for d, f in FL.items():
        t = "https://huggingface.co/datasets/google/fleurs/resolve/main/data/" + f
        satir = {x.split("\t")[1]: x.split("\t")[2] for x in ac(t + "/test.tsv").read().decode().splitlines() if x.count("\t") >= 3}
        h = Path("ses") / d; h.mkdir(parents=True, exist_ok=True)
        liste = []
        with tarfile.open(fileobj=ac(t + "/audio/test.tar.gz"), mode="r|gz") as a:
            for m in a:
                ad = Path(m.name).name
                if ad not in satir: continue
                (h / ad).write_bytes(a.extractfile(m).read())
                s, hz = sf.read(h / ad, dtype="float32"); assert hz == 16000
                s.tofile(h / (ad + ".f32")); (h / ad).unlink()
                liste.append([ad + ".f32", satir[ad], len(s) / hz])
                if len(liste) >= ADET: break
        (h / "liste.json").write_text(json.dumps(liste, ensure_ascii=False))
        print(d, len(liste), round(sum(x[2] for x in liste)), "sn")

def duz(s, d):
    s = unicodedata.normalize("NFKC", s)
    if d == "tr": s = s.replace("I", "ı").replace("İ", "i")
    s = s.lower().replace("i̇", "i").replace("ё", "е")
    s = re.sub(r"[ʻʼ'‘’`´ʿʾ]", "", s)
    if d == "uz":
        for a, b in (("ş", "sh"), ("ç", "ch"), ("ö", "o"), ("ğ", "g")): s = s.replace(a, b)
    if d == "ar": s = re.sub(r"[\u064b-\u065f\u0670\u0640]", "", s); s = re.sub("[أإآ]", "ا", s)
    return re.sub(r"[^\w\s]", " ", s).replace("_", " ").split()

def mesafe(a, b):
    o = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        y = [i]
        for j, z in enumerate(b, 1): y.append(min(o[j] + 1, y[-1] + 1, o[j - 1] + (x != z)))
        o = y
    return o[-1]

def roller(ad, tur):
    """Dosya adlarindan rol -> dosya. Uygulamadaki 'kendi modelini ekle' ayni kurali kullanir."""
    ad = [a for a in ad if "test_wavs" not in a and not a.startswith(".")]
    def bul(*k):
        l = [a for a in ad if re.search(k[0], a.lower()) and a.endswith((".onnx", ".ort"))]
        l.sort(key=lambda a: (".int8" not in a, len(a)))
        return l[0] if l else None
    r = {}
    t = [a for a in ad if a.endswith("tokens.txt")]
    if t: r["tokens"] = t[0]
    if tur in ("nemo_ctc", "omnilingual", "sense_voice"): r["model"] = bul("model")
    elif tur == "nemo_transducer": r.update(encoder=bul("encoder"), decoder=bul("decoder"), joiner=bul("joiner"))
    elif tur in ("whisper", "cohere"): r.update(encoder=bul("encoder"), decoder=bul("decoder"))
    elif tur == "moonshine": r.update(encoder=bul("encoder"), decoder=bul("decoder"))
    elif tur == "qwen3":
        r.update(conv=bul("conv"), encoder=bul("encoder"), decoder=bul("decoder"))
        for a in ad:
            if "tokenizer/" in a: r["tk:" + a.split("/")[-1]] = a
    for k, v in r.items():
        if not v: raise SystemExit(f"rol bulunamadi: {k}: {ad}")
    return r

def olc(id):
    m = next(x for x in json.loads((KOK / "model-kaynak.json").read_text()) if x["id"] == id)
    for depo in m["depo"]:
        try: b = json.load(ac("https://huggingface.co/api/models/" + depo)); break
        except urllib.error.HTTPError as e: print(depo, e.code)
    else: raise SystemExit("depo yok")
    surum = b["sha"]
    agac = json.load(ac(f"https://huggingface.co/api/models/{depo}/tree/{surum}?recursive=1"))
    for a in agac: print(a.get("size"), a["path"])
    r = roller([a["path"] for a in agac if a["type"] == "file"], m["tur"])
    # .onnx yanindaki agirlik dosyalari
    ek = [a["path"] for a in agac if a["path"].endswith((".weights", ".data")) and any(v.rsplit(".", 1)[0] in a["path"] for v in r.values())]
    for i, p in enumerate(ek): r[f"ek{i}"] = p
    k = Path("model"); dosyalar = []
    for rol, yol in r.items():
        h = k / (("tokenizer/" if rol.startswith("tk:") else "") + Path(yol).name)
        h.parent.mkdir(parents=True, exist_ok=True)
        o, n = hashlib.sha256(), 0
        with ac(f"https://huggingface.co/{depo}/resolve/{surum}/{yol}") as g, open(h, "wb") as c:
            while t := g.read(1 << 20): c.write(t); o.update(t); n += len(t)
        dosyalar.append({"rol": rol, "yol": yol, "ad": str(h.relative_to(k)), "boyut": n, "sha256": o.hexdigest()})
    y = {d["rol"]: str(k / d["ad"]) for d in dosyalar}
    import sherpa_onnx as so
    R, n = so.OfflineRecognizer, 4
    def kur(d):
        t = m["tur"]
        if t == "whisper": return R.from_whisper(encoder=y["encoder"], decoder=y["decoder"], tokens=y["tokens"], language=d, num_threads=n)
        if t == "nemo_ctc": return R.from_nemo_ctc(model=y["model"], tokens=y["tokens"], num_threads=n)
        if t == "nemo_transducer": return R.from_transducer(encoder=y["encoder"], decoder=y["decoder"], joiner=y["joiner"], tokens=y["tokens"], model_type="nemo_transducer", num_threads=n)
        if t == "omnilingual": return R.from_omnilingual_asr_ctc(model=y["model"], tokens=y["tokens"], num_threads=n)
        if t == "sense_voice": return R.from_sense_voice(model=y["model"], tokens=y["tokens"], language="", use_itn=True, num_threads=n)
        if t == "cohere": return R.from_cohere_transcribe(encoder=y["encoder"], decoder=y["decoder"], tokens=y["tokens"], language=d, num_threads=n)
        if t == "moonshine": return R.from_moonshine_v2(encoder=y["encoder"], decoder=y["decoder"], tokens=y["tokens"], num_threads=n)
        if t == "qwen3": return R.from_qwen3_asr(conv_frontend=y["conv"], encoder=y["encoder"], decoder=y["decoder"], tokenizer=str(k / "tokenizer"), num_threads=n, max_new_tokens=256)
    def coz(d, liste):
        q = kur(d)
        for f, _, _ in liste:
            s = q.create_stream(); s.accept_waveform(16000, np.fromfile(f"ses/{d}/{f}", dtype=np.float32)); q.decode_stream(s)
            yield s.result.text, len(s.result.timestamps)
    yaz(m, coz, {"depo": depo, "surum": surum, "lisans": (b.get("cardData") or {}).get("license"), "dosyalar": dosyalar})

def tiny():
    import subprocess
    m = {"id": "tinyasr", "diller": list(FL)}
    P = {"uz": ("uz", "uz-Latn"), "tr": ("tr-az", "tr"), "ar": ("ar", "ar"), "ru": ("en-ru-uk", "ru")}
    def coz(d, liste):
        for f, _, _ in liste:
            c = subprocess.run(["./h", f"tiny/{P[d][0]}.tzf", P[d][1], f"ses/{d}/{f}"], capture_output=True, text=True, check=True).stdout
            yield " ".join(w["text"].strip() for l in c.splitlines() if l.startswith("[") for w in json.loads(l)), 1
    yaz(m, coz, {})

def yaz(m, coz, ek):
    s = {"id": m["id"], **ek, "olcum": {}}
    for d in FL:
        if d not in m["diller"]: continue
        liste = json.loads(Path(f"ses/{d}/liste.json").read_text()); hata = top = 0; t0 = time.time(); ornek = []
        try:
            for (f, ref, sn), (c, zaman) in zip(liste, coz(d, liste)):
                a, b = duz(ref, d), duz(c, d); hata += mesafe(a, b); top += len(a)
                if len(ornek) < 2: ornek.append([ref, c, zaman])
        except Exception as e: print(d, "HATA", repr(e)); continue
        gec = time.time() - t0
        s["olcum"][d] = {"wer": round(100 * hata / top, 1), "hiz": round(sum(x[2] for x in liste) / gec, 1)}
        print(d, s["olcum"][d]); [print("  R:", o[0], "\n  C:", o[1], "| zaman:", o[2]) for o in ornek]
    s["bellek"] = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss // 1024
    Path("sonuc").mkdir(exist_ok=True); Path(f"sonuc/{m['id']}.json").write_text(json.dumps(s, ensure_ascii=False))
    print("SONUC", json.dumps({k: v for k, v in s.items() if k != "dosyalar"}, ensure_ascii=False))

a = sys.argv[1]
hazirla() if a == "hazirla" else tiny() if a == "tinyasr" else olc(a)
