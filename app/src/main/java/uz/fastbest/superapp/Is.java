package uz.fastbest.superapp;

/** Calisan bir istegin durdurma ve ilerleme bilgisi. */
abstract class Is {
    volatile boolean durdu;
    void denetle() throws Hata { if (durdu) throw new Hata("Durduruldu."); }
    /** yuzde -1 ise bilinmiyor. */
    abstract void ilerleme(int yuzde, String mesaj);
}
