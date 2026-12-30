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
