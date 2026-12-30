package uz.fastbest.superapp;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

final class Wav {
    static byte[] baslik(int hiz, int kanal, int bit, long veri) {
        int blok = kanal * bit / 8;
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
                .put("RIFF".getBytes()).putInt((int) (36 + veri)).put("WAVEfmt ".getBytes())
                .putInt(16).putShort((short) 1).putShort((short) kanal).putInt(hiz).putInt(hiz * blok)
                .putShort((short) blok).putShort((short) bit).put("data".getBytes()).putInt((int) veri).array();
    }

    /** Ayni bicimdeki wav dosyalarini uc uca ekler. */
    static void birlestir(List<File> l, File hedef) throws IOException {
        int hiz = 0, kanal = 0, bit = 0;
        long veri = 0;
        byte[] t = new byte[65536];
        try (RandomAccessFile c = new RandomAccessFile(hedef, "rw")) {
            c.setLength(0);
            c.write(new byte[44]);
            for (File f : l) try (DataInputStream g = new DataInputStream(new FileInputStream(f))) {
                byte[] b = new byte[12];
                g.readFully(b);
                while (true) {
                    byte[] p = new byte[8];
                    g.readFully(p);
                    String ad = new String(p, 0, 4);
                    long boy = ByteBuffer.wrap(p, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xffffffffL;
                    if (ad.equals("fmt ")) {
                        byte[] q = new byte[(int) boy];
                        g.readFully(q);
                        ByteBuffer z = ByteBuffer.wrap(q).order(ByteOrder.LITTLE_ENDIAN);
                        int k = z.getShort(2), h = z.getInt(4), bt = z.getShort(14);
                        if (hiz != 0 && (h != hiz || k != kanal || bt != bit)) throw new Hata("Ses parçaları birleştirilemedi.");
                        kanal = k; hiz = h; bit = bt;
                    } else if (ad.equals("data")) {
                        int n;
                        while (boy > 0 && (n = g.read(t, 0, (int) Math.min(t.length, boy))) > 0) { c.write(t, 0, n); veri += n; boy -= n; }
                        break;
                    } else {
                        for (long kalan = boy; kalan > 0; ) { int n = g.skipBytes((int) kalan); if (n <= 0) throw new Hata("Ses dosyası bozuk."); kalan -= n; }
                    }
                }
            }
            c.seek(0);
            c.write(baslik(hiz, kanal, bit, veri));
        }
    }
    private Wav() {}
}
