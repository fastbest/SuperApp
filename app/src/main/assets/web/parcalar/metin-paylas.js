/*PARCA
{
 "id": "metin-paylas",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Metni paylaş",
 "aciklama": "Metni Telegram gibi başka bir uygulamaya gönderir.",
 "simge": "paylas",
 "girer": "metin",
 "cikar": "metin",
 "izinler": [
  "paylas"
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  await arac.cagir("paylas", { ad: girdi.baslik, metin: arac.bicimle(girdi, "txt") });
  return girdi;
});
