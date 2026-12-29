package ir.sarvak.app.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.sarvak.app.speech.Dictation
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.ui.theme.TypeLine
import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.util.MediaUtils

/** پرسیدن اجازه‌ی میکروفون، از هر جای برنامه؛ صفحه‌ی اصلی آن را پر می‌کند. */
object MicAccess {
    var ask: (then: () -> Unit) -> Unit = { }
}

/** پیام پایان یک نوبت؛ null یعنی همه‌چیز درست بود. */
fun voiceProblem(problem: Dictation.Problem?, heard: Boolean): String? = when {
    problem == Dictation.Problem.MIC -> "میکروفون در دسترس نیست. شاید برنامه‌ی دیگری از آن استفاده می‌کند."
    problem == Dictation.Problem.ENGINE -> "نوشتن با صدا روی این گوشی کار نکرد."
    !heard -> "صدایی شنیده نشد."
    else -> null
}

/** نوشته‌ی پیشین می‌ماند و گفته‌ی تازه با یک فاصله دنبالش می‌آید. */
fun withSpoken(before: String, spoken: String): String =
    if (before.isEmpty() || before.last().isWhitespace()) before + spoken else "$before $spoken"

/** نوشتن با صدا برای یک جای ساده‌ی نوشتن؛ هر نوبت در پایان یک متن کامل می‌دهد. */
class VoiceTyping(private val context: Context) {
    val dictation = Dictation(context)
    var active by mutableStateOf(false)
        private set
    private var gone = false

    fun start(onText: (String) -> Unit) = MicAccess.ask {
        if (active || gone) return@ask
        var heard = ""
        active = true
        dictation.start({ heard = it.trim() }) { problem ->
            active = false
            if (heard.isNotEmpty()) onText(heard)
            voiceProblem(problem, heard.isNotEmpty())?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        }
    }

    /** پایان حرف زدن؛ متن کمی بعد می‌رسد. */
    fun finish() = dictation.stop()

    fun cancel() {
        dictation.drop()
        active = false
    }

    internal fun leave() {
        gone = true
        cancel()
        Dictation.release()
    }
}

@Composable
fun rememberVoiceTyping(): VoiceTyping {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val voice = remember { VoiceTyping(context) }
    DisposableEffect(voice.active) {
        if (voice.active) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(lifecycle) {
        val watcher = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) voice.finish() }
        lifecycle.addObserver(watcher)
        onDispose { lifecycle.removeObserver(watcher); voice.leave() }
    }
    return voice
}

/** هنگام حرف زدن فقط موج صدا و زمان دیده می‌شود؛ ✕ لغو می‌کند و فلش آن را به متن تبدیل می‌کند. */
@Composable
fun DictationBar(dictation: Dictation, onCancel: () -> Unit, onDone: () -> Unit) {
    val extra = LocalSarvakColors.current
    val listening = dictation.phase == Dictation.Phase.LISTENING
    val onYellow = if (extra.groupedBg == Color.Black) Color.Black else Color.White
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).iosPressScale(pressedScale = 0.92f, onClick = onCancel), contentAlignment = Alignment.Center) {
                Box(Modifier.size(42.dp).background(extra.mutedText.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(NotesGlyphs.Close, contentDescription = "لغو نوشتن با صدا", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                }
            }
            androidx.compose.animation.Crossfade(listening, Modifier.weight(1f).padding(horizontal = 8.dp), tween(220), label = "dictation") { on ->
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (on) Arrangement.spacedBy(10.dp) else Arrangement.Center) {
                    if (on) {
                        val seconds = dictation.ticks / 10
                        Text(
                            MediaUtils.formatDuration(seconds * 1000), fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, maxLines = 1, softWrap = false,
                            color = extra.mutedText, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 44.dp)
                        )
                        SoundWave(dictation, extra.note, Modifier.weight(1f).height(40.dp))
                    } else Text("در حال نوشتن…", fontSize = TypeSize.body, lineHeight = TypeLine.body, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Box(Modifier.size(48.dp).iosPressScale(pressedScale = 0.92f, onClick = { if (listening) onDone() }), contentAlignment = Alignment.Center) {
                Box(Modifier.size(42.dp).background(extra.note, CircleShape), contentAlignment = Alignment.Center) {
                    if (listening) Icon(Icons.Rounded.ArrowUpward, contentDescription = "تبدیل به متن", tint = onYellow, modifier = Modifier.size(23.dp))
                    else androidx.compose.material3.CircularProgressIndicator(color = onYellow, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** موج صدای خود گوینده: تازه‌ترین لحظه سمت چپ، کنار دکمه‌ی فلش، زاده می‌شود و نرم به راست می‌رود. */
@Composable
private fun SoundWave(dictation: Dictation, color: Color, modifier: Modifier) {
    val slide = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(dictation.ticks) { slide.snapTo(0f); slide.animateTo(1f, tween(110, easing = androidx.compose.animation.core.LinearEasing)) }
    androidx.compose.foundation.Canvas(modifier.semantics { contentDescription = "در حال شنیدن" }) {
        val bar = 3.dp.toPx()
        val step = 6.dp.toPx()
        val count = (size.width / step).toInt()
        val from = dictation.levels
        for (i in 0..count) {
            val loud = from.getOrElse(from.size - 1 - i) { 0f }
            val x = (i + slide.value - 1f) * step + bar / 2f
            if (x < 0f || x > size.width) continue
            // تازه‌ترین میله از هیچ بلند می‌شود و دورترها کم‌رنگ می‌شوند
            val grown = if (i == 0) slide.value else 1f
            val tall = bar + (size.height - bar) * loud * grown
            drawLine(
                color.copy(alpha = 1f - 0.75f * (i / count.toFloat()).coerceIn(0f, 1f)), androidx.compose.ui.geometry.Offset(x, center.y - (tall - bar) / 2f), androidx.compose.ui.geometry.Offset(x, center.y + (tall - bar) / 2f + 0.01f),
                strokeWidth = bar, cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}
