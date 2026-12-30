"use strict";
/* Super App cekirdegi: parcalari takar, calistirir, sonuclari gosterir. */
const CEKIRDEK = 2;
const $ = s => document.querySelector(s), ekran = $("#ekran"), ortu = $("#ortu");
const YOL = {
  dosya: "M14 3H6v18h12V7zM14 3v4h4M10 12v5M14 10v7", mikrofon: "M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3",
  kalem: "M4 20l1-4L16 5l3 3L8 19zM14 7l3 3", yazi: "M4 6h16M4 11h16M4 16h10", dil: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18",
  hoparlor: "M4 9v6h4l5 4V5L8 9zM16 9a4 4 0 0 1 0 6M18.5 6.5a8 8 0 0 1 0 11", indir: "M12 4v11M7 11l5 5 5-5M5 20h14", paylas: "M12 15V4M8 7l4-4 4 4M5 12v8h14v-8",
  geri: "M15 5l-7 7 7 7", arti: "M12 5v14M5 12h14", oynat: "M8 5l11 7-11 7z", dur: "M8 5v14M16 5v14", ayar: "M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4", cop: "M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13",
  tamam: "M5 12l5 5 9-10", carpi: "M6 6l12 12M18 6L6 18", parca: "M4 9h16v11H4zM7 9V6h3v3M14 9V6h3v3", saat: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2", kopya: "M9 9h11v11H9zM15 9V4H4v11h5", beyin: "M12 5a3 3 0 0 0-5.5 1.5A3 3 0 0 0 5 12a3 3 0 0 0 2 5 3 3 0 0 0 5 1zM12 5a3 3 0 0 1 5.5 1.5A3 3 0 0 1 19 12a3 3 0 0 1-2 5 3 3 0 0 1-5 1zM12 5v13", yenile: "M20 11a8 8 0 1 0-2 6M20 5v6h-6"
};
const simge = a => `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${YOL[a] || YOL.parca}"/></svg>`;
const kac = s => String(s).replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const sure = s => { s = Math.floor(s); const d = Math.floor(s / 60) % 60, h = Math.floor(s / 3600), p = n => String(n).padStart(2, "0"); return (h ? h + ":" : "") + p(d) + ":" + p(s % 60); };
const mb = b => (b / 1048576).toLocaleString("tr", { maximumFractionDigits: 1 }) + " MB";
const TUR = { ses: "ses", metin: "metin" };

/* ---- telefonla konusma ---- */
let no = 0;
const bekleyen = new Map();
function yerel(islem, veri = {}, ilerle) {
  return new Promise((ok, red) => {
    const id = (islem === "modelIndir" ? "m" : "i") + ++no;
    if (islem === "modelIndir") inen.istek = id;
    bekleyen.set(id, { ok, red, ilerle });
    Yerel.cagir(id, islem, JSON.stringify(veri));
  });
}
window.__yanit = (id, iyi, v) => { const b = bekleyen.get(id); if (!b) return; bekleyen.delete(id); iyi ? b.ok(v) : b.red(new Error(v)); };
window.__ilerleme = (id, y, m) => bekleyen.get(id)?.ilerle?.(y, m);
const oku = async (ad, yoksa) => { try { const m = await yerel("depoOku", { ad }); return m ? JSON.parse(m) : yoksa; } catch { return yoksa; } };
const yaz = (ad, v) => yerel("depoYaz", { ad, metin: JSON.stringify(v) });

let notZaman;
function not(m) { const n = $("#not"); n.textContent = m; n.classList.add("goster"); clearTimeout(notZaman); notZaman = setTimeout(() => n.classList.remove("goster"), 3200); }
const guvenli = f => async (...a) => { try { await f(...a); } catch (e) { not(e.message); } };

/* ---- durum ---- */
let D = { araclar: [], kurulu: {}, gecmis: [], tema: "sistem" };
let katalog = [], uzakVar = false;
let M = { tinyasr: {}, modeller: [] }, indirilen = [], cihaz = { bellek: 0, bos: 0 }, inen = null;
const kaydet = () => yaz("durum", D);
const parcaBul = id => D.kurulu[id];
const HAZIR = [
  { ad: "Özbekçe sesi yazıya dök", parcalar: [["ses-dosyasi"], ["sesten-metne", { dil: "uz-Latn" }]] },
  { ad: "Türkçe sesi yazıya dök", parcalar: [["ses-dosyasi"], ["sesten-metne", { dil: "tr" }]] },
  { ad: "Konuş, yazsın", parcalar: [["mikrofon"], ["sesten-metne", { dil: "tr" }], ["metin-paylas"]] }
];
const yeniId = () => "a" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
const takili = (id, ayar = {}) => ({ id, ayar: { ...Object.fromEntries((parcaBul(id)?.ayarlar || []).map(a => [a.id, a.varsayilan])), ...ayar } });

/* ---- parca kutusu ---- */
async function kur(m, uzak) {
  if (m.cekirdek > CEKIRDEK) throw new Error("Bu parça için uygulamayı güncelle.");
  const kod = await yerel(uzak ? "uzak" : "varlik", { ad: m.id + ".js", sha256: m.sha256 });
  await yerel("depoYaz", { ad: "parca-" + m.id, metin: kod });
  D.kurulu[m.id] = m;
  await kaydet();
}
async function kutuyuYenile() {
  const k = JSON.parse(await yerel("uzak", { ad: "katalog.json" }));
  katalog = k.parcalar;
  uzakVar = true;
  M = JSON.parse(await yerel("uzak", { ad: "modeller.json" }));
}

/* ---- calistirma ---- */
// Parca adi -> izin. "sor" izin istemez, cunku kullaniciya acikca sorulur.
const IZIN = { dosyaSec: "dosya", mikrofon: "mikrofon", sesMetin: "dinle", modelMetin: "dinle", cevir: "cevir", seslendir: "seslendir", metinKaydet: "kaydet", sesKaydet: "kaydet", paylas: "paylas", sor: null };
const ISCI = `
let n=0;const b=new Map();let f;
function bicimle(g,t){const p=(x,k=2)=>String(Math.floor(x)).padStart(k,"0");
const z=(s,v)=>p(s/3600)+":"+p(s/60%60)+":"+p(s%60)+(v?","+p(Math.round(s*1000)%1000,3):"");
const v=g.satirlar.some(x=>x.b!=null);
if(t==="srt"){if(!v)throw new Error("Altyazı için saniyeli metin gerekir.");return g.satirlar.map((x,i)=>(i+1)+"\\n"+z(x.b,1)+" --> "+z(Math.max(x.s,x.b+.3),1)+"\\n"+x.m+"\\n").join("\\n")}
return g.satirlar.map(x=>(t==="saniye"&&x.b!=null?"["+z(x.b)+"] ":"")+x.m).join("\\n")}
self.parca=x=>{f=x};
self.onmessage=async e=>{const d=e.data;
if(d.t==="yanit"){const k=b.get(d.id);b.delete(d.id);d.iyi?k[0](d.v):k[1](new Error(d.v));return}
const arac={paketler:d.paketler||[],bicimle,cagir:(islem,veri={})=>new Promise((o,r)=>{b.set(++n,[o,r]);postMessage({t:"cagir",id:n,islem,veri})})};
try{if(!f)throw new Error("Parça bozuk.");postMessage({t:"bitti",v:await f(d.girdi,d.ayar,arac)})}catch(x){postMessage({t:"hata",m:String(x&&x.message||x)})}};
`;
let kosan = null;
// Agir model uygulamayi kapatirsa sonraki acilista nedenini soyleyebilmek icin iz birakir.
async function modelleCoz(v, ilerle) {
  await yaz("model-izi", v.model);
  try { return await yerel("modelMetin", v, ilerle); }
  finally { yerel("depoSil", { ad: "model-izi" }).catch(() => {}); }
}
async function parcaCalistir(t, girdi, ilerle) {
  const m = parcaBul(t.id);
  if (!m) throw new Error("Bu parça kurulu değil: " + t.id);
  const kod = await yerel("depoOku", { ad: "parca-" + t.id });
  if (!kod) throw new Error(m.ad + " parçasını yeniden indir.");
  const url = URL.createObjectURL(new Blob([ISCI, "\n", kod], { type: "text/javascript" }));
  const w = new Worker(url);
  try {
    return await new Promise((ok, red) => {
      kosan.birak = () => red(new Error("Durduruldu."));
      w.onerror = e => { e.preventDefault(); red(new Error(m.ad + " parçası hata verdi.")); };
      w.onmessage = async e => {
        const d = e.data;
        if (d.t === "bitti") {
          if (d.v?.tur !== m.cikar) return red(new Error(m.ad + " parçası beklenen sonucu vermedi."));
          ok(d.v);
        } else if (d.t === "hata") red(new Error(d.m));
        else if (d.t === "cagir") {
          try {
            if (!Object.hasOwn(IZIN, d.islem) || (IZIN[d.islem] && !m.izinler.includes(IZIN[d.islem]))) throw new Error(m.ad + " parçasının buna izni yok.");
            const v = d.islem === "sor" ? await metinSor(d.veri) : d.islem === "mikrofon" ? await mikrofon() : d.islem === "modelMetin" ? await modelleCoz(d.veri, ilerle) : await yerel(d.islem, d.veri, ilerle);
            w.postMessage({ t: "yanit", id: d.id, iyi: true, v });
          } catch (x) { w.postMessage({ t: "yanit", id: d.id, iyi: false, v: x.message }); }
        }
      };
      w.postMessage({ t: "basla", girdi, ayar: t.ayar, paketler: m.paketler });
    });
  } finally { w.terminate(); URL.revokeObjectURL(url); }
}
async function calistir(arac) {
  if (kosan) return not("Başka bir araç çalışıyor.");
  kosan = { arac, adim: 0, yuzde: -1, mesaj: "Hazırlanıyor" };
  git("kosu");
  let deger = null;
  const sonSes = { dosya: null };
  yerel("servis", { acik: true }).catch(() => {});
  try {
    for (let i = 0; i < arac.parcalar.length; i++) {
      Object.assign(kosan, { adim: i, yuzde: -1, mesaj: "Çalışıyor" });
      kosuCiz();
      deger = await parcaCalistir(arac.parcalar[i], deger, (y, m) => { kosan.yuzde = y; kosan.mesaj = m; kosuCiz(); });
      if (deger.tur === "ses") sonSes.dosya = deger.dosya;
    }
    const k = { id: yeniId(), arac: arac.ad, baslik: deger.baslik || arac.ad, zaman: Date.now(), tur: deger.tur };
    await yaz("sonuc-" + k.id, { ...deger, ses: deger.tur === "ses" ? deger.dosya : deger.ses || null });
    D.gecmis.unshift(k);
    for (const e of D.gecmis.splice(200)) yerel("depoSil", { ad: "sonuc-" + e.id }).catch(() => {});
    await kaydet();
    kosan = null;
    git("sonuc", k.id);
  } catch (e) {
    kosan.hata = e.message;
    ortuKapat();
    if (sayfa.ad === "kosu") kosuCiz(); else { not(arac.ad + ": " + e.message); kosan = null; }
  } finally { if (!inen) yerel("servis", { acik: false }).catch(() => {}); }
}
function durdur() { Yerel.durdur(); kosan?.birak?.(); }

/* ---- alttan acilan pencereler ---- */
let ortuKapandi = null;
function tabaka(html, kapaninca) {
  ortuKapandi?.();
  ortu.innerHTML = `<div class="tabaka" role="dialog" aria-modal="true">${html}</div>`;
  ortu.hidden = false;
  ortuKapandi = kapaninca || null;
  return ortu.firstChild;
}
function ortuKapat() { if (ortu.hidden) return; ortu.hidden = true; ortu.innerHTML = ""; const f = ortuKapandi; ortuKapandi = null; f?.(); }
ortu.onclick = e => { if (e.target === ortu && !ortu.dataset.kilit) ortuKapat(); };
function secim(baslik, secenekler, secili) {
  return new Promise(ok => {
    const t = tabaka(`<h2>${kac(baslik)}</h2>` + secenekler.map((s, i) => `<button class="sec" data-i="${i}"><span>${kac(s.ad)}</span>${s.deger === secili ? simge("tamam") : ""}</button>`).join(""), () => ok(null));
    t.onclick = e => { const b = e.target.closest("[data-i]"); if (b) { const v = secenekler[b.dataset.i].deger; ok(v); ortuKapat(); } };
  });
}
function onayla(baslik, dugme) {
  return new Promise(ok => {
    const t = tabaka(`<h2>${kac(baslik)}</h2><div class="iki"><button class="dug" data-v="">Vazgeç</button><button class="dug ana" data-v="1">${kac(dugme)}</button></div>`, () => ok(false));
    t.onclick = e => { const b = e.target.closest("[data-v]"); if (b) { ok(!!b.dataset.v); ortuKapat(); } };
  });
}
function metinSor({ baslik, tek, uzun, deger = "" }) {
  return new Promise(ok => {
    const t = tabaka(`<h2 id="sb">${kac(baslik)}</h2>${tek ? '<input aria-labelledby="sb" maxlength="${uzun ? 300 : 60}">' : '<textarea aria-labelledby="sb"></textarea>'}<div class="iki" style="margin-top:12px"><button class="dug" data-v="">Vazgeç</button><button class="dug ana" data-v="1">Tamam</button></div>`, () => ok(null));
    const g = t.querySelector("input,textarea");
    g.value = deger;
    g.focus();
    t.onclick = e => { const b = e.target.closest("[data-v]"); if (b) { ok(b.dataset.v ? g.value : null); ortuKapat(); } };
  });
}
async function mikrofon() {
  await yerel("mikrofonBasla");
  return new Promise((ok, red) => {
    const bas = Date.now();
    let bitti = false;
    const son = async iptal => {
      if (bitti) return;
      bitti = true;
      clearInterval(z);
      delete ortu.dataset.kilit;
      try { ok(await yerel("mikrofonBitir", { iptal })); } catch (e) { red(e); }
    };
    ortu.dataset.kilit = 1;
    const t = tabaka(`<h2>Kaydediliyor</h2><div class="sayac">00:00</div><p class="soluk">Kayıt sırasında uygulamadan çıkma, telefon mikrofonu kapatabilir.</p><div class="iki"><button class="dug" data-v="">Vazgeç</button><button class="dug ana" data-v="1">Bitir</button></div>`, () => son(true));
    const s = t.querySelector(".sayac"), z = setInterval(() => s.textContent = sure((Date.now() - bas) / 1000), 250);
    t.onclick = e => { const b = e.target.closest("[data-v]"); if (b) { son(!b.dataset.v); ortuKapat(); } };
  });
}

/* ---- ekranlar ---- */
let sayfa = { ad: "araclar" }, taslak = null;
const ALT = [["araclar", "Araçlar", "parca"], ["kutu", "Parçalar", "indir"], ["modeller", "Modeller", "beyin"], ["gecmis", "Geçmiş", "saat"]];
function git(ad, veri) {
  if (sayfa.ad === "sonuc" && ad !== "sonuc") calDurdur();
  sayfa = { ad, veri };
  $("#alt").innerHTML = ALT.map(([a, y, s]) => `<button data-git="${a}" ${a === ad ? 'aria-current="page"' : ""}>${simge(s)}<span>${y}</span></button>`).join("");
  $("#alt").hidden = !ALT.some(a => a[0] === ad);
  ekran.scrollTop = 0;
  ({ araclar, kutu, gecmis, modeller: modelEkrani, kur: kurucu, kosu: kosuCiz, sonuc, ayarlar })[ad](veri);
}
$("#alt").onclick = e => { const b = e.target.closest("[data-git]"); if (b) git(b.dataset.git); };
const ust = (b, geri, sag = "") => `<header>${geri ? `<button class="yuv" data-e="geri" aria-label="Geri">${simge("geri")}</button>` : ""}<h1>${kac(b)}</h1>${sag}</header>`;
const yuv = (e, s, ad, ek = "") => `<button class="yuv" data-e="${e}" aria-label="${ad}" ${ek}>${simge(s)}</button>`;

function araclar() {
  ekran.innerHTML = ust("Araçlarım", false, yuv("ayarlar", "ayar", "Ayarlar")) +
    (kosan && !kosan.hata ? `<button class="arac" style="width:100%" data-e="kosuya"><span class="g"><b>${kac(kosan.arac.ad)}</b><span class="soluk">Çalışıyor, görmek için dokun</span></span></button>` : "") +
    (D.araclar.map(a => `<div class="arac"><span class="mini">${a.parcalar.map(p => `<i class="${parcaBul(p.id)?.cikar || ""}"></i>`).join("")}</span><button class="g" data-e="duzenle" data-id="${a.id}"><b>${kac(a.ad)}</b><span class="soluk">${a.parcalar.length} parça, düzenlemek için dokun</span></button><button class="cal" data-e="calistir" data-id="${a.id}" aria-label="${kac(a.ad)} aracını çalıştır">${simge("oynat")}</button></div>`).join("")
      || `<div class="bos">Henüz araç yok. Parçaları takıp ilk aracını kur.</div>`) +
    `<div class="aralik"><button class="dug ana" data-e="yeni">${simge("arti")}Yeni araç</button></div>`;
}
const sonTur = p => p.length ? parcaBul(p.at(-1).id)?.cikar : "";
const kok2 = d => d.split("-")[0];
function secenekler(a, t) {
  if (a.dinamik !== "modeller") return a.secenekler;
  return [...a.secenekler, ...indirilen.filter(m => m.diller.includes("*") || m.diller.includes(kok2(t.ayar.dil))).map(m => ({ deger: m.id, ad: m.ad }))];
}
const ayarYazi = t => (parcaBul(t.id)?.ayarlar || []).map(a => secenekler(a, t).find(s => s.deger === t.ayar[a.id])?.ad).filter(Boolean).join(", ");
function kurucu() {
  const p = taslak.parcalar, tur = sonTur(p);
  const uygun = Object.values(D.kurulu).sort((a, b) => (a.girer === tur ? 0 : 1) - (b.girer === tur ? 0 : 1));
  ekran.innerHTML = ust(taslak.ad || "Yeni araç", true, yuv("ad", "kalem", "Adını değiştir") + (taslak.id ? yuv("aracSil", "cop", "Aracı sil") : "")) +
    `<div class="yigin">${p.map((t, i) => { const m = parcaBul(t.id); return `<button class="blok ${m?.cikar || ""}" data-e="blok" data-i="${i}">${simge(m?.simge)}<span class="g"><b>${kac(m?.ad || t.id + " (kurulu değil)")}</b><small>${kac(ayarYazi(t))}</small></span>${m?.ayarlar?.length ? simge("ayar") : ""}</button>`; }).join("") || `<div class="bos">Önce mavi ya da sarı bir başlangıç parçası tak: ses dosyası, mikrofon veya metin.</div>`}</div>` +
    (p.length ? `<div class="iki" style="margin-top:14px"><button class="dug" data-e="cikar">Son parçayı çıkar</button><button class="dug ana" data-e="kaydetCalistir">${simge("oynat")}Çalıştır</button></div><div class="aralik"><button class="dug" data-e="aracKaydet">Aracı kaydet</button></div>` : "") +
    `<h2>${tur ? `Buraya uyan parçalar (${TUR[tur]} alanlar)` : "Başlangıç parçaları"}</h2><div class="kutu">` +
    uygun.map(m => `<button class="blok ${m.cikar} ${m.girer === tur ? "" : "soner"}" data-e="tak" data-id="${m.id}">${simge(m.simge)}<span class="g">${kac(m.ad)}</span></button>`).join("") + `</div>`;
}
function kosuCiz() {
  if (sayfa.ad !== "kosu") return;
  if (!kosan) return git("araclar");
  const a = kosan.arac;
  ekran.innerHTML = ust(a.ad, true) + `<div class="yigin">${a.parcalar.map((t, i) => { const m = parcaBul(t.id); return `<div class="blok ${m?.cikar || ""} ${i > kosan.adim ? "soner" : ""}">${simge(m?.simge)}<span class="g"><b>${kac(m?.ad || t.id)}</b><small>${i < kosan.adim ? "Bitti" : i === kosan.adim ? (kosan.hata ? "Durdu" : "Çalışıyor") : "Sırada"}</small></span>${i < kosan.adim ? simge("tamam") : ""}</div>`; }).join("")}</div>` +
    (kosan.hata ? `<div class="hata" role="alert">${kac(kosan.hata)}</div><div class="iki"><button class="dug" data-e="duzenle" data-id="${a.id || ""}">Düzenle</button><button class="dug ana" data-e="yeniden">Tekrar dene</button></div>`
      : `<div style="margin-top:22px">${kac(kosan.mesaj)}${kosan.yuzde >= 0 ? ` %${kosan.yuzde}` : ""}</div><div class="cizgi ${kosan.yuzde < 0 ? "belirsiz" : ""}"><i style="${kosan.yuzde >= 0 ? `width:${kosan.yuzde}%` : ""}"></i></div><p class="soluk">Ekranı kapatabilirsin, iş sürer. Uygulamayı son açılanlardan silme.</p><button class="dug" data-e="durdur">Durdur</button>`);
}
function kutu() {
  const hepsi = new Map([...katalog, ...Object.values(D.kurulu)].map(m => [m.id, m]));
  for (const m of katalog) hepsi.set(m.id, m);
  ekran.innerHTML = ust("Parça kutusu", false, yuv("kutuYenile", "yenile", "Yeni parçalara bak")) +
    `<p class="soluk">Mavi parçalar ses, sarı parçalar metin verir.</p>` + [...hepsi.values()].map(m => {
      const k = D.kurulu[m.id], yeni = k && m.surum > k.surum;
      return `<div class="satir"><span style="color:var(--${m.cikar})">${simge(m.simge)}</span><span class="g"><b>${kac(m.ad)}</b><br><span class="soluk">${kac(m.aciklama)}${m.kaynak ? " Kaynak: " + kac(m.kaynak) + "." : ""}</span></span>${!k || yeni ? `<button class="dug ana" style="width:auto" data-e="parcaKur" data-id="${m.id}">${yeni ? "Güncelle" : "İndir"}</button>` : yuv("parcaSil", "cop", kac(m.ad) + " parçasını kaldır", `data-id="${m.id}"`)}</div>`;
    }).join("");
}
function gecmis() {
  ekran.innerHTML = ust("Geçmiş") + (D.gecmis.map(k => `<div class="satir"><span style="color:var(--${k.tur})">${simge(k.tur === "ses" ? "hoparlor" : "yazi")}</span><button class="g" data-e="sonuc" data-id="${k.id}"><b>${kac(k.baslik)}</b><br><span class="soluk">${kac(k.arac)}, ${new Date(k.zaman).toLocaleString("tr", { day: "numeric", month: "long", hour: "2-digit", minute: "2-digit" })}</span></button>${yuv("gecmisSil", "cop", "Sil", `data-id="${k.id}"`)}</div>`).join("") || `<div class="bos">Çalıştırdığın araçların sonuçları burada durur.</div>`);
}
/* ---- modeller ---- */
const DILAD = { uz: "Özbekçe", tr: "Türkçe", ar: "Arapça", ru: "Rusça", en: "İngilizce", kk: "Kazakça", ky: "Kırgızca", tg: "Tacikçe", tk: "Türkmence", az: "Azerice", fa: "Farsça", uk: "Ukraynaca", zh: "Çince", ja: "Japonca", ko: "Korece" };
let modelDil = "uz";
const boyut = m => m.dosyalar.reduce((t, d) => t + d.boyut, 0);
const yer = b => b >= 1e9 ? (b / 1e9).toLocaleString("tr", { maximumFractionDigits: 1 }) + " GB" : Math.round(b / 1e6) + " MB";
const hizYazi = h => h >= 20 ? "çok hızlı" : h >= 7 ? "hızlı" : h >= 3 ? "orta hızda" : "yavaş";
const olcumYazi = o => o ? `Testte 100 kelimede ${Math.round(o.wer) || 1} hata, ${hizYazi(o.hiz)}` : "Bu dilde ölçülmedi";
const agir = m => m.bellek && cihaz.bellek && m.bellek > cihaz.bellek * .4;
async function modelYenile() { [indirilen, cihaz] = await Promise.all([yerel("modelListe"), yerel("cihaz")]); }
function modelEkrani(v) {
  if (v?.dil && DILAD[v.dil]) { modelDil = v.dil; delete v.dil; }
  const kendi = indirilen.filter(m => m.kendi), d = modelDil;
  const olan = M.modeller.filter(m => m.diller.includes(d));
  const sira = m => m.olcum[d]?.wer ?? 999;
  olan.sort((a, b) => sira(a) - sira(b));
  // Oneri: bu telefona agir gelmeyen, olculmus en az hatali model.
  const adaylar = [["tinyasr", M.tinyasr[d]?.wer ?? 999], ...olan.filter(m => !agir(m)).map(m => [m.id, sira(m)])].sort((a, b) => a[1] - b[1]);
  const oneri = adaylar[0][1] < 999 ? adaylar[0][0] : "";
  const kart = (id, ad, alt, acik, b, dugme, uyari = "") => `<div class="model"><b>${kac(ad)}</b>${id === oneri ? `<span class="oneri">${DILAD[d]} için önerilen</span>` : ""}<div class="soluk">${kac(acik)}</div><div class="soluk">${[b, alt].filter(Boolean).map(kac).join(" · ")}</div>${uyari ? `<div class="uyari">${uyari}</div>` : ""}${dugme}</div>`;
  const dugme = m => inen?.id === m.id ? `<div class="cizgi ${inen.yuzde < 0 ? "belirsiz" : ""}"><i style="width:${Math.max(0, inen.yuzde)}%"></i></div><div class="satirici"><span class="soluk" id="inenYazi">${kac(inen.mesaj)}${inen.yuzde >= 0 ? " %" + inen.yuzde : ""}</span><button class="dug kucuk" data-e="modelDur">Durdur</button></div>`
    : indirilen.some(x => x.id === m.id) ? `<div class="satirici"><span class="hazir">${simge("tamam")}Telefonda</span><button class="dug kucuk" data-e="modelSil" data-id="${m.id}">Sil</button></div>`
      : `<button class="dug" data-e="modelIndir" data-id="${m.id}">${simge("indir")}İndir, ${yer(boyut(m))}</button>`;
  const y = ekran.scrollTop;
  ekran.innerHTML = ust("Modeller", v?.taslaga, yuv("modelTazele", "yenile", "Yeni modellere bak")) +
    `<button class="dug" data-e="modelDil"><span style="flex:1;text-align:left">Konuşma dili: ${DILAD[d]}</span>${simge("dil")}</button>` +
    kart("tinyasr", "TinyASR", olcumYazi(M.tinyasr[d]), "Telegram'ın küçük modeli. Eski telefonlarda da çalışır. İlk kullanımda kendiliğinden iner.", "yaklaşık 35 MB", "") +
    olan.map(m => kart(m.id, m.ad, olcumYazi(m.olcum[d]), m.aciklama, "", dugme(m), agir(m) ? `Bu telefon için ağır: yaklaşık ${yer(m.bellek * 1e6)} bellek ister, telefonunda toplam ${yer(cihaz.bellek * 1e6)} var. Uygulama kapanabilir.` : "")).join("") +
    (kendi.length || inen?.model?.kendi ? `<h2>Kendi eklediklerin</h2>` + [...kendi, ...(inen?.model?.kendi ? [inen.model] : [])].map(m => kart(m.id, m.ad, "", m.depo, yer(boyut(m)), dugme(m))).join("") : "") +
    `<div class="aralik"><button class="dug" data-e="modelEkle">${simge("arti")}Kendi modelini ekle</button></div><p class="soluk">Hata sayıları 15 kısa okuma kaydıyla ölçüldü. Seminer gibi uzun ve gürültülü kayıtlarda hata artar. Hız, bilgisayarda ölçüldü ve modelleri birbiriyle karşılaştırmak içindir.</p>`;
  ekran.scrollTop = y;
}
async function modelIndir(m) {
  if (inen) return not("Önce süren indirme bitsin.");
  inen = { id: m.id, model: m, yuzde: -1, mesaj: "Başlıyor" };
  const ciz = () => { if (sayfa.ad === "modeller") modelEkrani(sayfa.veri); };
  ciz();
  if (!kosan) yerel("servis", { acik: true }).catch(() => {});
  try {
    await yerel("modelIndir", m, (y, ms) => {
      inen.yuzde = y; inen.mesaj = ms;
      const c = $(".model .cizgi"), z = $("#inenYazi");
      if (sayfa.ad !== "modeller" || !c || !z) return;
      c.classList.toggle("belirsiz", y < 0);
      c.firstChild.style.width = Math.max(0, y) + "%";
      z.textContent = ms + (y >= 0 ? " %" + y : "");
    });
    not(m.ad + " hazır. Sesten metne parçasının ayarından seç.");
  } catch (e) { not(e.message); }
  finally {
    inen = null;
    if (!kosan) yerel("servis", { acik: false }).catch(() => {});
    await modelYenile().catch(() => {});
    ciz();
  }
}
// Hugging Face deposundaki dosyalardan modelin turunu ve parcalarini bulur (araclar/model_olc.py ile ayni kural).
function modelTani(depo, surum, agac) {
  const f = agac.filter(a => a.type === "file" && !a.path.includes("test_wavs")), ad = depo.toLowerCase();
  const bul = k => f.filter(a => a.path.toLowerCase().match(k) && /\.(onnx|ort)$/.test(a.path)).sort((a, b) => (a.path.includes(".int8") ? 0 : 1) - (b.path.includes(".int8") ? 0 : 1) || a.path.length - b.path.length)[0];
  const tok = f.find(a => a.path.endsWith("tokens.txt")), e = bul(/encoder/), d = bul(/decoder/), j = bul(/joiner/), m = bul(/model/);
  const giga = /giga-?am|nemo|parakeet/.test(ad);
  let tur, rol;
  if (/qwen3/.test(ad)) {
    tur = "qwen3"; rol = { conv: bul(/conv/), encoder: e, decoder: d };
    for (const a of f) if (a.path.includes("tokenizer/")) rol["tk:" + a.path.split("/").pop()] = a;
  } else if (j) { tur = giga ? "nemo_transducer" : "transducer"; rol = { tokens: tok, encoder: e, decoder: d, joiner: j }; }
  else if (e && d) { tur = /whisper/.test(ad + e.path.toLowerCase()) ? "whisper" : /moonshine/.test(ad) ? "moonshine" : /cohere/.test(ad) ? "cohere" : ""; rol = { tokens: tok, encoder: e, decoder: d }; }
  else if (m) { tur = /sense-?voice/.test(ad) ? "sense_voice" : /omnilingual/.test(ad) ? "omnilingual" : /paraformer/.test(ad) ? "paraformer" : giga ? "nemo_ctc" : ""; rol = { tokens: tok, model: m }; }
  if (!tur || Object.values(rol).some(x => !x)) throw new Error("Bu depoda uygulamanın tanıdığı bir model yok. Adında sherpa-onnx geçen bir depo dene.");
  const dosyalar = Object.entries(rol).map(([r, a]) => ({ rol: r, yol: a.path, ad: (r.startsWith("tk:") ? "tokenizer/" : "") + a.path.split("/").pop(), boyut: a.size, sha256: a.lfs?.oid || "" }));
  for (const a of f) if (/\.(weights|data)$/.test(a.path) && Object.values(rol).some(x => a.path.includes(x.path.replace(/\.[^.]+$/, "")))) dosyalar.push({ rol: "ek" + dosyalar.length, yol: a.path, ad: a.path.split("/").pop(), boyut: a.size, sha256: a.lfs?.oid || "" });
  return { id: "kendi-" + ad.replace(/[^a-z0-9]+/g, "-").slice(0, 70).replace(/-$/, ""), ad: depo.split("/")[1].slice(0, 60), kendi: true, tur, diller: ["*"], olcum: {}, depo, surum, dosyalar };
}
let acikSonuc = null, calZaman = null;
async function sonuc(id) {
  const k = D.gecmis.find(x => x.id === id), v = await oku("sonuc-" + id, null);
  if (sayfa.ad !== "sonuc" || sayfa.veri !== id) return;
  if (!k || !v) { not("Sonuç bulunamadı."); return git("gecmis"); }
  acikSonuc = v;
  const zamanli = v.satirlar?.some(s => s.b != null);
  ekran.innerHTML = ust(k.baslik, true) + (v.ses ? `<div class="oynat"><button class="cal" data-e="oynat" aria-label="Oynat veya duraklat">${simge("oynat")}</button><div class="cizgi"><i></i></div><span class="soluk" id="an">00:00</span></div>` : "") +
    (v.satirlar ? `<div id="cumleler">${v.satirlar.map((s, i) => `<button class="cumle" data-e="cumle" data-i="${i}">${zamanli ? `<time>${s.b != null ? sure(s.b) : ""}</time>` : ""}<span dir="auto">${kac(s.m)}</span></button>`).join("")}</div>` : "") +
    `<div class="iki" style="margin-top:18px">${v.satirlar ? `<button class="dug" data-e="kopyala">${simge("kopya")}Kopyala</button><button class="dug" data-e="paylas">${simge("paylas")}Paylaş</button><button class="dug" data-e="kaydetTxt" style="grid-column:1/-1">${simge("indir")}Dosyaya kaydet</button>` : `<button class="dug" data-e="kaydetSes" style="grid-column:1/-1">${simge("indir")}Sesi kaydet</button>`}</div>`;
}
const duz = (v, z) => v.satirlar.map(s => (z && s.b != null ? `[${sure(s.b)}] ` : "") + s.m).join("\n");
function calDurdur() { clearInterval(calZaman); calZaman = null; if (acikSonuc?.ses) yerel("calDur").catch(() => {}); }
async function cal(saniye) {
  await yerel("cal", { dosya: acikSonuc.ses, saniye });
  clearInterval(calZaman);
  let onceki = null;
  calZaman = setInterval(async () => {
    const d = await yerel("calDurum");
    if (!d || sayfa.ad !== "sonuc" || d.dosya !== acikSonuc.ses) return;
    const b = $('[data-e="oynat"]');
    b.innerHTML = simge(d.caliyor ? "dur" : "oynat");
    b.dataset.caliyor = d.caliyor ? 1 : "";
    b.dataset.an = d.saniye;
    $(".oynat i").style.width = d.sure ? d.saniye / d.sure * 100 + "%" : 0;
    $("#an").textContent = sure(d.saniye);
    const i = (acikSonuc.satirlar || []).findLastIndex(s => s.b != null && s.b <= d.saniye + .05);
    if (i !== onceki) {
      $(".cumle.calan")?.classList.remove("calan");
      const c = $(`.cumle[data-i="${i}"]`);
      c?.classList.add("calan");
      if (c && d.caliyor && onceki !== null) c.scrollIntoView({ block: "center" });
      onceki = i;
    }
    if (!d.caliyor) { clearInterval(calZaman); calZaman = null; }
  }, 250);
}
const TEMA = [{ deger: "sistem", ad: "Telefonla aynı" }, { deger: "koyu", ad: "Koyu" }, { deger: "acik", ad: "Açık" }];
async function ayarlar() {
  const l = await yerel("paketListe");
  if (sayfa.ad !== "ayarlar") return;
  const ad = id => { const p = Object.values(D.kurulu).flatMap(m => (m.paketler || []).map(x => [x, m])).find(([x]) => x.id === id); return p ? p[0].diller.map(d => p[1].ayarlar[0].secenekler.find(s => s.deger === d)?.ad).join(", ") : id; };
  ekran.innerHTML = ust("Ayarlar", true) + `<button class="satir" data-e="tema"><span class="g">Görünüm</span><span class="soluk">${TEMA.find(t => t.deger === D.tema).ad}</span></button><h2>İnen dil paketleri</h2>` +
    (l.map(p => `<div class="satir"><span class="g">${kac(ad(p.id))}<br><span class="soluk">${mb(p.boyut)}</span></span>${yuv("paketSil", "cop", "Paketi sil", `data-id="${p.id}"`)}</div>`).join("") || `<p class="soluk">Henüz yok. Sesten metne parçasını ilk çalıştırdığında iner.</p>`);
}
const karanlik = matchMedia("(prefers-color-scheme: dark)");
function temaUygula() {
  const koyu = D.tema === "sistem" ? karanlik.matches : D.tema === "koyu";
  document.documentElement.classList.toggle("acik", !koyu);
  yerel("tema", { koyu, zemin: koyu ? "#14161B" : "#F3F4F6" }).catch(() => {});
}
karanlik.onchange = temaUygula;

/* ---- dokunuslar ---- */
async function taslakKaydet() {
  if (!taslak.ad) {
    const ad = await metinSor({ baslik: "Araca bir ad ver", tek: true, deger: taslak.parcalar.map(p => parcaBul(p.id)?.ad).join(" + ").slice(0, 60) });
    if (!ad?.trim()) return null;
    taslak.ad = ad.trim();
  }
  const y = structuredClone(taslak);
  if (!y.id) { y.id = taslak.id = yeniId(); D.araclar.unshift(y); } else D.araclar[D.araclar.findIndex(a => a.id === y.id)] = y;
  await kaydet();
  return y;
}
const E = {
  geri: () => geriGit(),
  ayarlar: () => git("ayarlar"),
  yeni: () => { taslak = { ad: "", parcalar: [] }; git("kur"); },
  kosuya: () => git("kosu"),
  duzenle: b => { const a = D.araclar.find(x => x.id === b.dataset.id); if (kosan?.hata) kosan = null; if (!a) return git("araclar"); taslak = structuredClone(a); git("kur"); },
  calistir: b => calistir(structuredClone(D.araclar.find(x => x.id === b.dataset.id))),
  yeniden: () => { const a = kosan.arac; kosan = null; return calistir(a); },
  durdur,
  tak: b => {
    const m = parcaBul(b.dataset.id), tur = sonTur(taslak.parcalar);
    if (m.girer !== tur) return not(!tur ? "Önce bir başlangıç parçası tak." : !m.girer ? "Başlangıç parçası yalnızca en üste takılır." : `Bu parça ${TUR[m.girer]} ister, üstteki parça ${TUR[tur]} veriyor.`);
    taslak.parcalar.push(takili(m.id));
    const y = ekran.scrollTop; kurucu(); ekran.scrollTop = y;
    if (m.ayarlar?.length) return blokAyar(taslak.parcalar.length - 1);
  },
  blok: b => blokAyar(+b.dataset.i),
  cikar: () => { taslak.parcalar.pop(); kurucu(); },
  ad: async () => { const a = await metinSor({ baslik: "Aracın adı", tek: true, deger: taslak.ad }); if (a?.trim()) { taslak.ad = a.trim(); kurucu(); } },
  aracKaydet: async () => { if (await taslakKaydet()) { not("Araç kaydedildi."); git("araclar"); } },
  kaydetCalistir: async () => { const a = await taslakKaydet(); if (a) await calistir(structuredClone(a)); },
  aracSil: async () => { if (await onayla("Bu araç silinsin mi?", "Sil")) { D.araclar = D.araclar.filter(a => a.id !== taslak.id); await kaydet(); git("araclar"); } },
  modelDil: async () => { const s = await secim("Konuşma dili", Object.entries(DILAD).map(([deger, ad]) => ({ deger, ad })), modelDil); if (s) { modelDil = s; ekran.scrollTop = 0; modelEkrani(sayfa.veri); } },
  modelIndir: async b => {
    const m = M.modeller.find(x => x.id === b.dataset.id);
    if (agir(m) && !await onayla("Bu model telefonuna ağır gelebilir. Yine de insin mi?", "İndir")) return;
    if (boyut(m) > 3e8 && !agir(m) && !await onayla(`${m.ad}, ${yer(boyut(m))} indirecek. Wi-Fi kullanman iyi olur.`, "İndir")) return;
    return modelIndir(m);
  },
  modelDur: () => { if (inen?.istek) Yerel.biriniDurdur(inen.istek); },
  modelSil: async b => { if (kosan && !kosan.hata) return not("Önce çalışan araç bitsin."); if (await onayla("Bu model telefondan silinsin mi?", "Sil")) { await yerel("modelSil", { id: b.dataset.id }); await modelYenile(); modelEkrani(sayfa.veri); } },
  modelTazele: async () => { not("Model listesine bakılıyor"); await kutuyuYenile(); if (sayfa.ad === "modeller") modelEkrani(sayfa.veri); not("Model listesi güncel."); },
  modelEkle: async () => {
    if (inen) return not("Önce süren indirme bitsin.");
    const g = await metinSor({ baslik: "Hugging Face bağlantısını yapıştır", tek: true, uzun: true });
    const depo = g?.trim().match(/^(?:https?:\/\/huggingface\.co\/)?([\w.-]+\/[\w.-]+)/)?.[1];
    if (!g) return;
    if (!depo) throw new Error("Bağlantı şöyle olmalı: huggingface.co/isim/model");
    not("Depoya bakılıyor");
    const h = await yerel("hfBak", { depo }), m = modelTani(h.depo, h.surum, h.agac);
    if (indirilen.some(x => x.id === m.id)) return not("Bu model zaten telefonda.");
    if (await onayla(`${m.ad} (${m.tur}, ${yer(boyut(m))}) bulundu. Uygulamada denenmemiş bir model, bozuksa uygulama kapanabilir. İnsin mi?`, "İndir")) return modelIndir(m);
  },
  kutuYenile: async () => { not("Parça kutusuna bakılıyor"); await kutuyuYenile(); if (sayfa.ad === "kutu") kutu(); not("Parça kutusu güncel."); },
  parcaKur: async b => { b.textContent = "İniyor"; try { await kur(katalog.find(m => m.id === b.dataset.id), uzakVar); not("Parça kuruldu."); } finally { if (sayfa.ad === "kutu") kutu(); } },
  parcaSil: async b => {
    const id = b.dataset.id, k = D.araclar.filter(a => a.parcalar.some(p => p.id === id)).length;
    if (!await onayla(k ? `Bu parça ${k} aracında kullanılıyor, o araçlar çalışmaz. Kaldırılsın mı?` : "Parça kaldırılsın mı?", "Kaldır")) return;
    delete D.kurulu[id]; await yerel("depoSil", { ad: "parca-" + id }); await kaydet(); kutu();
  },
  sonuc: b => git("sonuc", b.dataset.id),
  gecmisSil: async b => { if (!await onayla("Bu sonuç silinsin mi?", "Sil")) return; const id = b.dataset.id; await yerel("depoSil", { ad: "sonuc-" + id }); D.gecmis = D.gecmis.filter(k => k.id !== id); await kaydet(); gecmis(); },
  oynat: b => b.dataset.caliyor ? yerel("calDur") : cal(b.dataset.an ? -1 : 0),
  cumle: b => { const s = acikSonuc.satirlar[b.dataset.i]; if (acikSonuc.ses && s.b != null) return cal(s.b); },
  kopyala: async () => { await yerel("kopyala", { metin: duz(acikSonuc) }); not("Kopyalandı."); },
  paylas: () => yerel("paylas", { ad: acikSonuc.baslik, metin: duz(acikSonuc) }),
  kaydetTxt: async () => {
    const z = acikSonuc.satirlar.some(s => s.b != null) ? await secim("Nasıl kaydedilsin?", [{ deger: "d", ad: "Düz metin" }, { deger: "z", ad: "Saniyeli metin" }]) : "d";
    if (!z) return;
    await yerel("metinKaydet", { ad: acikSonuc.baslik + ".txt", metin: duz(acikSonuc, z === "z") }); not("İndirilenler/SuperApp klasörüne kaydedildi.");
  },
  kaydetSes: async () => { await yerel("sesKaydet", { dosya: acikSonuc.ses, ad: acikSonuc.baslik }); not("İndirilenler/SuperApp klasörüne kaydedildi."); },
  tema: async () => { const t = await secim("Görünüm", TEMA, D.tema); if (t) { D.tema = t; temaUygula(); await kaydet(); ayarlar(); } },
  paketSil: async b => { if (kosan && !kosan.hata) return not("Önce çalışan araç bitsin."); if (await onayla("Dil paketi silinsin mi? Gerekince yeniden iner.", "Sil")) { await yerel("paketSil", { id: b.dataset.id }); ayarlar(); } }
};
async function blokAyar(i) {
  const t = taslak.parcalar[i], m = parcaBul(t.id);
  for (const a of m?.ayarlar || []) {
    const l = secenekler(a, t);
    if (!l.some(s => s.deger === t.ayar[a.id])) t.ayar[a.id] = a.varsayilan;
    if (a.dinamik) l.push({ deger: "+", ad: "Başka model indir" });
    const v = await secim(a.ad, l, t.ayar[a.id]);
    if (v === "+") return git("modeller", { dil: kok2(t.ayar.dil), taslaga: true });
    if (v === null) break;
    t.ayar[a.id] = v;
  }
  if (sayfa.ad === "kur") { const y = ekran.scrollTop; kurucu(); ekran.scrollTop = y; }
}
ekran.onclick = guvenli(async e => { const b = e.target.closest("[data-e]"); if (b) await E[b.dataset.e](b); });
function geriGit() {
  if (!ortu.hidden) { if (!ortu.dataset.kilit) ortuKapat(); return true; }
  if (sayfa.ad === "araclar") return false;
  if (sayfa.ad === "kosu" && kosan?.hata) kosan = null;
  if (sayfa.ad === "modeller" && sayfa.veri?.taslaga) git("kur");
  else git(sayfa.ad === "sonuc" ? "gecmis" : "araclar");
  return true;
}
window.__geri = geriGit;

(async () => {
  katalog = JSON.parse(await yerel("varlik", { ad: "katalog.json" })).parcalar;
  const kayitli = await oku("durum", null);
  if (kayitli) D = { ...D, ...kayitli };
  // Uygulamayla gelen parcalar ilk acilista ve yeni surumlerinde kendiliginden kurulur; kullanicinin kaldirdigi geri gelmez.
  for (const m of katalog) if (!kayitli || (D.kurulu[m.id] && D.kurulu[m.id].surum < m.surum)) await kur(m, false);
  if (!kayitli) { D.araclar = HAZIR.map(h => ({ id: yeniId(), ad: h.ad, parcalar: h.parcalar.map(p => takili(...p)) })); await kaydet(); }
  M = JSON.parse(await yerel("varlik", { ad: "modeller.json" }));
  await modelYenile();
  temaUygula();
  git("araclar");
  const iz = await oku("model-izi", null);
  if (iz) {
    await yerel("depoSil", { ad: "model-izi" });
    const ad = indirilen.find(m => m.id === iz)?.ad || "Model";
    const t = tabaka(`<h2>${kac(ad)} çalışırken uygulama kapandı</h2><p>Kapatan sen değilsen model bu telefona ağır gelmiş olabilir. Daha küçük bir model veya TinyASR dene.</p><button class="dug ana">Tamam</button>`);
    t.querySelector("button").onclick = ortuKapat;
  }
})().catch(e => { ekran.textContent = "Uygulama açılamadı: " + e.message; });
