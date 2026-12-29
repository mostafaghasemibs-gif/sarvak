package ir.sarvak.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

object MediaUtils {

    fun mediaDir(context: Context): File {
        val dir = File(context.filesDir, "media")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun cameraCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "camera")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val file = File(cameraCacheDir(context), "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /** عکس گالری، سبک و راست‌ایستاده، برای نشان دادن و برش. */
    fun openPhoto(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        // دوربین بیشتر گوشی‌ها عکس را خوابیده ذخیره و جهتش را جدا می‌نویسد
        val turn = runCatching {
            context.contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }
        }.getOrNull() ?: 1
        bitmap?.let { upright(it, turn) }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    private fun upright(bitmap: Bitmap, orientation: Int): Bitmap {
        val m = android.graphics.Matrix()
        when (orientation) {
            2 -> m.postScale(-1f, 1f)
            3 -> m.postRotate(180f)
            4 -> m.postScale(1f, -1f)
            5 -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            6 -> m.postRotate(90f)
            7 -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
            8 -> m.postRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    /** مربع انتخاب‌شده (چپ، بالا، ضلع) در یک پرونده‌ی تازه؛ عکس اصلی گالری دست نمی‌خورد. */
    fun saveSquare(context: Context, photo: Bitmap, square: Triple<Int, Int, Int>, maxSide: Int = 800): String? = try {
        val (left, top, side) = square
        val out = minOf(side, maxSide)
        val cut = Bitmap.createBitmap(out, out, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(cut).apply {
            drawColor(android.graphics.Color.WHITE)
            drawBitmap(photo, android.graphics.Rect(left, top, left + side, top + side), android.graphics.Rect(0, 0, out, out), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
        val file = File(mediaDir(context), "img_${UUID.randomUUID()}.jpg")
        val written = FileOutputStream(file).use { cut.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        cut.recycle()
        if (written) file.absolutePath else { file.delete(); null }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    /**
     * کپی و فشرده‌سازی هوشمند عکس برای حجم مناسب روی اینترنت موبایل ایران
     */
    /** عکسی که کاربر می‌گذارد؛ پیش از ذخیره و فرستادن سبک می‌شود. */
    fun saveCompressedImage(context: Context, sourceUri: Uri): Pair<String, File>? {
        val mediaUuid = UUID.randomUUID().toString()
        val file = File(mediaDir(context), "img_$mediaUuid.webp")
        return if (lighten(file) { context.contentResolver.openInputStream(sourceUri) }) mediaUuid to file else null
    }

    /** عکس درون پرونده‌ی اپل نوتس یا گوگل کیپ. اگر باز نشد، همان اصل نگه داشته می‌شود تا چیزی گم نشود. */
    fun saveImportedImage(context: Context, bytes: ByteArray, prefix: String, ext: String): Pair<String, File> {
        val mediaUuid = UUID.randomUUID().toString()
        val light = File(mediaDir(context), "${prefix}_$mediaUuid.webp")
        if (lighten(light) { bytes.inputStream() } && light.length() < bytes.size) return mediaUuid to light
        light.delete()
        return mediaUuid to File(mediaDir(context), "${prefix}_$mediaUuid.$ext").apply { writeBytes(bytes) }
    }

    /**
     * اندازه‌ی تازه‌ی عکس، هیچ‌وقت بزرگ‌تر از خودش. پهنای اسکرین‌شات دست نمی‌خورد تا مبلغ و شماره‌ی
     * پیگیری خوانا بماند، حتی اگر بلند باشد؛ عکس دوربین تا ضلع ۱۶۰۰ کوچک می‌شود.
     */
    fun lightSize(width: Int, height: Int): Pair<Int, Int> {
        val long = maxOf(width, height).coerceAtLeast(1)
        val short = minOf(width, height).coerceAtLeast(1)
        val scale = minOf(1f, maxOf(LONG_SIDE / long, minOf(SCREEN_WIDTH / short, TALLEST / long)))
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    private fun lighten(target: File, open: () -> InputStream?): Boolean = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val (w, h) = lightSize(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) sample *= 2
        val raw = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        if (raw == null) false else {
            // جهت عکس دوربین در پرونده‌ی تازه نوشته نمی‌شود؛ پس خود عکس راست می‌شود
            val turn = runCatching {
                open()?.use { android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }
            }.getOrNull() ?: 1
            val sized = if (raw.width == w && raw.height == h) raw else Bitmap.createScaledBitmap(raw, w, h, true)
            var ready = upright(sized, turn)
            if (ready.hasAlpha()) {
                // جای خالی عکس‌های بی‌زمینه سفید باشد، نه سیاه
                val paper = Bitmap.createBitmap(ready.width, ready.height, Bitmap.Config.ARGB_8888)
                android.graphics.Canvas(paper).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(ready, 0f, 0f, null) }
                ready = paper
            }
            @Suppress("DEPRECATION")
            val webp = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            val written = FileOutputStream(target).use { ready.compress(webp, QUALITY, it) }
            if (!written) target.delete()
            written
        }
    } catch (_: Exception) {
        target.delete()
        false
    } catch (_: OutOfMemoryError) {
        target.delete()
        false
    }

    private const val LONG_SIDE = 1600f
    private const val SCREEN_WIDTH = 1080f
    private const val TALLEST = 4800f
    private const val QUALITY = 75

    fun formatDuration(durationMs: Int?): String {
        val totalSec = ((durationMs ?: 0) / 1000).coerceAtLeast(0)
        val m = totalSec / 60
        val s = totalSec % 60
        return PersianDate.toPersianDigits(String.format(Locale.US, "%02d:%02d", m, s))
    }

    fun loadBitmapThumbnail(path: String, maxDim: Int = 900): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            val maxSide = maxOf(opts.outWidth, opts.outHeight)
            while (maxSide / sample > maxDim * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Exception) {
            null
        }
    }
}

class VoiceRecorder(private val context: Context) {
    private val lock = Any()
    @Volatile private var recorder: MediaRecorder? = null
    @Volatile private var currentFile: File? = null
    @Volatile private var currentUuid: String? = null
    @Volatile private var startedAtMs: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    /**
     * همیشه باید روی Dispatchers.IO صدا زده شود تا ترد اصلی UI هرگز هنگ نکند.
     */
    fun start(): Boolean = synchronized(lock) {
        stopAndDiscardLocked()
        val uuid = UUID.randomUUID().toString()
        val outFile = File(MediaUtils.mediaDir(context), "voice_$uuid.m4a")
        val attempts = listOf(44100 to 96000, 16000 to 64000, 0 to 0)
        for ((rate, bitrate) in attempts) {
            var r: MediaRecorder? = null
            try {
                r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                r.setAudioSource(MediaRecorder.AudioSource.MIC)
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                if (bitrate > 0) r.setAudioEncodingBitRate(bitrate)
                if (rate > 0) r.setAudioSamplingRate(rate)
                r.setOutputFile(outFile.absolutePath)
                r.prepare()
                r.start()
                recorder = r
                currentFile = outFile
                currentUuid = uuid
                startedAtMs = System.currentTimeMillis()
                return@synchronized true
            } catch (_: Throwable) {
                try { r?.reset() } catch (_: Throwable) {}
                try { r?.release() } catch (_: Throwable) {}
                try { if (outFile.exists()) outFile.delete() } catch (_: Throwable) {}
            }
        }
        false
    }

    /**
     * همیشه باید روی Dispatchers.IO صدا زده شود.
     * برمی‌گرداند: (mediaUuid, file, durationMs)
     */
    fun stopAndSave(): Triple<String, File, Int>? = synchronized(lock) {
        val r = recorder ?: return@synchronized null
        val file = currentFile ?: return@synchronized null
        val uuid = currentUuid ?: return@synchronized null
        val elapsed = System.currentTimeMillis() - startedAtMs
        val duration = elapsed.toInt().coerceAtLeast(500)
        return@synchronized try {
            // برخی چیپست‌های اندروید اگر stop زیر ۴۰۰ میلی‌ثانیه صدا زده شود هنگ یا کرش می‌کنند
            if (elapsed < 400L) {
                try { Thread.sleep(400L - elapsed) } catch (_: InterruptedException) {}
            }
            r.stop()
            r.release()
            recorder = null
            currentFile = null
            currentUuid = null
            if (file.exists() && file.length() > 0) Triple(uuid, file, duration) else null
        } catch (_: Throwable) {
            try { r.reset() } catch (_: Throwable) {}
            try { r.release() } catch (_: Throwable) {}
            recorder = null
            try { if (file.exists()) file.delete() } catch (_: Throwable) {}
            currentFile = null
            currentUuid = null
            null
        }
    }

    fun stopAndDiscard() = synchronized(lock) {
        stopAndDiscardLocked()
    }

    private fun stopAndDiscardLocked() {
        val r = recorder
        val f = currentFile
        recorder = null
        currentFile = null
        currentUuid = null
        if (r != null) {
            try { r.stop() } catch (_: Throwable) {}
            try { r.reset() } catch (_: Throwable) {}
            try { r.release() } catch (_: Throwable) {}
        }
        if (f != null) {
            try { if (f.exists()) f.delete() } catch (_: Throwable) {}
        }
    }
}

class VoicePlayer {
    @Volatile private var player: MediaPlayer? = null
    @Volatile var activeUuid: String? = null
        private set
    @Volatile private var isPrepared: Boolean = false

    fun play(
        uuid: String,
        path: String,
        onComplete: () -> Unit
    ): Boolean {
        return try {
            stop()
            val file = File(path)
            if (!file.exists()) return false
            val mp = MediaPlayer()
            isPrepared = false
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { ready ->
                if (player === ready) {
                    isPrepared = true
                    try { ready.start() } catch (_: Throwable) { stop(); onComplete() }
                }
            }
            mp.setOnCompletionListener {
                stop()
                onComplete()
            }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                onComplete()
                true
            }
            player = mp
            activeUuid = uuid
            mp.prepareAsync()
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    fun currentPositionMs(): Int = try { if (isPrepared) player?.currentPosition ?: 0 else 0 } catch (_: Throwable) { 0 }
    fun durationMs(): Int = try { if (isPrepared) player?.duration ?: 0 else 0 } catch (_: Throwable) { 0 }
    fun isPlaying(): Boolean = try { isPrepared && player?.isPlaying == true } catch (_: Throwable) { false }
    fun isActive(): Boolean = player != null

    fun stop() {
        val mp = player
        player = null
        activeUuid = null
        isPrepared = false
        if (mp != null) {
            try { if (mp.isPlaying) mp.stop() } catch (_: Throwable) {}
            try { mp.release() } catch (_: Throwable) {}
        }
    }
}
