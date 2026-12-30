/*PARCA
{
 "id": "sesten-metne",
 "surum": 2,
 "cekirdek": 2,
 "ad": "Sesten metne",
 "aciklama": "Konuşmayı saniyeleriyle yazıya döker. İnternetsiz çalışır. Modelini kendin seçersin.",
 "simge": "yazi",
 "girer": "ses",
 "cikar": "metin",
 "izinler": [
  "dinle"
 ],
 "ayarlar": [
  {
   "id": "dil",
   "ad": "Konuşma dili",
   "secenekler": [
    {
     "deger": "uz-Latn",
     "ad": "Özbekçe (Latin)"
    },
    {
     "deger": "uz-Cyrl",
     "ad": "Özbekçe (Kiril)"
    },
    {
     "deger": "uz-Latin-Russian",
     "ad": "Özbekçe ve Rusça karışık"
    },
    {
     "deger": "tr",
     "ad": "Türkçe"
    },
    {
     "deger": "ar",
     "ad": "Arapça"
    },
    {
     "deger": "ru",
     "ad": "Rusça"
    },
    {
     "deger": "en",
     "ad": "İngilizce"
    },
    {
     "deger": "az",
     "ad": "Azerice"
    },
    {
     "deger": "kk",
     "ad": "Kazakça"
    },
    {
     "deger": "ky",
     "ad": "Kırgızca"
    },
    {
     "deger": "tg",
     "ad": "Tacikçe"
    },
    {
     "deger": "tk",
     "ad": "Türkmence"
    },
    {
     "deger": "fa",
     "ad": "Farsça"
    },
    {
     "deger": "uk",
     "ad": "Ukraynaca"
    },
    {
     "deger": "zh",
     "ad": "Çince"
    },
    {
     "deger": "ja",
     "ad": "Japonca"
    },
    {
     "deger": "ko",
     "ad": "Korece"
    }
   ],
   "varsayilan": "uz-Latn"
  },
  {
   "id": "model",
   "ad": "Model",
   "dinamik": "modeller",
   "secenekler": [
    {
     "deger": "tinyasr",
     "ad": "TinyASR"
    }
   ],
   "varsayilan": "tinyasr"
  }
 ],
 "paketler": [
  {
   "id": "uz",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/uz.tzf.gz",
   "sha256": "525696fb30a35ca5adb5615faec55553f451b9c2aa5401b33fa15bec2ae833b6",
   "boyut": 34192850,
   "diller": [
    "uz-Latn",
    "uz-Cyrl",
    "uz-Latin-Russian"
   ]
  },
  {
   "id": "tr-az",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tr-az.tzf.gz",
   "sha256": "84120b4649fa4d0d44888ef149d03cac9e4cdfd895d3dd17739f07cc63c85f67",
   "boyut": 31313514,
   "diller": [
    "tr",
    "az"
   ]
  },
  {
   "id": "ar",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/ar.tzf.gz",
   "sha256": "5fe1ead077de58c3ad899b9ca8f25bf64797872ca8f8a380d41a8ed927e8cbb4",
   "boyut": 31288207,
   "diller": [
    "ar"
   ]
  },
  {
   "id": "en-ru-uk",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/en-ru-uk.tzf.gz",
   "sha256": "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53",
   "boyut": 33400935,
   "diller": [
    "ru",
    "en",
    "uk"
   ]
  },
  {
   "id": "kk-ky",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/kk-ky.tzf.gz",
   "sha256": "8cebf29c2f128fbbeed46a93681f47303dc80d0418a723671ba56fe2c2da1f06",
   "boyut": 37766871,
   "diller": [
    "kk",
    "ky"
   ]
  },
  {
   "id": "tg",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tg.tzf.gz",
   "sha256": "33eaf337b15c98673606e8865be06aa5847c329aed16fd623ac80cdf46592785",
   "boyut": 36742404,
   "diller": [
    "tg"
   ]
  },
  {
   "id": "tk",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tk.tzf.gz",
   "sha256": "17c8a03f92f6a80f3d20536fea81b685b8fe801f7b2226c767cf0f27fb27c967",
   "boyut": 36778359,
   "diller": [
    "tk"
   ]
  },
  {
   "id": "fa",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/fa.tzf.gz",
   "sha256": "aaec798b1752cac92070a21f76ade1eb5773d118990345006f92891978a81514",
   "boyut": 35815700,
   "diller": [
    "fa"
   ]
  },
  {
   "id": "zh",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/zh.tzf.gz",
   "sha256": "5c381dab6ed388ac485c957835e3fe0d67edaebf00c98163b0666dabab478eea",
   "boyut": 37248441,
   "diller": [
    "zh"
   ]
  },
  {
   "id": "ja",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/ja.tzf.gz",
   "sha256": "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7",
   "boyut": 38764152,
   "diller": [
    "ja"
   ]
  },
  {
   "id": "ko",
   "url": "https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/ko.tzf.gz",
   "sha256": "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0",
   "boyut": 37771646,
   "diller": [
    "ko"
   ]
  }
 ],
 "kaynak": "TinyASR ve Modeller ekranındaki modeller"
}
*/
parca(async (girdi, ayar, arac) => {
  const tiny = !ayar.model || ayar.model === "tinyasr";
  const satirlar = [];
  if (tiny) {
    const paket = arac.paketler.find(p => p.diller.includes(ayar.dil));
    if (!paket) throw new Error("Bu dilin paketi yok.");
    const sozler = await arac.cagir("sesMetin", { dosya: girdi.dosya, dil: ayar.dil, paket });
    let s = null;
    // Kelimeler; cümle sonunda, uzun duraklamada veya satır çok uzayınca bölünür.
    for (const k of sozler) {
      const t = (k.text || "").trim();
      if (!t) continue;
      if (s && (k.start - s.s > 1.2 || (/[.!?؟。…]["”»)]?$/.test(s.m) && s.m.length > 12) || s.m.length > 220)) s = null;
      if (!s) satirlar.push(s = { m: t, b: k.start, s: k.end });
      else { s.m += (k.join ? "" : " ") + t; s.s = k.end; }
    }
    // TinyASR Özbekçeyi yeni alfabeyle yazar; yaygın yazıma çevrilir.
    if (ayar.dil.startsWith("uz-Lat")) {
      const Y = { ş: "sh", Ş: "Sh", ç: "ch", Ç: "Ch", ö: "o‘", Ö: "O‘", ğ: "g‘", Ğ: "G‘" };
      for (const x of satirlar) x.m = x.m.replace(/[şŞçÇöÖğĞ]/g, h => Y[h]);
    }
  } else {
    const l = await arac.cagir("modelMetin", { dosya: girdi.dosya, dil: ayar.dil.split("-")[0], model: ayar.model });
    for (const k of l) satirlar.push({ m: k.text, b: k.start, s: k.end });
  }
  if (!satirlar.length) throw new Error("Bu kayıtta konuşma bulunamadı.");
  return { tur: "metin", satirlar, dil: ayar.dil, ses: girdi.dosya, baslik: girdi.baslik };
});
