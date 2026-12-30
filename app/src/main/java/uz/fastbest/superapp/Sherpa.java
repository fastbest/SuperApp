package uz.fastbest.superapp;

import com.k2fsa.sherpa.onnx.OfflineModelConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineStream;
import com.k2fsa.sherpa.onnx.SileroVadModelConfig;
import com.k2fsa.sherpa.onnx.SpeechSegment;
import com.k2fsa.sherpa.onnx.Vad;
import com.k2fsa.sherpa.onnx.VadModelConfig;
import java.io.File;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** sherpa-onnx motoru: Whisper, GigaAM, Omnilingual, Qwen3 ve benzeri modelleri calistirir. */
final class Sherpa {
    private static final int PENCERE = 512;

    /** Son 45 saniyenin sesi. Konusma algilayici kelime basini kirpabildigi icin parcalar buradan biraz genis alinir. */
    private static final class Halka {
        final float[] b = new float[45 * Ornekleyici.HEDEF];
        long yazilan, sonBitis;
        void ekle(float[] p) { for (float x : p) b[(int) (yazilan++ % b.length)] = x; }
        float[] al(long bas, long son) {
            float[] c = new float[(int) (son - bas)];
            for (int i = 0; i < c.length; i++) c[i] = b[(int) ((bas + i) % b.length)];
            return c;
        }
    }

    static JSONArray coz(File klasor, JSONObject model, String dil, File ses, File vadDosya, Is is) throws Exception {
        is.ilerleme(-1, "Model açılıyor");
        OfflineRecognizer r = null;
        Vad v = null;
        try {
            OfflineRecognizerConfig c = new OfflineRecognizerConfig();
            c.setModelConfig(ayar(klasor, model, dil));
            r = new OfflineRecognizer(null, c);
            SileroVadModelConfig s = new SileroVadModelConfig();
            s.setModel(vadDosya.getPath());
            s.setThreshold(0.4f);
            s.setMinSilenceDuration(0.4f);
            s.setMaxSpeechDuration(20f);
            VadModelConfig vc = new VadModelConfig();
            vc.setSileroVadModelConfig(s);
            v = new Vad(null, vc);
            final OfflineRecognizer rr = r;
            final Vad vv = v;
            JSONArray sonuc = new JSONArray();
            float[] tampon = new float[PENCERE];
            Halka halka = new Halka();
            int[] dolu = {0}, son = {-2};
            SesCozucu.coz(ses, is, (pcm, n, saniye, toplam) -> {
                for (int i = 0; i < n; ) {
                    int k = Math.min(PENCERE - dolu[0], n - i);
                    System.arraycopy(pcm, i, tampon, dolu[0], k);
                    i += k;
                    dolu[0] += k;
                    if (dolu[0] == PENCERE) {
                        float[] p = tampon.clone();
                        halka.ekle(p);
                        vv.acceptWaveform(p);
                        dolu[0] = 0;
                        topla(rr, vv, halka, sonuc, is);
                    }
                }
                int y = toplam > 0 ? (int) Math.min(99, saniye * 100 / toplam) : -1;
                if (y != son[0]) { son[0] = y; is.ilerleme(y, "Yazıya dökülüyor"); }
            });
            if (dolu[0] > 0) {
                java.util.Arrays.fill(tampon, dolu[0], PENCERE, 0);
                halka.ekle(tampon);
                v.acceptWaveform(tampon.clone());
            }
            v.flush();
            topla(r, v, halka, sonuc, is);
            return sonuc;
        } catch (UnsatisfiedLinkError e) {
            throw new Hata("Bu motor telefonunda çalışmıyor (64 bit ARM gerekir).");
        } catch (IllegalArgumentException e) {
            throw new Hata("Model açılamadı. Silip yeniden indir ya da başka model seç.");
        } finally {
            if (v != null) v.release();
            if (r != null) r.release();
        }
    }

    private static void topla(OfflineRecognizer r, Vad v, Halka h, JSONArray sonuc, Is is) throws Hata, JSONException {
        while (!v.empty()) {
            is.denetle();
            SpeechSegment p = v.front();
            v.pop();
            // Basa 0,4 sn, sona 0,2 sn pay; onceki parcaya tasmaz.
            long bas = Math.max(Math.max(h.sonBitis, h.yazilan - h.b.length), p.getStart() - Ornekleyici.HEDEF * 2 / 5);
            long bit = Math.min(h.yazilan, p.getStart() + p.getSamples().length + Ornekleyici.HEDEF / 5);
            if (bit <= bas) continue;
            h.sonBitis = bit;
            OfflineStream s = r.createStream();
            try {
                s.acceptWaveform(h.al(bas, bit), Ornekleyici.HEDEF);
                r.decode(s);
                String m = r.getResult(s).getText().trim();
                if (m.isEmpty()) continue;
                sonuc.put(new JSONObject().put("text", m).put("start", bas / (double) Ornekleyici.HEDEF).put("end", bit / (double) Ornekleyici.HEDEF));
            } finally { s.release(); }
        }
    }

    private static OfflineModelConfig ayar(File k, JSONObject model, String dil) throws Exception {
        java.util.Map<String, String> y = new java.util.HashMap<>();
        JSONArray d = model.getJSONArray("dosyalar");
        for (int i = 0; i < d.length(); i++) {
            JSONObject x = d.getJSONObject(i);
            File f = new File(k, Modeller.ad(x.getString("ad")));
            if (!f.exists()) throw new Hata("Modelin dosyası eksik. Yeniden indir.");
            y.put(x.getString("rol"), f.getPath());
        }
        OfflineModelConfig m = new OfflineModelConfig();
        m.setNumThreads(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)));
        m.setTokens(y.getOrDefault("tokens", ""));
        switch (model.getString("tur")) {
            case "whisper":
                m.getWhisper().setEncoder(al(y, "encoder")); m.getWhisper().setDecoder(al(y, "decoder")); m.getWhisper().setLanguage(dil); break;
            case "nemo_ctc": m.getNemo().setModel(al(y, "model")); break;
            case "nemo_transducer":
                m.getTransducer().setEncoder(al(y, "encoder")); m.getTransducer().setDecoder(al(y, "decoder")); m.getTransducer().setJoiner(al(y, "joiner"));
                m.setModelType("nemo_transducer"); break;
            case "transducer":
                m.getTransducer().setEncoder(al(y, "encoder")); m.getTransducer().setDecoder(al(y, "decoder")); m.getTransducer().setJoiner(al(y, "joiner"));
                m.setModelType("transducer"); break;
            case "omnilingual": m.getOmnilingual().setModel(al(y, "model")); break;
            case "sense_voice": m.getSenseVoice().setModel(al(y, "model")); break;
            case "paraformer": m.getParaformer().setModel(al(y, "model")); break;
            case "cohere":
                m.getCohereTranscribe().setEncoder(al(y, "encoder")); m.getCohereTranscribe().setDecoder(al(y, "decoder")); m.getCohereTranscribe().setLanguage(dil); break;
            case "moonshine": m.getMoonshine().setEncoder(al(y, "encoder")); m.getMoonshine().setMergedDecoder(al(y, "decoder")); break;
            case "qwen3":
                m.getQwen3Asr().setConvFrontend(al(y, "conv")); m.getQwen3Asr().setEncoder(al(y, "encoder")); m.getQwen3Asr().setDecoder(al(y, "decoder"));
                m.getQwen3Asr().setTokenizer(new File(k, "tokenizer").getPath()); m.getQwen3Asr().setMaxNewTokens(256); break;
            default: throw new Hata("Bu model türü desteklenmiyor. Uygulamayı güncelle.");
        }
        return m;
    }

    private static String al(java.util.Map<String, String> y, String rol) throws Hata {
        String s = y.get(rol);
        if (s == null) throw new Hata("Modelin gerekli bir dosyası eksik: " + rol);
        return s;
    }
    private Sherpa() {}
}
