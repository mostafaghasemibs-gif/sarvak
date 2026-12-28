package ir.sarvak.app.speech

import org.json.JSONArray

/** رویدادهای موتور را به متن یک‌تکه تبدیل می‌کند: کلمه‌های قطعی به‌علاوه‌ی کلمه‌هایی که هنوز ممکن است عوض شوند. */
class Transcript {
    private val done = mutableListOf<String>()
    private var open = emptyList<String>()

    val text: String get() = (done + open).joinToString(" ")

    fun take(json: String) {
        if (json.isBlank()) return
        val events = JSONArray(json)
        for (i in 0 until events.length()) {
            val e = events.getJSONObject(i)
            when (e.optString("type")) {
                "commit" -> { done += words(e.optJSONArray("words")); open = emptyList() }
                "replace" -> { done.clear(); done += words(e.optJSONArray("words")); open = emptyList() }
                "partial" -> open = words(e.optJSONArray("open")) + words(e.optJSONArray("tail"))
            }
        }
    }

    // موتور برای جمله‌ی نیمه‌تمام خودش «...» می‌گذارد؛ گوینده آن را نگفته است
    private fun words(list: JSONArray?): List<String> = List(list?.length() ?: 0) { list!!.getJSONObject(it).optString("text") }
        .map { it.trim().removeSuffix("...").removeSuffix("…") }.filter { it.isNotEmpty() }
}
