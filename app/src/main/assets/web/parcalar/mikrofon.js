/*PARCA
{
 "id": "mikrofon",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Mikrofon",
 "aciklama": "Sesini kaydeder.",
 "simge": "mikrofon",
 "girer": "",
 "cikar": "ses",
 "izinler": [
  "mikrofon"
 ]
}
*/
parca(async (girdi, ayar, arac) => {
  const d = await arac.cagir("mikrofon");
  if (!d) throw new Error("Kayıt iptal edildi.");
  return { tur: "ses", dosya: d.dosya, baslik: d.ad };
});
