/*PARCA
{
 "id": "ses-dosyasi",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Ses dosyası",
 "aciklama": "Telefondan ses veya video seçer.",
 "simge": "dosya",
 "girer": "",
 "cikar": "ses",
 "izinler": [
  "dosya"
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  const d = await arac.cagir("dosyaSec");
  if (!d) throw new Error("Dosya seçilmedi.");
  return { tur: "ses", dosya: d.dosya, baslik: d.ad };
});
