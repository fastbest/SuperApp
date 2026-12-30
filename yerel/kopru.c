/* TinyASR (Apache-2.0, github.com/dkaraush/tinyasr) icin ince JNI koprusu. */
#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdio.h>
#include <string.h>
#include "tinyasr.h"
#define AD(x) Java_uz_fastbest_superapp_TinyAsr_##x

static int buyuk_cekirdekler(void) {
    int cap[CPU_SETSIZE], n = 0, max = 0, big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char yol[80];
        snprintf(yol, sizeof yol, "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(yol, "r");
        if (!f) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++)
        if (max > 0 && cap[i] * 10 >= max * 9) { CPU_SET(i, &set); big++; }
    if (big > 0 && sched_setaffinity(0, sizeof set, &set) != 0) big = 0;
    return big;
}
static void firlat(JNIEnv *e, const char *m) {
    jclass c = (*e)->FindClass(e, "java/io/IOException");
    if (c) (*e)->ThrowNew(e, c, m);
}
JNIEXPORT jlong JNICALL AD(yukle)(JNIEnv *e, jclass k, jstring model, jstring vad) {
    char h[512] = "";
    const char *m = (*e)->GetStringUTFChars(e, model, 0), *v = (*e)->GetStringUTFChars(e, vad, 0);
    tinyasr_models *t = tinyasr_load_file(m, v, h, sizeof h);
    (*e)->ReleaseStringUTFChars(e, model, m);
    (*e)->ReleaseStringUTFChars(e, vad, v);
    if (!t) { firlat(e, "Dil paketi acilamadi"); return 0; }
    int big = buyuk_cekirdekler();
    tinyasr_set_threads(t, big > 0 ? (big > 4 ? 4 : big) : 1);
    return (jlong)t;
}
JNIEXPORT void JNICALL AD(birak)(JNIEnv *e, jclass k, jlong t) { tinyasr_free((tinyasr_models *)t); }
JNIEXPORT jlong JNICALL AD(basla)(JNIEnv *e, jclass k, jlong t, jstring dil) {
    char h[512] = "";
    const char *d = (*e)->GetStringUTFChars(e, dil, 0);
    tinyasr_file *f = tinyasr_file_new((tinyasr_models *)t, d, 0, h, sizeof h);
    (*e)->ReleaseStringUTFChars(e, dil, d);
    if (!f) firlat(e, "Bu dil secilen pakette yok");
    return (jlong)f;
}
JNIEXPORT void JNICALL AD(ver)(JNIEnv *e, jclass k, jlong f, jfloatArray a, jint n) {
    if (n <= 0 || n > (*e)->GetArrayLength(e, a)) return;
    jfloat *p = (*e)->GetFloatArrayElements(e, a, 0);
    if (!p) return;
    tinyasr_file_push((tinyasr_file *)f, p, (size_t)n);
    (*e)->ReleaseFloatArrayElements(e, a, p, JNI_ABORT);
}
JNIEXPORT void JNICALL AD(bitir)(JNIEnv *e, jclass k, jlong f) { tinyasr_file_finish((tinyasr_file *)f); }
/* UTF-8 bayt dizisi: NewStringUTF 4 baytlik harflerde hata verir. */
JNIEXPORT jbyteArray JNICALL AD(sonraki)(JNIEnv *e, jclass k, jlong f) {
    const char *s = tinyasr_file_next((tinyasr_file *)f);
    if (!s) return 0;
    jsize n = (jsize)strlen(s);
    jbyteArray b = (*e)->NewByteArray(e, n);
    if (b) (*e)->SetByteArrayRegion(e, b, 0, n, (const jbyte *)s);
    return b;
}
JNIEXPORT void JNICALL AD(kapat)(JNIEnv *e, jclass k, jlong f) { tinyasr_file_free((tinyasr_file *)f); }
