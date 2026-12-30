package uz.fastbest.superapp;

/** Mesaji kullaniciya oldugu gibi gosterilen hata. */
final class Hata extends java.io.IOException {
    Hata(String m) { super(m); }
}
