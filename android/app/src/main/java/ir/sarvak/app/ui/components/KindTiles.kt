package ir.sarvak.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.sarvak.app.data.model.EntryEntity
import ir.sarvak.app.data.model.EntryType
import ir.sarvak.app.ui.theme.TypeLine
import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.util.Meeting
import ir.sarvak.app.util.OkrCodec
import ir.sarvak.app.util.Outcomes
import ir.sarvak.app.util.PersianDate

/*
 * نشان هر نوع، هم‌خانواده‌ی برگه‌ی تقویم جلسه: برگه‌ی سفید با یک شکل ساده و یک رنگ.
 * در تم تیره هم سفید می‌ماند تا با یک نگاه پیدا شود.
 */

private val Red = Color(0xFFFF3B30)
private val Blue = Color(0xFF007AFF)
private val Green = Color(0xFF34C759)
private val Indigo = Color(0xFF5856D6)
private val Slate = Color(0xFF48566A)

@Composable
fun KindTile(entry: EntryEntity, onToggleDone: () -> Unit, modifier: Modifier = Modifier) {
    val sheet = modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
    when {
        Meeting.isMeeting(entry) -> CalendarTile(entry.dueAt ?: entry.createdAt, sheet)
        entry.type == EntryType.ACTION -> TickTile(entry.isDone, Outcomes.isUnfinished(entry), sheet, onToggleDone)
        entry.type == EntryType.DEAL -> CoinTile(sheet)
        entry.type == EntryType.OKR -> TargetTile(remember(entry.subtasksJson) { OkrCodec.decode(entry.subtasksJson).overallProgress / 100f }, sheet)
        else -> WordsTile(sheet)
    }
}

/** برگه‌ی تقویم با نوار قرمز، مثل نشان تقویم گوشی. */
@Composable
private fun CalendarTile(at: Long, modifier: Modifier) {
    val parts = remember(at) { PersianDate.formatDate(at).split(' ') }
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "جلسه" }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(19.dp).background(Red), contentAlignment = Alignment.Center) {
            Text(parts.getOrNull(1).orEmpty(), fontSize = TypeSize.caption2, lineHeight = TypeLine.caption2, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, color = Color.White)
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(parts.firstOrNull().orEmpty(), fontSize = TypeSize.heading1, lineHeight = TypeLine.heading1, fontWeight = FontWeight.Bold, maxLines = 1, color = Color(0xFF1C1C1E))
        }
    }
}

/** اقدام: دایره‌ای که با زدنش نتیجه ثبت می‌شود. باز آبی، انجام‌شده سبز، نیمه‌کاره‌مانده خاکستری. */
@Composable
private fun TickTile(done: Boolean, closed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fill by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 420f), label = "tileTick")
    Canvas(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics { contentDescription = if (done) "برگرداندن" else "ثبت نتیجه" }
    ) {
        val r = size.minDimension * 0.3f
        if (fill < 1f) drawCircle(Blue, r, style = Stroke(3.dp.toPx()))
        if (fill > 0f) drawCircle(if (closed) Color(0xFF8E8E93) else Green, (r + 1.5.dp.toPx()) * fill)
        val mark = Path().apply {
            if (done && closed) { moveTo(center.x - r * 0.45f, center.y); lineTo(center.x + r * 0.45f, center.y) }
            else { moveTo(center.x - r * 0.45f, center.y + r * 0.04f); lineTo(center.x - r * 0.12f, center.y + r * 0.37f); lineTo(center.x + r * 0.48f, center.y - r * 0.34f) }
        }
        drawPath(mark, if (done) Color.White else Blue.copy(alpha = 0.35f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** معامله: دایره‌ی سبز ساده با نشان دلار. */
@Composable
private fun CoinTile(modifier: Modifier) {
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = "معامله" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawCircle(Green, size.minDimension * 0.33f) }
        Text("$", fontSize = TypeSize.heading1, lineHeight = TypeLine.heading1, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

/** هدف: سیبل، با حلقه‌ای که پیشرفت را پر می‌کند. */
@Composable
private fun TargetTile(part: Float, modifier: Modifier) {
    val progress by animateFloatAsState(part.coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = 260f), label = "tileGoal")
    Canvas(modifier.semantics { contentDescription = "هدف" }) {
        val r = size.minDimension * 0.34f
        val line = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Indigo.copy(alpha = 0.18f), r, style = line)
        if (progress > 0f) drawArc(Indigo, -90f, 360f * progress, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = line)
        drawCircle(Red, r * 0.56f)
        drawCircle(Color.White, r * 0.36f)
        drawCircle(Red, r * 0.18f)
    }
}

/** بازخورد: حباب ساده‌ی گفتگو با دو خط نوشته. */
@Composable
private fun WordsTile(modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "بازخورد" }) {
        val w = size.width
        val bubble = Path().apply {
            addOval(Rect(w * 0.16f, w * 0.19f, w * 0.84f, w * 0.73f))
            val tail = Path().apply {
                moveTo(w * 0.27f, w * 0.60f)
                cubicTo(w * 0.29f, w * 0.70f, w * 0.26f, w * 0.78f, w * 0.20f, w * 0.83f)
                cubicTo(w * 0.32f, w * 0.84f, w * 0.42f, w * 0.79f, w * 0.48f, w * 0.71f)
                close()
            }
            op(this, tail, PathOperation.Union)
        }
        drawPath(bubble, Slate)
        val line = 2.6.dp.toPx()
        drawLine(Color.White, Offset(w * 0.34f, w * 0.40f), Offset(w * 0.66f, w * 0.40f), line, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.45f, w * 0.52f), Offset(w * 0.66f, w * 0.52f), line, StrokeCap.Round)
    }
}
