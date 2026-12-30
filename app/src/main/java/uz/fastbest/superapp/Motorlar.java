package uz.fastbest.superapp;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Parcalarin kullandigi agir isler: ses tanima, ceviri, seslendirme, kaydetme. */
final class Motorlar {
    private final Context b;
    final File dosyalar, paketler;
    final Modeller modeller;
    private TextToSpeech tts;

    Motorlar(Context c) {
        b = c;
        dosyalar = new File(c.getFilesDir(), "dosya");
        paketler = new File(c.getFilesDir(), "paket");
        dosyalar.mkdirs();
        paketler.mkdirs();
        modeller = new Modeller(new File(c.getFilesDir(), "model"));
    }

    void eskileriSil() {
        File[] l = dosyalar.listFiles();
        long sinir = System.currentTimeMillis() - 3 * 24 * 3600 * 1000L;
        if (l != null) for (File f : l) if (f.lastModified() < sinir) f.delete();
        l = paketler.listFiles();
        if (l != null) for (File f : l) if (f.getName().endsWith(".yarim")) f.delete();
    }

    File yeni(String uzanti) { return new File(dosyalar, UUID.randomUUID() + "." + uzanti); }

    File dosya(String id) throws Hata {
        if (!id.matches("[0-9a-f-]{36}\\.[a-z0-9]{1,5}")) throw new Hata("Dosya bulunamadı.");
        File f = new File(dosyalar, id);
        if (!f.exists()) throw new Hata("Ses dosyası artık telefonda yok.");
        return f;
    }

    JSONObject iceAl(Uri u) throws Exception {
        ContentResolver r = b.getContentResolver();
        String ad = "ses";
        long boyut = -1;
        try (android.database.Cursor c = r.query(u, new String[]{"_display_name", "_size"}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                if (!c.isNull(0)) ad = c.getString(0);
                if (!c.isNull(1)) boyut = c.getLong(1);
            }
        }
        if (boyut > 0 && dosyalar.getUsableSpace() < boyut + 100_000_000L) throw new Hata("Telefonda yeterli boş alan yok.");
        int n = ad.lastIndexOf('.');
        String uz = n > 0 ? ad.substring(n + 1).toLowerCase(Locale.ROOT) : "bin";
        if (!uz.matches("[a-z0-9]{1,5}")) uz = "bin";
        File f = yeni(uz);
        try (InputStream g = r.openInputStream(u); OutputStream c = new FileOutputStream(f)) {
            if (g == null) throw new Hata("Dosya açılamadı.");
            kopyala(g, c);
        } catch (IOException e) { f.delete(); throw new Hata("Dosya okunamadı."); }
        return new JSONObject().put("dosya", f.getName()).put("ad", n > 0 ? ad.substring(0, n) : ad);
    }

    static void kopyala(InputStream g, OutputStream c) throws IOException {
        byte[] t = new byte[65536];
        for (int n; (n = g.read(t)) > 0; ) c.write(t, 0, n);
    }

    /* ---------- sesten metne ---------- */

    JSONArray sesMetin(JSONObject v, Is is) throws Exception {
        File ses = dosya(v.getString("dosya"));
        JSONObject p = v.getJSONObject("paket");
        String url = p.getString("url"), ad = p.getString("id");
        if (!url.startsWith("https://raw.githubusercontent.com/dkaraush/tinyasr/")) throw new Hata("Bu dil paketine izin yok.");
        if (!ad.matches("[a-z0-9-]{1,40}")) throw new Hata("Dil paketi adı hatalı.");
        File model = new File(paketler, ad + ".tzf");
        Indirici.paket(url, p.getString("sha256"), p.getLong("boyut"), model, is);
        File vad = varlik("vad.onnx");
        is.ilerleme(-1, "Dil paketi açılıyor");
        JSONArray sonuc = new JSONArray();
        long m = 0, f = 0;
        try {
            m = TinyAsr.yukle(model.getPath(), vad.getPath());
            f = TinyAsr.basla(m, v.getString("dil"));
            final long ff = f;
            int[] son = {-2};
            SesCozucu.coz(ses, is, (pcm, n, saniye, toplam) -> {
                TinyAsr.ver(ff, pcm, n);
                topla(ff, sonuc, is);
                int y = toplam > 0 ? (int) Math.min(99, saniye * 100 / toplam) : -1;
                if (y != son[0]) { son[0] = y; is.ilerleme(y, "Yazıya dökülüyor"); }
            });
            TinyAsr.bitir(f);
            topla(f, sonuc, is);
        } catch (UnsatisfiedLinkError e) {
            throw new Hata("Ses motoru bu telefonda çalışmıyor (64 bit ARM gerekir).");
        } finally {
            if (f != 0) TinyAsr.kapat(f);
            if (m != 0) TinyAsr.birak(m);
        }
        return sonuc;
    }

    /** Uygulamayla gelen kucuk motor dosyasini diske cikarir. */
    private File varlik(String ad) throws IOException {
        File f = new File(paketler, ad);
        if (f.exists()) return f;
        File y = new File(paketler, ad + ".yarim");
        try (InputStream g = b.getAssets().open("motor/" + ad); OutputStream c = new FileOutputStream(y)) { kopyala(g, c); }
        if (!y.renameTo(f)) throw new Hata("Dosya kaydedilemedi.");
        return f;
    }

    JSONArray modelMetin(JSONObject v, Is is) throws Exception {
        File ses = dosya(v.getString("dosya"));
        String id = v.getString("model");
        return Sherpa.coz(modeller.klasor(id), modeller.bul(id), v.getString("dil"), ses, varlik("sherpa-vad.onnx"), is);
    }

    JSONObject cihaz() throws JSONException {
        android.app.ActivityManager.MemoryInfo m = new android.app.ActivityManager.MemoryInfo();
        b.getSystemService(android.app.ActivityManager.class).getMemoryInfo(m);
        return new JSONObject().put("bellek", m.totalMem / 1_000_000).put("bos", dosyalar.getUsableSpace() / 1_000_000);
    }

    /** Hugging Face deposundaki dosya listesi. */
    JSONObject hfBak(String depo) throws Exception {
        if (!depo.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+")) throw new Hata("Bağlantı anlaşılamadı.");
        String k = "https://huggingface.co/api/models/" + depo, surum = new JSONObject(Indirici.hfMetin(k)).getString("sha");
        return new JSONObject().put("depo", depo).put("surum", surum).put("agac", new JSONArray(Indirici.hfMetin(k + "/tree/" + surum + "?recursive=1")));
    }

    private static void topla(long f, JSONArray s, Is is) throws Hata, JSONException {
        for (byte[] j; (j = TinyAsr.sonraki(f)) != null; ) {
            is.denetle();
            JSONArray a = new JSONArray(new String(j, StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) s.put(a.get(i));
        }
    }

    JSONArray paketListe() throws JSONException {
        JSONArray a = new JSONArray();
        File[] l = paketler.listFiles();
        if (l != null) for (File f : l) if (f.getName().endsWith(".tzf"))
            a.put(new JSONObject().put("id", f.getName().replace(".tzf", "")).put("boyut", f.length()));
        return a;
    }

    void paketSil(String id) throws Hata {
        if (!id.matches("[a-z0-9-]{1,40}")) throw new Hata("Paket bulunamadı.");
        new File(paketler, id + ".tzf").delete();
    }

    /* ---------- ceviri ---------- */

    JSONArray cevir(JSONObject v, Is is) throws Exception {
        String k = TranslateLanguage.fromLanguageTag(v.getString("kaynak")), h = TranslateLanguage.fromLanguageTag(v.getString("hedef"));
        if (k == null || h == null) throw new Hata("Çevrimdışı çeviri bu dili desteklemiyor.");
        JSONArray g = v.getJSONArray("metinler"), c = new JSONArray();
        if (k.equals(h)) return g;
        Translator t = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(k).setTargetLanguage(h).build());
        try {
            is.ilerleme(-1, "Çeviri dili hazırlanıyor");
            bekle(t.downloadModelIfNeeded(), is, "Çeviri dili indirilemedi. İnterneti kontrol et.");
            for (int i = 0; i < g.length(); i++) {
                c.put(bekle(t.translate(g.getString(i)), is, "Çeviri yapılamadı."));
                is.ilerleme((i + 1) * 100 / g.length(), "Çevriliyor");
            }
        } finally { t.close(); }
        return c;
    }

    private static <T> T bekle(Task<T> t, Is is, String hata) throws Exception {
        while (true) {
            is.denetle();
            try { return Tasks.await(t, 300, TimeUnit.MILLISECONDS); }
            catch (java.util.concurrent.TimeoutException e) { /* durdurmayi denetleyip beklemeyi surdur */ }
            catch (ExecutionException e) { throw new Hata(hata); }
        }
    }

    /* ---------- seslendirme ---------- */

    private synchronized TextToSpeech sesMotoru() throws Exception {
        if (tts != null) return tts;
        CountDownLatch l = new CountDownLatch(1);
        int[] d = {TextToSpeech.ERROR};
        TextToSpeech t = new TextToSpeech(b, x -> { d[0] = x; l.countDown(); });
        if (!l.await(15, TimeUnit.SECONDS) || d[0] != TextToSpeech.SUCCESS) {
            t.shutdown();
            throw new Hata("Telefonda seslendirme motoru bulunamadı.");
        }
        return tts = t;
    }

    JSONObject seslendir(JSONObject v, Is is) throws Exception {
        TextToSpeech t = sesMotoru();
        Locale dil = Locale.forLanguageTag(v.getString("dil"));
        if (t.setLanguage(dil) < TextToSpeech.LANG_AVAILABLE)
            throw new Hata("Telefonunda " + dil.getDisplayLanguage(new Locale("tr")) + " sesi yok. Telefon ayarlarındaki Metin okuma bölümünden indirebilirsin.");
        t.setSpeechRate((float) v.optDouble("hiz", 1));
        List<String> parca = bol(v.getString("metin"), Math.min(3000, TextToSpeech.getMaxSpeechInputLength() - 1));
        if (parca.isEmpty()) throw new Hata("Seslendirilecek metin yok.");
        List<File> l = new ArrayList<>();
        File hedef = yeni("wav");
        try {
            for (int i = 0; i < parca.size(); i++) {
                is.denetle();
                is.ilerleme(i * 100 / parca.size(), "Seslendiriliyor");
                File f = yeni("wav");
                l.add(f);
                CountDownLatch bitti = new CountDownLatch(1);
                boolean[] iyi = {false};
                String id = f.getName();
                t.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String u) {}
                    @Override public void onDone(String u) { if (id.equals(u)) { iyi[0] = true; bitti.countDown(); } }
                    @Override public void onError(String u) { if (id.equals(u)) bitti.countDown(); }
                    @Override public void onError(String u, int kod) { onError(u); }
                    @Override public void onStop(String u, boolean kesildi) { onError(u); }
                });
                if (t.synthesizeToFile(parca.get(i), null, f, id) != TextToSpeech.SUCCESS) throw new Hata("Seslendirme başlatılamadı.");
                int gecen = 0;
                while (!bitti.await(300, TimeUnit.MILLISECONDS)) {
                    if (is.durdu || ++gecen > 1000) { t.stop(); is.denetle(); throw new Hata("Seslendirme cevap vermedi."); }
                }
                if (!iyi[0]) throw new Hata("Seslendirme yarıda kaldı.");
            }
            Wav.birlestir(l, hedef);
        } catch (Exception e) { hedef.delete(); throw e; }
        finally { for (File f : l) f.delete(); }
        return new JSONObject().put("dosya", hedef.getName());
    }

    static List<String> bol(String m, int enCok) {
        List<String> l = new ArrayList<>();
        m = m.trim();
        while (m.length() > enCok) {
            int k = -1;
            for (int i = enCok - 1; i > enCok / 2 && k < 0; i--) if (".!?؟\n".indexOf(m.charAt(i)) >= 0) k = i + 1;
            if (k < 0) k = m.lastIndexOf(' ', enCok);
            if (k <= 0) k = enCok;
            l.add(m.substring(0, k));
            m = m.substring(k).trim();
        }
        if (!m.isEmpty()) l.add(m);
        return l;
    }

    /* ---------- kaydetme ---------- */

    Uri indirilenlere(String ad, String tur, InputStream g) throws Exception {
        ad = ad.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").trim();
        if (ad.isEmpty()) ad = "dosya";
        ContentResolver r = b.getContentResolver();
        ContentValues d = new ContentValues();
        d.put(MediaStore.MediaColumns.DISPLAY_NAME, ad);
        d.put(MediaStore.MediaColumns.MIME_TYPE, tur);
        d.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SuperApp");
        d.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri u = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, d);
        if (u == null) throw new Hata("Dosya kaydedilemedi.");
        try (OutputStream c = r.openOutputStream(u)) {
            if (c == null) throw new Hata("Dosya kaydedilemedi.");
            kopyala(g, c);
        } catch (IOException e) { r.delete(u, null, null); throw new Hata("Dosya kaydedilemedi. Boş alanı kontrol et."); }
        d.clear();
        d.put(MediaStore.MediaColumns.IS_PENDING, 0);
        r.update(u, d, null, null);
        return u;
    }

    void sesKaydet(String id, String ad) throws Exception {
        File f = dosya(id);
        String uz = id.substring(id.lastIndexOf('.') + 1);
        String tur = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(uz);
        try (InputStream g = new FileInputStream(f)) { indirilenlere(ad + "." + uz, tur == null ? "application/octet-stream" : tur, g); }
    }

    void kapat() { if (tts != null) tts.shutdown(); }
}
