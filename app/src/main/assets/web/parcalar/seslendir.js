/*PARCA
{
 "id": "seslendir",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Metni seslendir",
 "aciklama": "Telefonun kendi sesiyle okur ve ses dosyası yapar.",
 "simge": "hoparlor",
 "girer": "metin",
 "cikar": "ses",
 "izinler": [
  "seslendir"
 ],
 "ayarlar": [
  {
   "id": "dil",
   "ad": "Okuma dili",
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
     "deger": "uz",
     "ad": "Özbekçe"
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
     "deger": "de",
     "ad": "Almanca"
    },
    {
     "deger": "fr",
     "ad": "Fransızca"
    }
   ],
   "varsayilan": "auto"
  },
  {
   "id": "hiz",
   "ad": "Hız",
   "secenekler": [
    {
     "deger": "0.75",
     "ad": "Yavaş"
    },
    {
     "deger": "1",
     "ad": "Normal"
    },
    {
     "deger": "1.25",
     "ad": "Hızlı"
    }
   ],
   "varsayilan": "1"
  }
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  const dil = ayar.dil === "auto" ? girdi.dil : ayar.dil;
  if (!dil) throw new Error("Metnin dili bilinmiyor. Seslendirme parçasının ayarından seç.");
  const metin = girdi.satirlar.map(x => x.m).join("\n");
  const d = await arac.cagir("seslendir", { metin, dil: dil.split("-")[0], hiz: Number(ayar.hiz) });
  return { tur: "ses", dosya: d.dosya, baslik: girdi.baslik };
});
