"""Sanal telefonda gercek APK denemesi: acilis, TinyASR, sherpa modelleri, durdurma. WebView hata ayiklama kapisindan calisir."""
import json, subprocess, sys, time, urllib.request, wave
import websocket
P = "uz.fastbest.superapp"
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=300, **k).stdout.strip()
adb("install", "-r", "SuperApp.apk"); adb("logcat", "-c")
print(adb("shell", "getprop", "ro.product.cpu.abilist"))
adb("shell", "am", "start", "-W", "-n", P + "/.MainActivity")
for i in range(40):
    time.sleep(3); pid = adb("shell", "pidof", P)
    if pid and f"webview_devtools_remote_{pid}" in adb("shell", "cat", "/proc/net/unix"): break
else: print(adb("logcat", "-d", "-t", "300")); sys.exit("uygulama acilmadi")
adb("forward", "tcp:9333", f"localabstract:webview_devtools_remote_{pid}")
time.sleep(5)
w = websocket.create_connection(json.load(urllib.request.urlopen("http://127.0.0.1:9333/json"))[0]["webSocketDebuggerUrl"], suppress_origin=True, timeout=900)
n = 0
def js(k):
    global n; n += 1
    w.send(json.dumps({"id": n, "method": "Runtime.evaluate", "params": {"expression": f"(async()=>{{{k}}})()", "awaitPromise": True, "returnByValue": True}}))
    while True:
        c = json.loads(w.recv())
        if c.get("id") == n:
            r = c["result"]
            return "HATA " + r["exceptionDetails"]["exception"].get("description", "")[:300] if "exceptionDetails" in r else r["result"].get("value")
def resim(ad):
    with open(ad, "wb") as f: subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
print("ekran:", js("return document.querySelector('h1')?.textContent + ' | ' + document.body.innerText.slice(0,200)"))
subprocess.run(["mkdir", "-p", "resim"]); resim("resim/1.png")
import numpy as np
kotu = []
def ses(d, k):
    l = json.load(open(f"ses/{d}/liste.json"))[:3]
    x = np.concatenate([np.concatenate([np.fromfile(f"ses/{d}/{a[0]}", dtype=np.float32), np.zeros(16000, np.float32)]) for a in l])
    with wave.open("x.wav", "wb") as v: v.setnchannels(1); v.setsampwidth(2); v.setframerate(16000); v.writeframes((x.clip(-1, 1) * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", "x.wav", "-ar", "44100", "-ac", "2", "x." + k], check=True)
    ad = f"00000000-0000-0000-0000-0000000000{d}".replace("uz", "01").replace("tr", "02").replace("ar", "03").replace("ru", "04") + "." + k
    adb("push", "x." + k, "/data/local/tmp/" + ad); adb("shell", f"run-as {P} cp /data/local/tmp/{ad} files/dosya/{ad}")
    return ad, " ".join(a[1] for a in l)
def dene(d, dil, model, k="mp3"):
    ad, ref = ses(d, k); t = time.time()
    if model != "tinyasr": print(model, "indirme:", js(f"const m=M.modeller.find(x=>x.id==='{model}');await modelIndir(m);return indirilen.map(x=>x.id).join()"), round(time.time() - t), "sn"); t = time.time()
    c = js(f"kosan={{}};try{{const v=await parcaCalistir({{id:'sesten-metne',ayar:{{dil:'{dil}',model:'{model}'}}}},{{tur:'ses',dosya:'{ad}',baslik:'x'}},()=>{{}});return v.satirlar.map(s=>'['+s.b.toFixed(1)+'-'+s.s.toFixed(1)+'] '+s.m).join('\\n')}}finally{{kosan=null}}")
    print("==", model, d, k, round(time.time() - t), "sn\n", c, "\nREF", ref)
    if not c or c.startswith("HATA"): kotu.append(model + " " + d)
def guvenli(*a, **k):
    try: dene(*a, **k)
    except Exception as e:
        print("COKTU", a, repr(e)); time.sleep(4)
        print(adb("shell", "logcat -d -b crash,main | grep -E 'DEBUG|F libc|AndroidRuntime|sherpa|lowmemory|am_kill|SuperApp|onnx' | tail -70"))
        sys.exit("cokme")
X86 = "x86" in sys.argv
if not X86: dene("uz", "uz-Latn", "tinyasr")
for z in (("ar", "ar", "moonshine-ar"), ("ru", "ru", "gigaam-ru"), ("tr", "tr", "whisper-tiny"), ("uz", "uz-Latn", "omni-300m"), ("uz", "uz-Latn", "gigaam-uz"), ("uz", "uz-Latn", "gigaam-coklu")): guvenli(*z)
print("ceviri:", js("return JSON.stringify(await yerel('cevir',{kaynak:'tr',hedef:'en',metinler:['Merhaba, bugün hava çok güzel.']}))"))
print("seslendir:", js("return JSON.stringify(await yerel('seslendir',{dil:'en',metin:'Hello world',hiz:1}))"))
print("kaydet:", js("return JSON.stringify(await yerel('metinKaydet',{ad:'a.txt',metin:'x'}))"), adb("shell", "ls", "/sdcard/Download/SuperApp"))
print("depo:", js("await kutuyuYenile();return katalog.length+' parca '+M.modeller.length+' model'"))
print("hf:", js("const h=await yerel('hfBak',{depo:'csukuangfj/sherpa-onnx-whisper-base'});const m=modelTani(h.depo,h.surum,h.agac);return m.tur+' '+m.dosyalar.map(d=>d.ad).join()"))
print("sil:", js("await yerel('modelSil',{id:'gigaam-coklu'});await modelYenile();return indirilen.map(x=>x.id).join()"))
js("git('modeller')"); time.sleep(1); resim("resim/2.png")
print("pid ayni mi:", pid == adb("shell", "pidof", P))
print(adb("shell", f"logcat -d | grep -E 'AndroidRuntime|SuperApp|FATAL|DEBUG  ' | tail -40"))
sys.exit("BASARISIZ: " + ", ".join(kotu) if kotu else 0)
