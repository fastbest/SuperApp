package uz.fastbest.superapp;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.zip.GZIPInputStream;

final class Indirici {
    private static HttpURLConnection ac(String url) throws IOException {
        if (!url.startsWith("https://raw.githubusercontent.com/")) throw new Hata("Bu adrese izin yok.");
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setInstanceFollowRedirects(false);
        h.setUseCaches(false);
        int kod;
        try { kod = h.getResponseCode(); }
        catch (IOException e) { throw new Hata("İnternete ulaşılamadı."); }
        if (kod != 200) { h.disconnect(); throw new Hata("İndirilemedi (" + kod + ")."); }
        return h;
    }

    /** Hugging Face: yalnizca kendi alan adlarina yonlenir. bastan > 0 ise kaldigi yerden ister. */
    private static HttpURLConnection hf(String url, long bastan) throws IOException {
        for (int i = 0; i < 6; i++) {
            URL u = new URL(url);
            String h = u.getHost();
            if (!u.getProtocol().equals("https") || !(h.equals("huggingface.co") || h.endsWith(".huggingface.co") || h.endsWith(".hf.co")))
                throw new Hata("Bu adrese izin yok.");
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(60000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (bastan > 0) c.setRequestProperty("Range", "bytes=" + bastan + "-");
            int kod;
            try { kod = c.getResponseCode(); }
            catch (IOException e) { throw new Hata("İnternete ulaşılamadı."); }
            if (kod == 200 || kod == 206) return c;
            String y = c.getHeaderField("Location");
            c.disconnect();
            if (kod < 300 || kod > 399 || y == null)
                throw new Hata(kod == 401 || kod == 403 || kod == 404 ? "Model bulunamadı ya da herkese açık değil." : "İndirilemedi (" + kod + ").");
            url = new URL(u, y).toString();
        }
        throw new Hata("İndirme adresi çözülemedi.");
    }

    static String hfMetin(String url) throws IOException {
        HttpURLConnection h = hf(url, 0);
        try (InputStream g = h.getInputStream()) {
            ByteArrayOutputStream c = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            for (int n; (n = g.read(t)) > 0; ) { c.write(t, 0, n); if (c.size() > 5_000_000) throw new Hata("Bu depo çok büyük."); }
            return new String(c.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } finally { h.disconnect(); }
    }

    /** Buyuk dosya: yarida kalirsa .yarim dosyasi durur ve sonraki denemede oradan surer. */
    static void buyuk(String url, String sha, long boyut, File hedef, long once, long toplam, Is is) throws Exception {
        if (hedef.exists() && hedef.length() == boyut) return;
        File y = new File(hedef.getPath() + ".yarim");
        if (y.length() > boyut) y.delete();
        MessageDigest m = MessageDigest.getInstance("SHA-256");
        byte[] t = new byte[1 << 17];
        long var = y.length();
        if (var > 0) {
            is.ilerleme(-1, "Yarım kalan indirme denetleniyor");
            try (InputStream g = new FileInputStream(y)) { for (int n; (n = g.read(t)) > 0; ) { is.denetle(); m.update(t, 0, n); } }
        }
        if (var < boyut) {
            HttpURLConnection h = hf(url, var);
            try {
                boolean devam = h.getResponseCode() == 206;
                if (!devam) { var = 0; m.reset(); }
                int son = -1;
                try (InputStream g = h.getInputStream(); FileOutputStream c = new FileOutputStream(y, devam)) {
                    for (int n; (n = g.read(t)) > 0; ) {
                        is.denetle();
                        c.write(t, 0, n);
                        m.update(t, 0, n);
                        var += n;
                        if (var > boyut) throw new Hata("Dosya beklenenden büyük.");
                        int p = (int) ((once + var) * 100 / Math.max(1, toplam));
                        if (p != son) { son = p; is.ilerleme(p, "Model iniyor"); }
                    }
                }
            } catch (Hata e) { throw e; }
            catch (IOException e) { throw new Hata("İndirme yarıda kesildi. Tekrar basınca kaldığı yerden sürer."); }
            finally { h.disconnect(); }
        }
        if (var != boyut) throw new Hata("İndirme yarıda kesildi. Tekrar basınca kaldığı yerden sürer.");
        if (!sha.isEmpty() && !onalti(m.digest()).equals(sha)) { y.delete(); throw new Hata("İnen dosya bozuk. Tekrar dene."); }
        hedef.delete();
        if (!y.renameTo(hedef)) throw new Hata("Dosya kaydedilemedi.");
    }

    static byte[] kucuk(String url, int enCok) throws IOException {
        HttpURLConnection h = ac(url);
        try (InputStream g = h.getInputStream()) {
            ByteArrayOutputStream c = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            for (int n; (n = g.read(t)) > 0; ) {
                c.write(t, 0, n);
                if (c.size() > enCok) throw new Hata("Dosya beklenenden büyük.");
            }
            return c.toByteArray();
        } finally { h.disconnect(); }
    }

    static String ozet(byte[] b) {
        try { return onalti(MessageDigest.getInstance("SHA-256").digest(b)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static String onalti(byte[] d) {
        StringBuilder s = new StringBuilder();
        for (byte x : d) s.append(String.format("%02x", x));
        return s.toString();
    }

    /** gz dosyasini indirir, ozetini dogrular, acar. Yarim kalan dosya asla hedef adini almaz. */
    static void paket(String url, String sha, long boyut, File hedef, Is is) throws Exception {
        if (hedef.exists()) return;
        File gz = new File(hedef.getPath() + ".gz.yarim"), acik = new File(hedef.getPath() + ".yarim");
        HttpURLConnection h = ac(url);
        try {
            MessageDigest m = MessageDigest.getInstance("SHA-256");
            byte[] t = new byte[65536];
            long top = 0;
            int son = -1;
            try (InputStream g = h.getInputStream(); FileOutputStream c = new FileOutputStream(gz)) {
                for (int n; (n = g.read(t)) > 0; ) {
                    is.denetle();
                    c.write(t, 0, n);
                    m.update(t, 0, n);
                    top += n;
                    if (boyut > 0 && top > boyut) throw new Hata("Dosya beklenenden büyük.");
                    int y = boyut > 0 ? (int) (top * 100 / boyut) : -1;
                    if (y != son) { son = y; is.ilerleme(y, "Dil paketi iniyor"); }
                }
            }
            if (!onalti(m.digest()).equals(sha)) throw new Hata("İnen paket bozuk. Tekrar dene.");
            try (InputStream g = new GZIPInputStream(new FileInputStream(gz), 65536); FileOutputStream c = new FileOutputStream(acik)) {
                for (int n; (n = g.read(t)) > 0; ) c.write(t, 0, n);
            }
            if (!acik.renameTo(hedef)) throw new Hata("Dil paketi kaydedilemedi. Boş alanı kontrol et.");
        } catch (Hata e) { throw e; }
        catch (IOException e) { throw new Hata("İndirme yarıda kesildi. İnterneti ve boş alanı kontrol et."); }
        finally { h.disconnect(); gz.delete(); acik.delete(); }
    }
    private Indirici() {}
}
