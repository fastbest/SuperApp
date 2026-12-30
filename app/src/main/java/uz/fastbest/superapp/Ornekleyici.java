package uz.fastbest.superapp;

/** Akis halinde gelen sesi tek kanala ve 16 kHz'e indirir. */
final class Ornekleyici {
    static final int HEDEF = 16000;
    private final double adim;
    private final float[] cekirdek;
    private final float[] gecmis;
    private int yer;
    private long gelen;
    private double sonraki;
    private float onceki;

    Ornekleyici(int hiz) {
        adim = hiz / (double) HEDEF;
        if (hiz > HEDEF) {
            // Alcak gecirgen suzgec: 16 kHz'e sigmayan tiz sesler bozulma yapmasin.
            int n = 2 * (int) Math.ceil(8 * adim) + 1, orta = n / 2;
            double kesim = 0.45 * HEDEF / hiz, toplam = 0;
            cekirdek = new float[n];
            for (int i = 0; i < n; i++) {
                double x = i - orta;
                double s = x == 0 ? 2 * kesim : Math.sin(2 * Math.PI * kesim * x) / (Math.PI * x);
                double w = 0.5 + 0.5 * Math.cos(Math.PI * x / (orta + 1));
                cekirdek[i] = (float) (s * w);
                toplam += cekirdek[i];
            }
            for (int i = 0; i < n; i++) cekirdek[i] /= toplam;
        } else cekirdek = new float[]{1};
        gecmis = new float[cekirdek.length];
    }

    int enCok(int n) { return (int) (n / adim) + 2; }

    /** n ornegi isler, cikan ornek sayisini doner. */
    int isle(float[] g, int n, float[] c) {
        int k = 0, u = cekirdek.length;
        for (int i = 0; i < n; i++) {
            gecmis[yer] = g[i];
            yer = yer + 1 == u ? 0 : yer + 1;
            float s = 0;
            if (u == 1) s = g[i];
            else if (sonraki < gelen + 1) {
                int p = yer;
                for (int j = 0; j < u; j++) { s += gecmis[p] * cekirdek[j]; p = p + 1 == u ? 0 : p + 1; }
            }
            while (sonraki <= gelen) {
                double a = sonraki - (gelen - 1);
                c[k++] = gelen == 0 ? s : (float) (onceki + (s - onceki) * a);
                sonraki += adim;
            }
            onceki = s;
            gelen++;
        }
        return k;
    }
}
