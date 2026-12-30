package uz.fastbest.superapp;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Inen ses modelleri: her biri kendi klasorunde, "tamam" dosyasi yazilinca kullanilabilir. */
final class Modeller {
    private final File kok;
    Modeller(File kok) { this.kok = kok; kok.mkdirs(); }

    static String ad(String a) throws Hata {
        if (!a.matches("(tokenizer/)?[A-Za-z0-9][A-Za-z0-9._-]{0,120}")) throw new Hata("Model dosyasının adı hatalı.");
        return a;
    }
    File klasor(String id) throws Hata {
        if (!id.matches("[a-z0-9-]{1,80}")) throw new Hata("Model adı hatalı.");
        return new File(kok, id);
    }

    void indir(JSONObject m, Is is) throws Exception {
        File k = klasor(m.getString("id")), tamam = new File(k, "tamam");
        String depo = m.getString("depo"), surum = m.getString("surum");
        if (!depo.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+") || !surum.matches("[0-9a-f]{40}")) throw new Hata("Model adresi hatalı.");
        JSONArray d = m.getJSONArray("dosyalar");
        long toplam = 0, biten = 0;
        for (int i = 0; i < d.length(); i++) {
            JSONObject x = d.getJSONObject(i);
            toplam += x.getLong("boyut");
            File f = new File(k, ad(x.getString("ad")));
            File y = new File(f.getPath() + ".yarim");
            biten += f.exists() ? f.length() : y.length();
        }
        if (kok.getUsableSpace() < toplam - biten + 300_000_000L)
            throw new Hata("Yeterli boş alan yok. " + (toplam - biten + 300_000_000L) / 1_000_000 + " MB boşluk gerekiyor.");
        tamam.delete();
        long once = 0;
        for (int i = 0; i < d.length(); i++) {
            JSONObject x = d.getJSONObject(i);
            File f = new File(k, ad(x.getString("ad")));
            File ust = f.getParentFile();
            if (!ust.isDirectory() && !ust.mkdirs()) throw new Hata("Klasör açılamadı.");
            String yol = "https://huggingface.co/" + depo + "/resolve/" + surum + "/" + android.net.Uri.encode(x.getString("yol"), "/");
            Indirici.buyuk(yol, x.optString("sha256"), x.getLong("boyut"), f, once, toplam, is);
            once += x.getLong("boyut");
        }
        Files.write(tamam.toPath(), m.toString().getBytes(StandardCharsets.UTF_8));
    }

    JSONArray liste() throws IOException, JSONException {
        JSONArray a = new JSONArray();
        File[] l = kok.listFiles();
        if (l != null) for (File k : l) {
            File t = new File(k, "tamam");
            if (t.exists()) a.put(new JSONObject(new String(Files.readAllBytes(t.toPath()), StandardCharsets.UTF_8)));
        }
        return a;
    }
    JSONObject bul(String id) throws Exception {
        File t = new File(klasor(id), "tamam");
        if (!t.exists()) throw new Hata("Seçilen model telefonda yok. Modeller ekranından indir.");
        return new JSONObject(new String(Files.readAllBytes(t.toPath()), StandardCharsets.UTF_8));
    }
    void sil(String id) throws Hata { sil(klasor(id)); }
    private static void sil(File f) {
        File[] l = f.listFiles();
        if (l != null) for (File x : l) sil(x);
        f.delete();
    }
}
