/*PARCA
{
 "id": "metin-yaz",
 "surum": 1,
 "cekirdek": 1,
 "ad": "Metin yaz",
 "aciklama": "Elle yazar veya yapıştırırsın.",
 "simge": "kalem",
 "girer": "",
 "cikar": "metin",
 "izinler": []
}
*/
parca(async (girdi, ayar, arac) => {
  const m = await arac.cagir("sor", { baslik: "Metni yaz veya yapıştır" });
  if (!m || !m.trim()) throw new Error("Metin yazılmadı.");
  const satirlar = m.split(/\n+/).map(x => x.trim()).filter(Boolean).map(x => ({ m: x }));
  return { tur: "metin", satirlar, baslik: satirlar[0].m.slice(0, 40) };
});
