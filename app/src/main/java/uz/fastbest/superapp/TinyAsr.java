package uz.fastbest.superapp;

/** libsuper.so icindeki TinyASR motoru. Bir tanima, basladigi is parcaciginda bitirilmelidir. */
final class TinyAsr {
    static { System.loadLibrary("super"); }
    static native long yukle(String model, String vad) throws java.io.IOException;
    static native void birak(long model);
    static native long basla(long model, String dil) throws java.io.IOException;
    static native void ver(long dosya, float[] pcm, int n);
    static native void bitir(long dosya);
    static native byte[] sonraki(long dosya);
    static native void kapat(long dosya);
    private TinyAsr() {}
}
