/*PARCA
{
 "id": "ceviri",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Çeviri",
 "aciklama": "Metni başka dile çevirir. İnternetsiz çalışır, diller bir kez iner. Özbekçe henüz yok.",
 "simge": "dil",
 "girer": "metin",
 "cikar": "metin",
 "izinler": [
  "cevir"
 ],
 "ayarlar": [
  {
   "id": "kaynak",
   "ad": "Hangi dilden",
   "secenekler": [
    {
     "deger": "auto",
     "ad": "Metnin dili"
    },
    {
     "deger": "tr",
     "ad": "Türkçe"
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
     "deger": "ar",
     "ad": "Arapça"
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
     "deger": "de",
     "ad": "Almanca"
    },
    {
     "deger": "fr",
     "ad": "Fransızca"
    },
    {
     "deger": "es",
     "ad": "İspanyolca"
    },
    {
     "deger": "it",
     "ad": "İtalyanca"
    },
    {
     "deger": "zh",
     "ad": "Çince"
    },
    {
     "deger": "ko",
     "ad": "Korece"
    },
    {
     "deger": "ja",
     "ad": "Japonca"
    },
    {
     "deger": "hi",
     "ad": "Hintçe"
    },
    {
     "deger": "ur",
     "ad": "Urduca"
    },
    {
     "deger": "id",
     "ad": "Endonezce"
    }
   ],
   "varsayilan": "auto"
  },
  {
   "id": "hedef",
   "ad": "Hangi dile",
   "secenekler": [
    {
     "deger": "tr",
     "ad": "Türkçe"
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
     "deger": "ar",
     "ad": "Arapça"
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
     "deger": "de",
     "ad": "Almanca"
    },
    {
     "deger": "fr",
     "ad": "Fransızca"
    },
    {
     "deger": "es",
     "ad": "İspanyolca"
    },
    {
     "deger": "it",
     "ad": "İtalyanca"
    },
    {
     "deger": "zh",
     "ad": "Çince"
    },
    {
     "deger": "ko",
     "ad": "Korece"
    },
    {
     "deger": "ja",
     "ad": "Japonca"
    },
    {
     "deger": "hi",
     "ad": "Hintçe"
    },
    {
     "deger": "ur",
     "ad": "Urduca"
    },
    {
     "deger": "id",
     "ad": "Endonezce"
    }
   ],
   "varsayilan": "tr"
  }
 ],
 "kaynak": "Google ML Kit"
}
*/
parca(async (girdi, ayar, arac) => {
  const kaynak = ayar.kaynak === "auto" ? girdi.dil : ayar.kaynak;
  if (!kaynak) throw new Error("Metnin dili bilinmiyor. Çeviri parçasının ayarından seç.");
  if (kaynak.startsWith("uz")) throw new Error("Çevrimdışı çeviri Özbekçeyi desteklemiyor.");
  const c = await arac.cagir("cevir", { kaynak, hedef: ayar.hedef, metinler: girdi.satirlar.map(x => x.m) });
  return { ...girdi, dil: ayar.hedef, satirlar: girdi.satirlar.map((x, i) => ({ ...x, m: c[i] })) };
});
