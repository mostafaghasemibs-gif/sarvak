package ir.sarvak.app.util

import java.io.IOException

/** علت خطا به فارسی ساده. پیام‌های خود برنامه همان می‌مانند و پیام انگلیسی سیستم هیچ‌وقت به کاربر نمی‌رسد. */
fun plainError(e: Throwable, otherwise: String = "انجام نشد. کمی بعد دوباره امتحان کنید."): String {
    val said = e.message.orEmpty()
    return when {
        generateSequence(e) { it.cause }.take(5).any { it is IOException } -> "اینترنت وصل نیست یا سرور جواب نمی‌دهد."
        said.any { it in '\u0600'..'\u06FF' } -> said
        else -> otherwise
    }
}
