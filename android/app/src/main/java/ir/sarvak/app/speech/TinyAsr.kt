package ir.sarvak.app.speech

/** تابع‌های کتابخانه‌ی native/dictation. همه از یک نخ صدا زده می‌شوند. */
internal object TinyAsr {
    val ready: Boolean by lazy { runCatching { System.loadLibrary("dictation") }.isSuccess }

    external fun load(asr: String, vad: String): Long
    external fun begin(model: Long): Long
    external fun push(session: Long, pcm: FloatArray, n: Int): ByteArray?
    external fun finish(session: Long): ByteArray?
    external fun end(session: Long)
    external fun unload(model: Long)
}
