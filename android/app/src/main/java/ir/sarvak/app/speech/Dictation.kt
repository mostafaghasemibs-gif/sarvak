package ir.sarvak.app.speech

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.zip.GZIPInputStream
import kotlin.concurrent.thread
import kotlin.math.sqrt

/** یک نوبت گوش دادن: صدا می‌گیرد و رویدادهای متن برمی‌گرداند. */
interface SpeechEngine {
    fun push(pcm: FloatArray, n: Int): String
    fun finish(): String
    fun close()
}

interface Microphone {
    /** تعداد نمونه‌های خوانده‌شده؛ منفی یعنی میکروفون قطع شد. */
    fun read(into: ShortArray): Int
    fun close()
}

/**
 * نوشتن با صدا، کامل داخل گوشی. نه صدا ذخیره می‌شود و نه چیزی به اینترنت می‌رود.
 * همه‌ی خبرها روی نخ اصلی داده می‌شوند.
 */
class Dictation(private val context: Context) {
    enum class Phase { OFF, LISTENING, WRITING }
    enum class Problem { MIC, ENGINE }

    var phase by mutableStateOf(Phase.OFF)
        private set

    /** بلندی صدا از ۰ تا ۱ در هر یک‌دهم ثانیه، تازه‌ترین آخر؛ برای موج روی صفحه. */
    val levels = mutableStateListOf<Float>()

    /** چند یک‌دهم ثانیه شنیده شده. */
    var ticks by mutableIntStateOf(0)
        private set

    private class Turn(val onText: (String) -> Unit, val onEnd: (Problem?) -> Unit) {
        val sound = LinkedBlockingQueue<FloatArray>()
        @Volatile var listening = true
        @Volatile var dropped = false
    }

    private val main = Handler(Looper.getMainLooper())
    private var turn: Turn? = null

    fun start(onText: (String) -> Unit, onEnd: (Problem?) -> Unit) {
        if (turn != null) return
        val t = Turn(onText, onEnd)
        turn = t
        phase = Phase.LISTENING
        levels.clear()
        ticks = 0
        // ضبط از همان لحظه شروع می‌شود؛ تا موتور آماده شود صدا در صف می‌ماند و چیزی جا نمی‌افتد
        thread(name = "dictation-mic") { listen(t) }
        engineThread.execute { write(t) }
    }

    /** پایان حرف زدن؛ آخرین کلمه‌ها نوشته می‌شوند و بعد onEnd می‌آید. */
    fun stop() {
        val t = turn ?: return
        t.listening = false
        phase = Phase.WRITING
    }

    /** قطع فوری، بدون هیچ خبر دیگری. */
    fun drop() {
        val t = turn ?: return
        t.dropped = true
        t.listening = false
        turn = null
        phase = Phase.OFF
    }

    private fun end(t: Turn, problem: Problem?) = main.post {
        t.listening = false
        if (turn !== t) return@post
        turn = null
        phase = Phase.OFF
        t.onEnd(problem)
    }

    private fun listen(t: Turn) {
        val mic = runCatching { openMic() }.getOrNull()
        try {
            if (mic == null) {
                t.dropped = true
                end(t, Problem.MIC)
                return
            }
            val chunk = ShortArray(CHUNK)
            while (t.listening) {
                val n = mic.read(chunk)
                if (n < 0) { main.post { if (turn === t) stop() }; break }
                if (n == 0) continue
                var sum = 0f
                val pcm = FloatArray(n) { i -> (chunk[i] / 32768f).also { v -> sum += v * v } }
                t.sound.put(pcm)
                val loud = (sqrt(sum / n) * 9f).coerceIn(0f, 1f)
                main.post { if (turn === t && phase == Phase.LISTENING) { levels += loud; if (levels.size > WAVE) levels.removeAt(0); ticks++ } }
            }
        } finally {
            runCatching { mic?.close() }
            t.sound.put(END)
        }
    }

    private fun write(t: Turn) {
        var engine: SpeechEngine? = null
        try {
            engine = openEngine(context.applicationContext) ?: run { t.dropped = true; end(t, Problem.ENGINE); return }
            val transcript = Transcript()
            var shown = ""
            fun show(json: String) {
                transcript.take(json)
                val now = transcript.text
                if (now == shown) return
                shown = now
                main.post { if (turn === t) t.onText(now) }
            }
            while (true) {
                val pcm = t.sound.take()
                if (t.dropped) return
                if (pcm === END) break
                show(engine.push(pcm, pcm.size))
            }
            show(engine.finish())
            end(t, null)
        } catch (_: Throwable) {
            end(t, Problem.ENGINE)
        } finally {
            runCatching { engine?.close() }
        }
    }

    companion object {
        const val RATE = 16000
        private const val CHUNK = RATE / 10
        const val WAVE = 60
        private val END = FloatArray(0)

        // موتور روی یک نخ ثابت می‌ماند، چون همان نخ به هسته‌های پرقدرت بسته می‌شود
        private val engineThread = Executors.newSingleThreadExecutor { r -> Thread(r, "dictation").apply { isDaemon = true } }

        internal var openMic: () -> Microphone? = ::PhoneMicrophone
        internal var openEngine: (Context) -> SpeechEngine? = LocalEngine::open

        /** حافظه‌ی مدل (حدود ۴۵ مگابایت) را آزاد می‌کند. */
        fun release() = engineThread.execute { LocalEngine.unload() }
    }
}

@SuppressLint("MissingPermission")
private class PhoneMicrophone : Microphone {
    private val record: AudioRecord

    init {
        val min = AudioRecord.getMinBufferSize(Dictation.RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, Dictation.RATE, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, maxOf(min, Dictation.RATE * 2)
        )
        try {
            record.startRecording()
            check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING)
        } catch (e: Throwable) {
            record.release()
            throw e
        }
    }

    override fun read(into: ShortArray) = record.read(into, 0, into.size)
    override fun close() {
        runCatching { record.stop() }
        record.release()
    }
}

/** موتور TinyASR با مدل فارسی که همراه خود برنامه است. */
private object LocalEngine {
    private var model = 0L

    fun open(context: Context): SpeechEngine? {
        if (!TinyAsr.ready) return null
        if (model == 0L) {
            val dir = File(context.noBackupFilesDir, "asr").apply { mkdirs() }
            model = TinyAsr.load(unpack(context, dir, "fa").path, unpack(context, dir, "vad").path)
        }
        val session = if (model == 0L) 0L else TinyAsr.begin(model)
        if (session == 0L) return null
        return object : SpeechEngine {
            override fun push(pcm: FloatArray, n: Int) = TinyAsr.push(session, pcm, n).text()
            override fun finish() = TinyAsr.finish(session).text()
            override fun close() = TinyAsr.end(session)
        }
    }

    fun unload() {
        if (model != 0L) TinyAsr.unload(model)
        model = 0L
    }

    private fun ByteArray?.text() = this?.toString(Charsets.UTF_8).orEmpty()

    /** بار اول مدل از داخل برنامه باز می‌شود. نیمه‌کاره ماندن خرابش نمی‌کند، چون نام نهایی آخر کار گذاشته می‌شود. */
    private fun unpack(context: Context, dir: File, name: String): File {
        val out = File(dir, "$name-$VERSION")
        if (out.exists()) return out
        dir.listFiles { f -> f.name.startsWith("$name-") }?.forEach { it.delete() }
        val part = File(dir, "$name.part")
        GZIPInputStream(context.assets.open("asr/$name.bin"), 1 shl 16).use { from -> part.outputStream().use { from.copyTo(it, 1 shl 16) } }
        check(part.renameTo(out))
        return out
    }

    /** با عوض شدن فایل‌های assets/asr این عدد هم باید عوض شود. */
    private const val VERSION = 1
}
