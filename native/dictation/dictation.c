// پل میان برنامه و موتور tinyasr. صدا و متن فقط داخل همین گوشی می‌مانند.
#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdio.h>
#include <string.h>
#include "tinyasr.h"

// هسته‌های پرقدرت گوشی؛ موتور فقط روی همان‌ها کار می‌کند تا متن عقب نماند
static int pin_to_big_cores(void) {
    int cap[CPU_SETSIZE], n = 0, max = 0, big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof path, "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) if (max > 0 && cap[i] * 10 >= max * 9) { CPU_SET(i, &set); big++; }
    if (big > 0) sched_setaffinity(0, sizeof set, &set);
    return big;
}

static jbyteArray bytes(JNIEnv *env, const char *s) {
    jsize n = s ? (jsize) strlen(s) : 0;
    jbyteArray out = (*env)->NewByteArray(env, n);
    if (out && n) (*env)->SetByteArrayRegion(env, out, 0, n, (const jbyte *) s);
    return out;
}

JNIEXPORT jlong JNICALL Java_ir_sarvak_app_speech_TinyAsr_load(JNIEnv *env, jobject self, jstring asr, jstring vad) {
    const char *a = (*env)->GetStringUTFChars(env, asr, NULL), *v = (*env)->GetStringUTFChars(env, vad, NULL);
    char err[256] = "";
    tinyasr_models *m = a && v ? tinyasr_load_file(a, v, err, sizeof err) : NULL;
    if (a) (*env)->ReleaseStringUTFChars(env, asr, a);
    if (v) (*env)->ReleaseStringUTFChars(env, vad, v);
    if (m) {
        int big = pin_to_big_cores();
        tinyasr_set_threads(m, big > 4 ? 4 : big > 0 ? big : 1);
    }
    return (jlong) (intptr_t) m;
}

JNIEXPORT jlong JNICALL Java_ir_sarvak_app_speech_TinyAsr_begin(JNIEnv *env, jobject self, jlong m) {
    return (jlong) (intptr_t) tinyasr_session_new((tinyasr_models *) (intptr_t) m, "fa", NULL, 0, 0, NULL, 0);
}

JNIEXPORT jbyteArray JNICALL Java_ir_sarvak_app_speech_TinyAsr_push(JNIEnv *env, jobject self, jlong s, jfloatArray pcm, jint n) {
    jsize len = (*env)->GetArrayLength(env, pcm);
    if (n > len) n = len;
    jfloat *p = (*env)->GetFloatArrayElements(env, pcm, NULL);
    if (!p) return NULL;
    const char *r = tinyasr_session_push((tinyasr_session *) (intptr_t) s, p, (size_t) (n < 0 ? 0 : n));
    (*env)->ReleaseFloatArrayElements(env, pcm, p, JNI_ABORT);
    return bytes(env, r);
}

JNIEXPORT jbyteArray JNICALL Java_ir_sarvak_app_speech_TinyAsr_finish(JNIEnv *env, jobject self, jlong s) {
    return bytes(env, tinyasr_session_finish((tinyasr_session *) (intptr_t) s));
}

JNIEXPORT void JNICALL Java_ir_sarvak_app_speech_TinyAsr_end(JNIEnv *env, jobject self, jlong s) {
    tinyasr_session_free((tinyasr_session *) (intptr_t) s);
}

JNIEXPORT void JNICALL Java_ir_sarvak_app_speech_TinyAsr_unload(JNIEnv *env, jobject self, jlong m) {
    tinyasr_free((tinyasr_models *) (intptr_t) m);
}
