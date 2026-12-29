package ir.sarvak.app.util

import kotlin.math.roundToInt

/** جای عکس زیر دایره‌ی انتخاب: [x] و [y] فاصله‌ی مرکز عکس از مرکز دایره به پیکسل صفحه. دایره همیشه پر می‌ماند. */
data class PhotoFrame(val zoom: Float = 1f, val x: Float = 0f, val y: Float = 0f) {

    fun scale(width: Int, height: Int, circle: Float): Float = circle / minOf(width, height) * zoom

    /** جابه‌جایی [dx]،[dy] و بزرگ‌نمایی [by] دور نقطه‌ی [atX]،[atY] که از مرکز دایره سنجیده می‌شود. */
    fun moved(width: Int, height: Int, circle: Float, by: Float, dx: Float, dy: Float, atX: Float = 0f, atY: Float = 0f): PhotoFrame {
        val next = (zoom * by).coerceIn(1f, MAX_ZOOM)
        val k = next / zoom
        val base = circle / minOf(width, height) * next
        val roomX = ((width * base - circle) / 2).coerceAtLeast(0f)
        val roomY = ((height * base - circle) / 2).coerceAtLeast(0f)
        return PhotoFrame(next, (atX + (x - atX) * k + dx).coerceIn(-roomX, roomX), (atY + (y - atY) * k + dy).coerceIn(-roomY, roomY))
    }

    /** مربع برش در خود عکس: چپ، بالا، ضلع. */
    fun square(width: Int, height: Int, circle: Float): Triple<Int, Int, Int> {
        val s = scale(width, height, circle)
        val side = (circle / s).roundToInt().coerceIn(1, minOf(width, height))
        return Triple(
            (width / 2f - x / s - side / 2f).roundToInt().coerceIn(0, width - side),
            (height / 2f - y / s - side / 2f).roundToInt().coerceIn(0, height - side), side
        )
    }

    companion object { const val MAX_ZOOM = 6f }
}
