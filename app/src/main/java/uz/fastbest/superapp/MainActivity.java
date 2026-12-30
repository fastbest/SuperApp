package uz.fastbest.superapp;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.AtomicFile;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final String KOK = "https://superapp.local/";
    private static final int DOSYA = 1, MIKROFON = 2, BILDIRIM = 3;
    private WebView w;
    private Motorlar motor;
    private final ExecutorService havuz = Executors.newCachedThreadPool();
    // Ses motoru is parcacigini hizli cekirdeklere sabitler; bu yuzden kendi parcacigi var.
    private final ExecutorService agir = Executors.newSingleThreadExecutor();
    private final Map<String, Calisan> isler = new ConcurrentHashMap<>();
    private volatile String dosyaBekleyen, mikrofonBekleyen;
    private volatile Kayit kayit;
    private MediaPlayer calar;
    private String calan = "";
    private volatile boolean acik = true;

    private final class Calisan extends Is {
        final String id;
        Calisan(String id) { this.id = id; }
        @Override void ilerleme(int yuzde, String mesaj) {
            js("__ilerleme(" + JSONObject.quote(id) + "," + yuzde + "," + JSONObject.quote(mesaj) + ")");
            if (servis) getSystemService(NotificationManager.class).notify(1, Servis.bildirim(MainActivity.this, mesaj, yuzde));
        }
    }
    private volatile boolean servis;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        motor = new Motorlar(getApplicationContext());
        havuz.execute(motor::eskileriSil);
        w = new WebView(this);
        w.setBackgroundColor(getColor(R.color.zemin));
        w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        setContentView(w);
        WebSettings a = w.getSettings();
        a.setJavaScriptEnabled(true);
        a.setAllowFileAccess(false);
        a.setAllowContentAccess(false);
        a.setTextZoom(100);
        w.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("blob:") || u.startsWith("data:")) return null;
                String yol = u.startsWith(KOK) ? r.getUrl().getPath().substring(1) : "";
                if (yol.isEmpty() || yol.contains("..")) return yok();
                String tur = yol.endsWith(".html") ? "text/html" : yol.endsWith(".css") ? "text/css"
                        : yol.endsWith(".js") ? "text/javascript" : "application/octet-stream";
                try { return new WebResourceResponse(tur, "utf-8", getAssets().open("web/" + yol)); }
                catch (IOException e) { return yok(); }
            }
        });
        w.addJavascriptInterface(new Kopru(), "Yerel");
        w.loadUrl(KOK + "index.html");
    }

    private static WebResourceResponse yok() {
        WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
        r.setStatusCodeAndReasonPhrase(404, "Yok");
        return r;
    }

    private void js(String kod) { runOnUiThread(() -> { if (acik) w.evaluateJavascript(kod, null); }); }
    private void yanit(String id, boolean iyi, Object v) {
        isler.remove(id);
        String d = v == null ? "null" : v instanceof String ? JSONObject.quote((String) v) : v.toString();
        js("__yanit(" + JSONObject.quote(id) + "," + iyi + "," + d + ")");
    }

    public final class Kopru {
        @JavascriptInterface public void cagir(String id, String islem, String veri) {
            Calisan is = new Calisan(id);
            isler.put(id, is);
            (islem.equals("sesMetin") ? agir : havuz).execute(() -> {
                try {
                    is.denetle();
                    Object s = yap(id, islem, new JSONObject(veri), is);
                    if (s != BEKLE) yanit(id, true, s);
                } catch (Hata e) { yanit(id, false, e.getMessage()); }
                catch (OutOfMemoryError e) { yanit(id, false, "Bellek yetmedi. Daha kısa bir dosya dene."); }
                catch (Exception e) {
                    android.util.Log.e("SuperApp", islem, e);
                    yanit(id, false, "Beklenmeyen hata: " + e.getClass().getSimpleName());
                }
            });
        }
        @JavascriptInterface public void durdur() { for (Calisan c : isler.values()) if (!c.id.startsWith("m")) c.durdu = true; }
        @JavascriptInterface public void biriniDurdur(String id) { Calisan c = isler.get(id); if (c != null) c.durdu = true; }
    }

    private static final Object BEKLE = new Object();

    private Object yap(String id, String islem, JSONObject v, Calisan is) throws Exception {
        switch (islem) {
            case "varlik": return oku(getAssets().open("web/parcalar/" + parcaAdi(v.getString("ad"))));
            case "uzak": {
                if (BuildConfig.DEPO.isEmpty()) throw new Hata("Parça deposu tanımlı değil.");
                byte[] b = Indirici.kucuk("https://raw.githubusercontent.com/" + BuildConfig.DEPO
                        + "/main/app/src/main/assets/web/parcalar/" + parcaAdi(v.getString("ad")), 1_000_000);
                String sha = v.optString("sha256");
                if (!sha.isEmpty() && !sha.equals(Indirici.ozet(b))) throw new Hata("Parça doğrulanamadı. Biraz sonra tekrar dene.");
                return new String(b, StandardCharsets.UTF_8);
            }
            case "depoYaz": {
                AtomicFile f = new AtomicFile(depo(v.getString("ad")));
                FileOutputStream c = f.startWrite();
                try { c.write(v.getString("metin").getBytes(StandardCharsets.UTF_8)); f.finishWrite(c); }
                catch (IOException e) { f.failWrite(c); throw new Hata("Kaydedilemedi. Boş alanı kontrol et."); }
                return null;
            }
            case "depoOku": {
                File f = depo(v.getString("ad"));
                return f.exists() ? new String(new AtomicFile(f).readFully(), StandardCharsets.UTF_8) : null;
            }
            case "depoSil": depo(v.getString("ad")).delete(); return null;
            case "dosyaSec": {
                String eski = dosyaBekleyen;
                if (eski != null) yanit(eski, true, null);
                dosyaBekleyen = id;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                        .putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/*", "video/*", "application/ogg"});
                runOnUiThread(() -> {
                    try { startActivityForResult(i, DOSYA); }
                    catch (android.content.ActivityNotFoundException e) { dosyaBekleyen = null; yanit(id, false, "Telefonda dosya seçici bulunamadı."); }
                });
                return BEKLE;
            }
            case "mikrofonBasla":
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    mikrofonBekleyen = id;
                    runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIKROFON));
                    return BEKLE;
                }
                kayitBasla();
                return null;
            case "mikrofonBitir": {
                Kayit k = kayit;
                if (k == null) throw new Hata("Kayıt yok.");
                kayit = null;
                File f = k.bitir();
                runOnUiThread(() -> getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));
                if (v.optBoolean("iptal")) { f.delete(); return null; }
                return new JSONObject().put("dosya", f.getName()).put("ad", "Kayıt");
            }
            case "sesMetin": return motor.sesMetin(v, is);
            case "modelMetin": return motor.modelMetin(v, is);
            case "modelIndir": motor.modeller.indir(v, is); return null;
            case "modelListe": return motor.modeller.liste();
            case "modelSil": motor.modeller.sil(v.getString("id")); return null;
            case "hfBak": return motor.hfBak(v.getString("depo"));
            case "cihaz": return motor.cihaz();
            case "paketListe": return motor.paketListe();
            case "paketSil": motor.paketSil(v.getString("id")); return null;
            case "cevir": return motor.cevir(v, is);
            case "seslendir": return motor.seslendir(v, is);
            case "metinKaydet": {
                String ad = v.getString("ad");
                motor.indirilenlere(ad, ad.endsWith(".srt") ? "application/x-subrip" : "text/plain",
                        new ByteArrayInputStream(v.getString("metin").getBytes(StandardCharsets.UTF_8)));
                return null;
            }
            case "sesKaydet": motor.sesKaydet(v.getString("dosya"), v.getString("ad")); return null;
            case "paylas": {
                String m = v.getString("metin");
                Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain");
                if (m.length() > 50_000) {
                    // Uzun metin uygulamalar arasinda dogrudan gonderilemez; dosya olarak gider.
                    Uri u = motor.indirilenlere(v.optString("ad", "metin") + ".txt", "text/plain", new ByteArrayInputStream(m.getBytes(StandardCharsets.UTF_8)));
                    i.putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).setClipData(ClipData.newRawUri("", u));
                } else i.putExtra(Intent.EXTRA_TEXT, m);
                runOnUiThread(() -> startActivity(Intent.createChooser(i, "Paylaş")));
                return null;
            }
            case "kopyala": {
                String m = v.getString("metin");
                if (m.length() > 200_000) throw new Hata("Metin kopyalanamayacak kadar uzun. Dosya olarak kaydet.");
                runOnUiThread(() -> getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("metin", m)));
                return null;
            }
            case "cal": {
                File f = motor.dosya(v.getString("dosya"));
                int ms = (int) (v.optDouble("saniye", 0) * 1000);
                runOnUiThread(() -> cal(id, f, ms));
                return BEKLE;
            }
            case "calDur": runOnUiThread(() -> { if (calar != null && calar.isPlaying()) calar.pause(); }); return null;
            case "calDurum":
                runOnUiThread(() -> {
                    try {
                        yanit(id, true, calar == null ? null : new JSONObject().put("dosya", calan)
                                .put("saniye", calar.getCurrentPosition() / 1000.0).put("sure", calar.getDuration() / 1000.0).put("caliyor", calar.isPlaying()));
                    } catch (JSONException e) { yanit(id, true, null); }
                });
                return BEKLE;
            case "servis": {
                boolean ac = v.getBoolean("acik");
                servis = ac;
                runOnUiThread(() -> {
                    if (!ac) { Servis.durdur(this); return; }
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            && !getPreferences(0).getBoolean("bildirimSoruldu", false)) {
                        getPreferences(0).edit().putBoolean("bildirimSoruldu", true).apply();
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, BILDIRIM);
                    }
                    Servis.baslat(this);
                });
                return null;
            }
            case "tema": {
                int r = Color.parseColor(v.getString("zemin"));
                boolean koyu = v.getBoolean("koyu");
                runOnUiThread(() -> {
                    w.setBackgroundColor(r);
                    getWindow().setStatusBarColor(r);
                    getWindow().setNavigationBarColor(r);
                    getWindow().getDecorView().setSystemUiVisibility(koyu ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                });
                return null;
            }
            default: throw new Hata("Bu parça daha yeni bir uygulama sürümü istiyor.");
        }
    }

    private static String parcaAdi(String ad) throws Hata {
        if (!ad.matches("[a-z0-9-]{1,40}\\.(js|json)")) throw new Hata("Parça adı hatalı.");
        return ad;
    }
    private File depo(String ad) throws Hata {
        if (!ad.matches("[a-z0-9-]{1,60}")) throw new Hata("Kayıt adı hatalı.");
        File d = new File(getFilesDir(), "depo");
        d.mkdirs();
        return new File(d, ad);
    }
    private static String oku(InputStream g) throws IOException {
        try (InputStream x = g) {
            ByteArrayOutputStream c = new ByteArrayOutputStream();
            Motorlar.kopyala(x, c);
            return new String(c.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void cal(String id, File f, int ms) {
        try {
            if (calar == null || !calan.equals(f.getName())) {
                if (calar != null) calar.release();
                calar = new MediaPlayer();
                calan = f.getName();
                calar.setDataSource(f.getPath());
                calar.prepare();
            }
            if (ms >= 0) calar.seekTo(ms, MediaPlayer.SEEK_CLOSEST);
            calar.start();
            yanit(id, true, null);
        } catch (IOException | IllegalStateException e) {
            if (calar != null) calar.release();
            calar = null;
            calan = "";
            yanit(id, false, "Ses çalınamadı.");
        }
    }

    /* ---------- mikrofon ---------- */

    private synchronized void kayitBasla() throws Exception {
        if (kayit != null) throw new Hata("Kayıt zaten sürüyor.");
        Kayit k = new Kayit(motor.yeni("wav"));
        k.start();
        kayit = k;
        runOnUiThread(() -> getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));
    }

    private static final class Kayit extends Thread {
        private final File f;
        private final AudioRecord r;
        private final int boy;
        private volatile boolean dur;
        private volatile IOException hata;

        @SuppressWarnings("MissingPermission")
        Kayit(File f) throws Hata {
            this.f = f;
            boy = Math.max(6400, AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT));
            r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, boy * 4);
            if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); throw new Hata("Mikrofon açılamadı."); }
        }
        @Override public void run() {
            try (RandomAccessFile c = new RandomAccessFile(f, "rw")) {
                c.write(new byte[44]);
                byte[] b = new byte[boy];
                long n = 0;
                r.startRecording();
                while (!dur) {
                    int k = r.read(b, 0, b.length);
                    if (k < 0) break;
                    c.write(b, 0, k);
                    n += k;
                }
                r.stop();
                c.seek(0);
                c.write(Wav.baslik(16000, 1, 16, n));
            } catch (IOException e) { hata = e; }
            catch (IllegalStateException e) { hata = new Hata("Mikrofon başka bir uygulamada kullanılıyor."); }
            finally { r.release(); }
        }
        File bitir() throws Exception {
            dur = true;
            join();
            if (hata != null) { f.delete(); throw hata instanceof Hata ? hata : new Hata("Kayıt yazılamadı. Boş alanı kontrol et."); }
            return f;
        }
    }

    @Override public void onRequestPermissionsResult(int k, String[] p, int[] s) {
        String id = mikrofonBekleyen;
        if (k != MIKROFON || id == null) return;
        mikrofonBekleyen = null;
        if (s.length == 0 || s[0] != PackageManager.PERMISSION_GRANTED) { yanit(id, false, "Mikrofon izni verilmedi."); return; }
        havuz.execute(() -> {
            try { kayitBasla(); yanit(id, true, null); }
            catch (Exception e) { yanit(id, false, e instanceof Hata ? e.getMessage() : "Mikrofon açılamadı."); }
        });
    }

    @Override protected void onActivityResult(int k, int s, Intent d) {
        String id = dosyaBekleyen;
        if (k != DOSYA || id == null) return;
        dosyaBekleyen = null;
        if (s != RESULT_OK || d == null || d.getData() == null) { yanit(id, true, null); return; }
        Uri u = d.getData();
        havuz.execute(() -> {
            try { yanit(id, true, motor.iceAl(u)); }
            catch (Exception e) { yanit(id, false, e instanceof Hata ? e.getMessage() : "Dosya okunamadı."); }
        });
    }

    @Override public void onBackPressed() {
        w.evaluateJavascript("__geri()", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    @Override protected void onDestroy() {
        acik = false;
        for (Calisan c : isler.values()) c.durdu = true;
        Kayit k = kayit;
        if (k != null) k.dur = true;
        if (calar != null) calar.release();
        Servis.durdur(this);
        motor.kapat();
        havuz.shutdown();
        agir.shutdown();
        w.destroy();
        super.onDestroy();
    }
}
