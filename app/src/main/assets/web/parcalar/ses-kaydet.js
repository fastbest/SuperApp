/*PARCA
{
 "id": "ses-kaydet",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Sesi kaydet",
 "aciklama": "Sesi İndirilenler/SuperApp klasörüne kaydeder.",
 "simge": "indir",
 "girer": "ses",
 "cikar": "ses",
 "izinler": [
  "kaydet"
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  await arac.cagir("sesKaydet", { dosya: girdi.dosya, ad: girdi.baslik });
  return girdi;
});
