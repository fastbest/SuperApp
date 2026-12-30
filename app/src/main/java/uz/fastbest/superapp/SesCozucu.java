package uz.fastbest.superapp;

import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Telefonun kendi cozuculeriyle ses veya video dosyasini 16 kHz tek kanal akisa cevirir. */
final class SesCozucu {
    interface Alici { void al(float[] pcm, int n, double saniye, double toplam) throws Exception; }

    static void coz(File dosya, Is is, Alici alici) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec c = null;
        try {
            ex.setDataSource(dosya.getPath());
            MediaFormat f = null;
            for (int i = 0; i < ex.getTrackCount() && f == null; i++) {
                MediaFormat x = ex.getTrackFormat(i);
                String m = x.getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("audio/")) { f = x; ex.selectTrack(i); }
            }
            if (f == null) throw new Hata("Bu dosyada ses bulunamadı.");
            double toplam = f.containsKey(MediaFormat.KEY_DURATION) ? f.getLong(MediaFormat.KEY_DURATION) / 1e6 : 0;
            int kanal = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT), hiz = f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            boolean kayan = false;
            c = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
            c.configure(f, null, null, 0);
            c.start();
            Ornekleyici o = null;
            float[] g = new float[0], cik = new float[0];
            long verilen = 0;
            boolean girdiBitti = false;
            MediaCodec.BufferInfo b = new MediaCodec.BufferInfo();
            while (true) {
                is.denetle();
                if (!girdiBitti) {
                    int i = c.dequeueInputBuffer(5000);
                    if (i >= 0) {
                        int n = ex.readSampleData(c.getInputBuffer(i), 0);
                        if (n < 0) {
                            c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            girdiBitti = true;
                        } else {
                            c.queueInputBuffer(i, 0, n, Math.max(0, ex.getSampleTime()), 0);
                            ex.advance();
                        }
                    }
                }
                int i = c.dequeueOutputBuffer(b, 5000);
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat y = c.getOutputFormat();
                    kanal = y.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    hiz = y.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    kayan = y.containsKey(MediaFormat.KEY_PCM_ENCODING)
                            && y.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT;
                    o = null;
                }
                if (i < 0) continue;
                if (b.size > 0) {
                    ByteBuffer d = c.getOutputBuffer(i);
                    d.position(b.offset).limit(b.offset + b.size);
                    d.order(ByteOrder.nativeOrder());
                    int n = b.size / (kayan ? 4 : 2) / kanal;
                    if (g.length < n) g = new float[n];
                    for (int j = 0; j < n; j++) {
                        float s = 0;
                        for (int k = 0; k < kanal; k++) s += kayan ? d.getFloat() : d.getShort() / 32768f;
                        g[j] = s / kanal;
                    }
                    if (o == null) o = new Ornekleyici(hiz);
                    if (cik.length < o.enCok(n)) cik = new float[o.enCok(n)];
                    int m = o.isle(g, n, cik);
                    verilen += m;
                    alici.al(cik, m, verilen / (double) Ornekleyici.HEDEF, toplam);
                }
                boolean son = (b.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                c.releaseOutputBuffer(i, false);
                if (son) break;
            }
            if (verilen == 0) throw new Hata("Dosyadaki ses okunamadı.");
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            if (e instanceof Hata) throw e;
            throw new Hata("Bu ses dosyası açılamadı. Telefon bu türü desteklemiyor olabilir.");
        } finally {
            if (c != null) { try { c.stop(); } catch (IllegalStateException e) { /* zaten durmus */ } c.release(); }
            ex.release();
        }
    }
    private SesCozucu() {}
}
