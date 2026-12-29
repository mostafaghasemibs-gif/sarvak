package ir.sarvak.app.ui.components

import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.ui.theme.TypeLine
import android.util.Patterns
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.sarvak.app.data.model.ActionPriority
import ir.sarvak.app.data.model.ActionRepeat
import ir.sarvak.app.util.ActionLane
import ir.sarvak.app.util.ActionSubtaskCodec
import ir.sarvak.app.data.model.ContactEntity
import ir.sarvak.app.data.model.EntryEntity
import ir.sarvak.app.data.model.EntryType
import ir.sarvak.app.util.OkrCodec
import ir.sarvak.app.data.model.SmsStatus
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.util.ActionLanes
import ir.sarvak.app.util.Ink
import ir.sarvak.app.util.Meeting
import ir.sarvak.app.util.Outcomes
import ir.sarvak.app.util.PersianDate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow

/** جای زائده‌ی کوچک کنار حباب؛ حباب‌ها و کارت‌ها همه این جا را دارند تا لبه‌هایشان در یک خط بماند. */
private val TAIL = 6.dp
private val CORNER = 19.dp

/** حباب پیام: گوشه‌های گرد، و برای آخرین پیام هر دسته یک دنباله‌ی کوچک رو به گوینده. */
class BubbleShape(private val right: Boolean, private val tail: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val t = TAIL.toPx()
        val r = CORNER.toPx().coerceAtMost(size.height / 2f)
        val w = size.width
        val h = size.height
        val body = Path().apply { addRoundRect(RoundRect(Rect(if (right) 0f else t, 0f, if (right) w - t else w, h), CornerRadius(r))) }
        if (!tail) return Outline.Generic(body)
        fun x(v: Float) = if (right) w - v else v
        val drop = Path().apply {
            moveTo(x(t), h - r)
            cubicTo(x(t), h - 6.dp.toPx(), x(t * 0.72f), h - 2.dp.toPx(), x(0f), h - 0.4.dp.toPx())
            cubicTo(x(t * 0.9f), h + 0.4.dp.toPx(), x(t * 1.9f), h - 1.2.dp.toPx(), x(t * 2.7f), h - 4.6.dp.toPx())
            lineTo(x(t * 2.7f), h - r)
            close()
        }
        Outline.Generic(Path().apply { op(body, drop, PathOperation.Union) })
    }
}

/** رنگ‌های درون یک حباب. */
class BubbleInk(val text: Color, val soft: Color, val link: Color, val accent: Color, val bad: Color)

@Composable
private fun isNight() = LocalSarvakColors.current.groupedBg == Color(0xFF000000)

@Composable
fun chatPaper(): Color = if (isNight()) Color.Black else Color.White

@Composable
fun chatGrey(): Color = if (isNight()) Color(0xFF26252A) else Color(0xFFE9E9EB)

/** کارت پیامک‌شده: همان آبی حباب پیام، ولی کم‌رنگ؛ تا رنگ نشان‌ها، وضعیت و موعد روی آن خوانا بماند. */
@Composable
fun chatBlue(): Color = if (isNight()) Color(0xFF12355E) else Color(0xFFD6E8FF)

@Composable
private fun cardInk(sent: Boolean): BubbleInk {
    val ink = inkOf(false)
    if (!sent) return ink
    return if (isNight()) BubbleInk(ink.text, Color(0xFFB4C6DC), Color(0xFF8CC4FF), ink.accent, Color(0xFFFF9A93))
    else BubbleInk(ink.text, Color(0xFF465A73), Color(0xFF0056B8), ink.accent, Color(0xFFB3170E))
}

@Composable
private fun inkOf(sent: Boolean): BubbleInk {
    val extra = LocalSarvakColors.current
    return if (sent) BubbleInk(Color.White, Color.White.copy(alpha = 0.82f), Color.White, Color.White, Color.White)
    else BubbleInk(MaterialTheme.colorScheme.onSurface, if (isNight()) Color(0xFF9B9BA1) else Color(0xFF6A6A70), if (isNight()) Color(0xFF4DA3FF) else Color(0xFF0068DA), extra.note, extra.red)
}

/**
 * زمینه‌ی حباب. آنچه با پیامک به دست خود فرد رسیده آبی است و مثل آی‌مسیج رنگش به جای حباب در صفحه بستگی دارد:
 * بالا روشن‌تر، پایین پررنگ‌تر.
 */
private fun Modifier.bubbleFill(shape: Shape, sent: Boolean, grey: Color): Modifier = composed {
    val screen = LocalConfiguration.current.screenHeightDp
    var y by remember { mutableFloatStateOf(0f) }
    this.then(if (sent) Modifier.onGloballyPositioned { y = it.positionInRoot().y } else Modifier).clip(shape).drawBehind {
        if (sent) drawRect(Brush.verticalGradient(listOf(Color(0xFF2A93FF), Color(0xFF0A70EC)), startY = -y, endY = screen.dp.toPx() - y))
        else drawRect(grey)
    }
}

/** نشانی‌های اینترنتی داخل متن، قابل لمس. */
private fun linked(text: String, link: Color): AnnotatedString {
    val found = Patterns.WEB_URL.toRegex().findAll(text).filter { m -> m.value.contains("://") || m.value.startsWith("www.") }.toList()
    if (found.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        found.forEach { m ->
            val url = if (m.value.contains("://")) m.value else "https://${m.value}"
            addLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(color = link, textDecoration = TextDecoration.Underline))), m.range.first, m.range.last + 1)
        }
    }
}

/** متنی که حرف فارسی دارد از راست چیده می‌شود، متن انگلیسی از چپ. */
private fun sideOf(text: String): TextAlign = if (text.any { it in '\u0600'..'\u06FF' }) TextAlign.Right else TextAlign.Left

private val JUNK = listOf("☐", "□", "|")

/** پیامی که با پیامک فرستاده شده و لغو نشده؛ سمت چپ، و اگر نوشته باشد آبی. هرچه برای خود کاربر است سمت راست می‌آید. */
fun reached(e: EntryEntity): Boolean = !e.isLocked && e.sentViaSms && e.smsStatus != SmsStatus.CANCELLED

/** هر چیزی جز نوشته، عکس و صدا: کارت با نشان خودش. */
fun isChatCard(e: EntryEntity): Boolean = !e.isLocked && e.mediaType != "image" && e.mediaType != "audio" && e.type != EntryType.NOTE

/**
 * یک ردیف گفتگو. [last] یعنی آخرین حباب از یک دسته‌ی پشت سر هم؛ دنباله فقط کنار آن می‌آید.
 * مثل آی‌مسیج کنار حباب نه عکس هست و نه ساعت؛ ساعت وسط صفحه، میان دسته‌ها نوشته می‌شود.
 * [receipt] نوشته‌ی ریز زیر آخرین پیامک است.
 */
@Composable
fun ChatRow(
    entry: EntryEntity, contact: ContactEntity, last: Boolean, receipt: String?,
    isPlayingVoice: Boolean, voiceProgress: Float,
    onToggleVoicePlay: () -> Unit, onOpenImage: (String) -> Unit, onToggleDone: () -> Unit, onToggleSubtask: (String) -> Unit,
    onOpen: () -> Unit, onOpenMenu: () -> Unit
) {
    val extra = LocalSarvakColors.current
    val sent = reached(entry)
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalAlignment = if (sent) Alignment.Start else Alignment.End) {
        Box(Modifier.widthIn(max = bubbleMax(LocalConfiguration.current.screenWidthDp.dp))) {
            val touch = Modifier.iosPressClickable(onLongClick = onOpenMenu, onClick = onOpen)
            if (isChatCard(entry)) KindCard(entry, contact, sent, touch, onToggleDone, onToggleSubtask)
            else Bubble(entry, sent, last, touch, isPlayingVoice, voiceProgress, onToggleVoicePlay, onOpenImage, onOpenMenu)
        }
        if (receipt != null) Text(receipt, fontSize = TypeSize.caption1, lineHeight = TypeLine.caption1, color = extra.mutedText, modifier = Modifier.padding(start = 10.dp, top = 2.dp))
    }
}

/** فقط آنچه از حالت عادی بیرون است؛ «کار خودم» و اولویت معمولی گفتن ندارد. */
private fun detailsOf(e: EntryEntity, who: String): String = buildList {
    if (e.type == EntryType.ACTION && !Meeting.isMeeting(e)) {
        ActionLanes.of(e).takeIf { it != ActionLane.MINE }?.let { add(ActionLanes.title(it, who)) }
        if (e.priority >= ActionPriority.HIGH.level) add(ActionPriority.HIGH.label)
        if (e.repeatRule.isNotEmpty()) add(ActionRepeat.fromKey(e.repeatRule).label)
    }
    Outcomes.label(e).takeIf { it.isNotEmpty() }?.let { add(it) }
    if (e.type == EntryType.DEAL && e.isDone) add("تسویه شد")
}.joinToString(" · ")

@Composable
private fun Bubble(
    entry: EntryEntity, sent: Boolean, last: Boolean, touch: Modifier, isPlayingVoice: Boolean, voiceProgress: Float,
    onToggleVoicePlay: () -> Unit, onOpenImage: (String) -> Unit, onOpenMenu: () -> Unit
) {
    val ink = inkOf(sent)
    val shape = remember(sent, last) { BubbleShape(!sent, last) }
    val grey = chatGrey()
    val fill = Modifier.landing(entry.uuid).bubbleFill(shape, sent, grey)
    val inner = Modifier.padding(start = if (sent) TAIL else 0.dp, end = if (sent) 0.dp else TAIL)
    if (entry.isLocked) {
        Row(fill.then(touch).then(inner).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ink.accent, modifier = Modifier.size(17.dp))
            Text("نکته‌ی قفل‌شده", fontSize = TypeSize.callout, lineHeight = TypeLine.callout, color = ink.text)
        }
        return
    }
    val caption = entry.content.trim().takeIf { it.isNotEmpty() && it != "تصویر پیوست‌شده" && it != "یادداشت صوتی" }
    if (entry.mediaType == "image") {
        Column(horizontalAlignment = if (sent) Alignment.Start else Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(inner.landing(entry.uuid)) { PhotoBubble(entry.mediaLocalPath, onClick = onOpenImage, onLongClick = onOpenMenu) }
            if (caption != null) Box(Modifier.bubbleFill(shape, sent, grey).then(touch).then(inner)) { BubbleText(caption, ink) }
        }
        return
    }
    if (entry.mediaType == "audio") {
        Column(fill.iosPressClickable(onLongClick = onOpenMenu, onClick = onToggleVoicePlay).then(inner).width(236.dp)) {
            VoiceNoteBubble(isPlaying = isPlayingVoice, progress = voiceProgress, durationMs = entry.mediaDurationMs, onTogglePlay = onToggleVoicePlay, color = Color.Transparent, ink = ink.text)
            if (caption != null) Box(touch) { BubbleText(caption, ink) }
        }
        return
    }
    Column(fill.then(touch).then(inner).padding(horizontal = 14.dp, vertical = 8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column {
                val title = entry.title.trim()
                if (title.isNotEmpty()) Text(title, fontSize = TypeSize.body, lineHeight = TypeLine.body, fontWeight = FontWeight.SemiBold, textAlign = sideOf(title), color = ink.text)
                val body = remember(entry.content) { linesOf(entry).joinToString("\n") }
                if (body.isNotEmpty()) Text(
                    remember(body, ink.link) { linked(body, ink.link) }, textAlign = sideOf(body), fontSize = TypeSize.body, lineHeight = TypeLine.body,
                    maxLines = 14, overflow = TextOverflow.Ellipsis, color = ink.text
                )
            }
        }
        val drawing = remember(entry.richJson) { Ink.firstOf(entry.richJson) }
        if (drawing.isNotEmpty()) InkThumb(drawing, Modifier.padding(vertical = 6.dp).width(230.dp).height(130.dp))
        DueLine(entry, ink)
    }
}

private fun linesOf(e: EntryEntity): List<String> = e.content.lines().map { it.trim() }.filter { it.isNotEmpty() && it !in JUNK }

@Composable
private fun BubbleText(text: String, ink: BubbleInk) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(remember(text, ink.link) { linked(text, ink.link) }, textAlign = sideOf(text), fontSize = TypeSize.body, lineHeight = TypeLine.body, maxLines = 14, overflow = TextOverflow.Ellipsis, color = ink.text, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@Composable
private fun DueLine(entry: EntryEntity, ink: BubbleInk) {
    val at = entry.reminderAt ?: entry.dueAt ?: return
    val late = entry.type == EntryType.ACTION && !entry.isDone && entry.dueAt != null && entry.dueAt < System.currentTimeMillis()
    val color = if (late) ink.bad else ink.soft
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(if (entry.reminderAt != null && !entry.isDone) Icons.Rounded.NotificationsActive else Icons.Rounded.Schedule, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text("${if (late) "گذشته از موعد · " else ""}${PersianDate.formatShortDate(at)} · ${PersianDate.formatTime(at)}", fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, color = color)
    }
}

@Composable
private fun Subtasks(entry: EntryEntity, ink: BubbleInk, onToggle: (String) -> Unit) {
    val steps = remember(entry.subtasksJson) { ActionSubtaskCodec.decode(entry.subtasksJson) }
    if (steps.isEmpty()) return
    Column(Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)) {
        steps.forEach { st ->
            Row(
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onToggle(st.id) }.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(if (st.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = if (st.done) ink.accent else ink.soft, modifier = Modifier.size(19.dp))
                Text(st.text, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, textDecoration = if (st.done) TextDecoration.LineThrough else null, color = if (st.done) ink.soft else ink.text)
            }
        }
    }
}

/**
 * اقدام، جلسه، معامله، بازخورد و OKR: همه یک قالب دارند. نشان در سمت راست می‌گوید این چیست، نوشته کنار آن می‌آید.
 * پیامک‌شده سمت چپ می‌نشیند، آبی کم‌رنگ است و مثل حباب پیام دنباله دارد؛ بقیه خاکستری و بی‌دنباله‌اند.
 */
@Composable
private fun KindCard(entry: EntryEntity, contact: ContactEntity, sent: Boolean, touch: Modifier, onToggleDone: () -> Unit, onToggleSubtask: (String) -> Unit) {
    val ink = cardInk(sent)
    val shape = remember(sent) { if (sent) BubbleShape(right = false, tail = true) else RoundedCornerShape(CORNER) }
    val lines = remember(entry.content) { linesOf(entry) }
    val text = lines.joinToString("\n")
    val details = detailsOf(entry, contact.name)
    Box(Modifier.padding(end = if (sent) 0.dp else TAIL).landing(entry.uuid)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                Modifier.width(if (sent) 284.dp + TAIL else 284.dp).bubbleFill(shape, false, if (sent) chatBlue() else chatGrey()).then(touch)
                    .then(if (sent) Modifier.semantics { stateDescription = "پیامک شد" } else Modifier).absolutePadding(left = if (sent) TAIL else 0.dp).padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KindTile(entry, onToggleDone)
                    Column(Modifier.weight(1f)) {
                        when {
                            Meeting.isMeeting(entry) -> {
                                CardTitle(Meeting.topic(entry).ifBlank { "جلسه با ${contact.name}" }, ink)
                                if (entry.dueAt != null) CardLine(Meeting.whenLabel(entry.dueAt), ink)
                                if (entry.isDone) CardLine(if (Outcomes.isUnfinished(entry)) "برگزار نشد" else "برگزار شد", ink) else CardLine(details, ink)
                            }
                            entry.type == EntryType.DEAL -> {
                                val money = entry.amount?.let { PersianDate.formatMoney(it) }
                                val first = lines.firstOrNull().orEmpty().let { l -> if (money != null) l.removeSuffix("— $money").trim() else l }
                                CardTitle(money ?: first, ink)
                                if (money != null) CardLine(first, ink)
                                CardLine(lines.drop(1).joinToString("\n"), ink)
                                val way = when {
                                    first.contains("طلب") || first.contains("بدهی") -> ""
                                    first.startsWith("پرداخت") || first.startsWith("فروش") -> "طلب شما"
                                    first.startsWith("دریافت") || first.startsWith("خرید") -> "بدهی شما"
                                    else -> ""
                                }
                                CardLine(listOf(way, details).filter { it.isNotEmpty() }.joinToString(" · "), ink)
                            }
                            entry.type == EntryType.OKR -> {
                                val goal = remember(entry.subtasksJson) { OkrCodec.decode(entry.subtasksJson) }
                                CardTitle(text, ink)
                                CardLine(listOf("${PersianDate.toPersianDigits(goal.overallProgress.toString())}٪", goal.period, details).filter { it.isNotBlank() }.joinToString(" · "), ink)
                                DueLine(entry, ink)
                            }
                            else -> {
                                CardTitle(text, ink, struck = entry.type == EntryType.ACTION && entry.isDone)
                                CardLine(details, ink)
                                if (entry.type == EntryType.FEEDBACK) Text(
                                    if (entry.isDone) "انجام شد" else "در حال انجام", fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, color = ink.link,
                                    modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggleDone)
                                )
                                DueLine(entry, ink)
                            }
                        }
                    }
                }
                val drawing = remember(entry.richJson) { Ink.firstOf(entry.richJson) }
                if (drawing.isNotEmpty()) InkThumb(drawing, Modifier.padding(top = 8.dp).fillMaxWidth().height(130.dp))
                if (entry.type == EntryType.ACTION) Subtasks(entry, ink, onToggleSubtask)
                if (entry.type == EntryType.OKR) KeyResults(entry, ink)
            }
        }
    }
}

@Composable
private fun CardTitle(text: String, ink: BubbleInk, struck: Boolean = false) {
    if (text.isNotEmpty()) Text(
        remember(text, ink.link) { linked(text, ink.link) }, textAlign = sideOf(text), fontSize = TypeSize.callout, lineHeight = TypeLine.callout, fontWeight = FontWeight.Medium,
        maxLines = 6, overflow = TextOverflow.Ellipsis, textDecoration = if (struck) TextDecoration.LineThrough else null, color = if (struck) ink.soft else ink.text
    )
}

@Composable
private fun CardLine(text: String, ink: BubbleInk) {
    if (text.isNotEmpty()) Text(text, textAlign = sideOf(text), fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, maxLines = 4, overflow = TextOverflow.Ellipsis, color = ink.soft)
}

@Composable
private fun KeyResults(entry: EntryEntity, ink: BubbleInk) {
    val results = remember(entry.subtasksJson) { OkrCodec.decode(entry.subtasksJson).keyResults }
    if (results.isNotEmpty()) Column(Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)) {
        results.forEach { kr ->
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(kr.title, textAlign = sideOf(kr.title), fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, color = ink.soft, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("${PersianDate.toPersianDigits(kr.progress.toString())}٪", fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, fontWeight = FontWeight.Medium, color = ink.text)
            }
        }
    }
}

/** پیامی که همین حالا فرستاده شد و هنوز در راه جای خودش است. */
class SendFlight(val text: String, val sms: Boolean, val from: Rect) { val stamp = Landing.stamp }

/**
 * حرکت فرستادن آی‌مسیج: متن از همان جایی که نوشته شده بلند می‌شود، حباب کمی کش می‌آید، از جایش اندکی رد می‌شود و می‌نشیند.
 */
@Composable
fun FlyingBubble(flight: SendFlight, onLanded: () -> Unit) {
    val rise = remember(flight) { Animatable(0f) }
    val slide = remember(flight) { Animatable(0f) }
    val shape = remember(flight) { BubbleShape(!flight.sms, true) }
    val grey = chatGrey()
    var own by remember(flight) { mutableStateOf(Size.Zero) }
    LaunchedEffect(flight) {
        Landing.ghost = true
        try {
            withTimeoutOrNull(900) { snapshotFlow { Landing.rect.takeIf { Landing.stamp != flight.stamp } }.first { it != null && it.height > 0f } }
                ?.let {
                    launch { slide.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 210f)) }
                    rise.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 230f))
                }
        } finally { Landing.flown = Landing.stamp; Landing.ghost = false; onLanded() }
    }
    val side = LocalConfiguration.current.screenWidthDp.dp
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        Box(
            Modifier.onGloballyPositioned { own = Size(it.size.width.toFloat(), it.size.height.toFloat()) }.graphicsLayer {
                val inset = 14.dp.toPx() + if (flight.sms) TAIL.toPx() else 0f
                val start = Offset(flight.from.left - inset, flight.from.bottom + 8.dp.toPx() - own.height)
                val to = Landing.rect?.takeIf { Landing.stamp != flight.stamp && it.height > 0f }
                val p = rise.value
                translationX = start.x + ((to?.left ?: start.x) - start.x) * slide.value
                translationY = start.y + ((to?.top ?: start.y) - start.y) * p
                // کش آمدن به اندازه‌ی سرعت
                val pull = (kotlin.math.abs(rise.velocity) * 0.022f).coerceAtMost(0.16f)
                transformOrigin = TransformOrigin(if (flight.sms) 0f else 1f, 1f)
                scaleY = 1f + pull
                scaleX = 1f - pull * 0.35f
            }.widthIn(max = bubbleMax(side)).bubbleFill(shape, flight.sms, grey)
                .padding(start = if (flight.sms) TAIL else 0.dp, end = if (flight.sms) 0.dp else TAIL)
        ) { BubbleText(flight.text, inkOf(flight.sms)) }
    }
}

/** پهن‌ترین حباب؛ مثل آی‌مسیج حدود سه‌چهارم صفحه. */
private fun bubbleMax(screen: Dp): Dp = (screen * 0.77f).coerceAtLeast(296.dp)
