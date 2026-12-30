/*PARCA
{
 "id": "metin-kaydet",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Metni kaydet",
 "aciklama": "İndirilenler/SuperApp klasörüne dosya olarak kaydeder.",
 "simge": "indir",
 "girer": "metin",
 "cikar": "metin",
 "izinler": [
  "kaydet"
 ],
 "ayarlar": [
  {
   "id": "bicim",
   "ad": "Dosya biçimi",
   "secenekler": [
    {
     "deger": "txt",
     "ad": "Düz metin (.txt)"
    },
    {
     "deger": "saniye",
     "ad": "Saniyeli metin (.txt)"
    },
    {
     "deger": "srt",
     "ad": "Altyazı (.srt)"
    }
   ],
   "varsayilan": "txt"
  }
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  await arac.cagir("metinKaydet", { ad: girdi.baslik + (ayar.bicim === "srt" ? ".srt" : ".txt"), metin: arac.bicimle(girdi, ayar.bicim) });
  return girdi;
});
