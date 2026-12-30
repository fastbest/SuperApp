#!/usr/bin/env python3
"""Parca dosyalarinin basindaki tanimlardan katalog.json uretir. --denetle: yalnizca guncel mi bakar."""
import hashlib, json, re, sys
from pathlib import Path

K = Path(__file__).resolve().parent.parent / "app/src/main/assets/web/parcalar"
IZIN = {"dosya", "mikrofon", "dinle", "cevir", "seslendir", "kaydet", "paylas"}
liste = []
for f in sorted(K.glob("*.js")):
    ham = f.read_bytes()
    e = re.match(r"/\*PARCA\n(.*?)\n\*/", ham.decode(), re.S)
    if not e: sys.exit(f"{f.name}: PARCA tanimi yok")
    m = json.loads(e[1])
    if m["id"] != f.stem: sys.exit(f"{f.name}: id dosya adiyla ayni olmali")
    if m["girer"] not in ("", "ses", "metin") or m["cikar"] not in ("ses", "metin"): sys.exit(f"{f.name}: tur hatali")
    if set(m["izinler"]) - IZIN: sys.exit(f"{f.name}: bilinmeyen izin")
    for a in m.get("ayarlar", []):
        if a["varsayilan"] not in [s["deger"] for s in a["secenekler"]]: sys.exit(f"{f.name}: {a['id']} varsayilani yok")
    m["sha256"] = hashlib.sha256(ham).hexdigest()
    liste.append(m)
# Model listesi: elle yazilan tanim + GitHub'daki olcum
A = K.parents[5] / "araclar"
olc = {o["id"]: o for o in json.loads((A / "olcumler.json").read_text())}
modeller = []
for m in json.loads((A / "model-kaynak.json").read_text()):
    o = olc.get(m["id"])
    if not o or not o.get("dosyalar"): print("atlandi (olculmedi):", m["id"]); continue
    modeller.append({**{k: m[k] for k in ("id", "ad", "yapan", "aciklama", "tur", "diller")}, "depo": o["depo"], "surum": o["surum"],
                     # Olculmeyen modelde bellek, dosya boyundan tahmin edilir
                     "bellek": o["bellek"] if o["olcum"] else sum(d["boyut"] for d in o["dosyalar"]) * 2 // 10**6, "olcum": o["olcum"], "dosyalar": o["dosyalar"]})
mhedef = K / "modeller.json"
myeni = json.dumps({"tinyasr": olc["tinyasr"]["olcum"], "modeller": modeller}, ensure_ascii=False, indent=1) + "\n"
if "--denetle" in sys.argv:
    if not mhedef.exists() or mhedef.read_text() != myeni: sys.exit("modeller.json eski")
else: mhedef.write_text(myeni); print(len(modeller), "model")
yeni = json.dumps({"surum": 1, "parcalar": liste}, ensure_ascii=False, indent=1) + "\n"
hedef = K / "katalog.json"
if "--denetle" in sys.argv:
    if not hedef.exists() or hedef.read_text() != yeni: sys.exit("katalog.json eski: python3 araclar/katalog.py calistir")
    print(len(liste), "parca, katalog guncel")
else:
    hedef.write_text(yeni)
    print(len(liste), "parca yazildi")
