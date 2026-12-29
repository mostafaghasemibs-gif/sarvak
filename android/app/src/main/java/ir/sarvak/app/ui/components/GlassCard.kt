package ir.sarvak.app.ui.components

import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.ui.theme.TypeLine
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.gestures.detectTapGestures
import java.util.Calendar
import ir.sarvak.app.util.PersianDate
import ir.sarvak.app.util.FollowUps
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sarvak.app.ui.theme.LocalSarvakColors

private class GlassEntry(leave: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var leave by mutableStateOf(leave)
    var content by mutableStateOf(content)
    /** با تیک ثبت بسته شده، پس باید تا جای خودش پرواز کند. */
    var sent = false
    /** آخرین نشستنِ پیش از این کارت؛ تا به جای کارت قبلی پرواز نکند. */
    var stampBefore = 0L
    var leaving by mutableStateOf(false)
    /** نوشتن با صدا در همین کارت؛ [GlassFrame] آن را می‌سازد. */
    var voice by mutableStateOf<VoiceTyping?>(null)
}

private val LocalGlassCard = compositionLocalOf<GlassEntry?> { null }

/** برای گزینه‌هایی که خودشان کارت را ثبت می‌کنند. */
@Composable
fun rememberCardSend(): () -> Unit {
    val card = LocalGlassCard.current
    val scope = rememberCoroutineScope()
    return {
        card?.let {
            it.stampBefore = Landing.stamp; it.sent = true
            // تیکی که فقط یک گام داخل کارت را تمام کرده، بستن و پرواز نیست
            scope.launch { delay(300); if (!it.leaving) it.sent = false }
        }
    }
}

private val openCards = mutableStateListOf<GlassEntry>()

/**
 * فاصله‌ی کیبورد فقط برای نوشتنِ خودِ صفحه. کیبوردی که برای کارتِ روی صفحه باز شده، چیزی را زیرش
 * بالا نمی‌برد تا بعد از ثبت هم چیزی یک‌باره پایین نیفتد.
 */
fun Modifier.imePaddingUnderCards(): Modifier = composed {
    val up = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val held = remember { booleanArrayOf(false) }
    if (openCards.any { !it.leaving }) held[0] = true else if (!up) held[0] = false
    if (held[0]) Modifier else Modifier.imePadding()
}

object GlassCards {
    /** همین حالا کارتی با تیک ثبت بسته شده و در راه جای خودش است. */
    fun leftWithSend(): Boolean = openCards.any { it.sent }
}

/**
 * کارت شیشه‌ای کوچک وسط صفحه؛ جای همه‌ی فرم‌های تمام‌صفحه.
 * از هر جای برنامه که خوانده شود، [GlassHost] آن را روی همه‌چیز نشان می‌دهد.
 * لمس بیرون کارت و دکمه‌ی بازگشت هر دو [onLeave] هستند.
 */
@Composable
fun GlassCard(onLeave: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val card = remember { GlassEntry(onLeave, content) }
    SideEffect { card.leave = onLeave; card.content = content }
    DisposableEffect(card) { openCards.add(card); onDispose { card.leaving = true } }
}

@Composable
fun GlassHost() {
    remember { openCards.removeAll { it.leaving } }
    openCards.forEach { card -> key(card) { GlassFrame(card) } }
}

@Composable
private fun GlassFrame(card: GlassEntry) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 420f)) }
    val focus = LocalFocusManager.current
    val gone = remember { Animatable(0f) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(card.leaving) {
        if (!card.leaving) return@LaunchedEffect
        focus.clearFocus()
        if (card.sent) {
            // تا جای تازه‌اش در فهرست پیدا شود، کارت کمی جمع می‌شود
            Landing.flight = 0f
            withTimeoutOrNull(300) { snapshotFlow { Landing.rect.takeIf { Landing.stamp != card.stampBefore } }.first { it != null && it.height > 0f } }
            gone.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 120f)) { Landing.flight = value }
            Landing.flight = -1f
        } else gone.animateTo(1f, tween(150))
        openCards.remove(card)
    }
    val voice = rememberVoiceTyping()
    SideEffect { card.voice = voice }
    LaunchedEffect(card.leaving) { if (card.leaving) voice.cancel() }
    // وسط حرف زدن، بازگشت و لمس بیرون فقط حرف را تمام می‌کنند تا چیزی از گفته‌ها گم نشود
    fun step() { if (voice.active) voice.finish() else card.leave() }
    BackHandler(enabled = !card.leaving) { step() }
    // کارتی که راه افتاده، با بسته شدن کیبورد جابه‌جا نمی‌شود
    val keyboardNow = WindowInsets.ime
    val steady = remember(keyboardNow) {
        object : WindowInsets {
            private var last = 0
            override fun getBottom(density: Density) = if (card.leaving) last else keyboardNow.getBottom(density).also { last = it }
            override fun getTop(density: Density) = 0
            override fun getLeft(density: Density, layoutDirection: LayoutDirection) = 0
            override fun getRight(density: Density, layoutDirection: LayoutDirection) = 0
        }
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value.coerceIn(0f, 1f) * if (card.sent && card.leaving) 1f else 1f - gone.value }.then(if (card.leaving) Modifier.clearAndSetSemantics { } else Modifier)) {
        // پرده کنار کارت است نه دور آن، تا صفحه‌خوان کارت را یک دکمه‌ی بزرگ نبیند
        if (card.leaving) { if (card.sent) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - (gone.value * 1.6f).coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.28f))) }
        else Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)).clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "بستن") { step() })
        Box(Modifier.fillMaxSize().systemBarsPadding().windowInsetsPadding(steady).padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(30.dp), elevation = 18.dp, alphaLight = 1f, alphaDark = 1f,
                modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth().onGloballyPositioned { bounds = it.boundsInRoot() }.graphicsLayer {
                    val s = 0.9f + 0.1f * enter.value
                    scaleX = s; scaleY = s
                    if (card.leaving && card.sent) {
                        val p = gone.value
                        val to = Landing.rect?.takeIf { it.height > 0f && Landing.stamp != card.stampBefore }
                        if (to != null && bounds.width > 0f) {
                            translationX = (to.center.x - bounds.center.x) * p
                            translationY = (to.center.y - bounds.center.y) * p
                            scaleX = 1f + (to.width / bounds.width - 1f) * p
                            scaleY = 1f + (to.height / bounds.height - 1f) * p
                            alpha = ((1f - p) / 0.28f).coerceIn(0f, 1f)
                        } else { scaleX = 1f - 0.3f * p; scaleY = scaleX; alpha = 1f - p }
                    }
                }
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { if (card.leaving && card.sent) alpha = (1f - gone.value * 2.4f).coerceIn(0f, 1f) }.animateContentSize(tween(180)).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val speaking = voice.active
                    Column(
                        Modifier.fillMaxWidth().then(if (speaking) Modifier.graphicsLayer { alpha = 0.45f }.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } } else Modifier),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, LocalGlassCard provides card) { card.content(this) } }
                    if (speaking) DictationBar(voice.dictation, onCancel = { voice.cancel() }, onDone = { voice.finish() })
                }
                // کارتِ در راه دیگر لمس نمی‌شود تا چیزی دو بار ثبت نشود
                if (card.leaving) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } })
            }
        }
    }
}

/** نام کوچک بالای کارت؛ اگر [onClick] داشته باشد با لمس عوض می‌شود. */
@Composable
fun CardHeader(icon: ImageVector, label: String, desc: String = label, onClick: (() -> Unit)? = null) {
    val extra = LocalSarvakColors.current
    Row(
        Modifier.clip(RoundedCornerShape(999.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick).semantics { contentDescription = desc } else Modifier).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = extra.note, modifier = Modifier.size(19.dp))
        Text(label, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, color = extra.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** نوشتن بی‌قاب روی خود کارت. [big] برای جمله‌ی اصلی است. */
@Composable
fun CardField(
    value: String, hint: String, desc: String, modifier: Modifier = Modifier, big: Boolean = false, maxLines: Int = 1, autofocus: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text, onDone: (() -> Unit)? = null, onChange: (String) -> Unit
) {
    // هر جا که متن بلند نوشته می‌شود، می‌توان به‌جای نوشتن حرف زد
    val voice = LocalGlassCard.current?.voice?.takeIf { maxLines > 1 }
    val written by rememberUpdatedState(value)
    val write by rememberUpdatedState(onChange)
    val extra = LocalSarvakColors.current
    val controller = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autofocus) { withFrameNanos { }; runCatching { focus.requestFocus() }; controller?.show() } }
    val size = if (big) TypeSize.heading2 else TypeSize.body
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = if (voice == null) 4.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, fontSize = size, lineHeight = size * 1.5f, maxLines = 1, overflow = TextOverflow.Ellipsis, color = extra.mutedText)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = maxLines == 1, maxLines = maxLines,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = size, lineHeight = size * 1.5f, color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
                keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
                cursorBrush = SolidColor(extra.cursor), modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = desc }
            )
        }
        if (voice != null) VoiceButton {
            focusManager.clearFocus()
            controller?.hide()
            voice.start { write(withSpoken(written, it)) }
        }
    }
}

/** میکروفون کنار جای نوشتن: حرف بزنید، نوشته می‌شود. */
@Composable
private fun VoiceButton(onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(Modifier.size(44.dp).iosPressScale(pressedScale = 1.1f) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }, contentAlignment = Alignment.Center) {
        Icon(NotesGlyphs.Mic, contentDescription = "نوشتن با صدا", tint = LocalSarvakColors.current.mutedText, modifier = Modifier.size(23.dp))
    }
}

@Composable
fun CardSegments(labels: List<String>, chosen: Int, onPick: (Int) -> Unit) {
    val extra = LocalSarvakColors.current
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(extra.mutedText.copy(alpha = 0.10f)).padding(3.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == chosen
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(999.dp)).background(if (on) extra.noteSoft else Color.Transparent).semantics { selected = on }.clickable { if (!on) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPick(i) } },
                contentAlignment = Alignment.Center
            ) { Text(label, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, maxLines = 1, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) extra.noteText else MaterialTheme.colorScheme.onSurface) }
        }
    }
}

/** ردیفی که قدم بعدی را باز می‌کند یا کاری انجام می‌دهد. */
@Composable
fun CardLink(label: String, value: String? = null, color: Color = MaterialTheme.colorScheme.onSurface, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, contentDescription = null, tint = LocalSarvakColors.current.note, modifier = Modifier.padding(end = 14.dp).size(22.dp))
        Text(label, fontSize = TypeSize.body, lineHeight = TypeLine.body, maxLines = 1, overflow = TextOverflow.Ellipsis, color = color, modifier = Modifier.weight(1f))
        if (value != null) Text(value, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, maxLines = 1, color = LocalSarvakColors.current.mutedText)
    }
}

private const val HOUR = 3_600_000L

fun shortDay(at: Long, now: Long): String =
    if (at >= FollowUps.startOfDay(now, 1) && at < FollowUps.startOfDay(now, 2)) "فردا" else PersianDate.formatShortDate(at)

/** انتخاب موعد: با یک لمس تمام است؛ روز و ساعت دلخواه فقط اگر لازم شد. */
@Composable
fun ColumnScope.DueStep(due: Long?, question: String, onPick: (at: Long?) -> Unit) {
    val now = remember { System.currentTimeMillis() }
    var mode by remember { mutableStateOf(0) }
    var at by remember { mutableStateOf(due ?: now) }
    val evening = maxOf(FollowUps.startOfDay(now, 0) + 18 * HOUR, now + HOUR).coerceAtMost(FollowUps.startOfDay(now, 1) - 60_000L)
    val options = listOf("امروز" to evening, "فردا" to FollowUps.startOfDay(now, 1) + 9 * HOUR, "هفته‌ی بعد" to FollowUps.startOfDay(now, 7) + 9 * HOUR)
    when (mode) {
        1 -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            JalaliMonth(selected = maxOf(at, now), today = now) { day -> onPick(maxOf(FollowUps.startOfDay(day, 0) + 9 * HOUR, now + HOUR)) }
        }
        2 -> { TimeStep(at) { at = it }; CardTools(enabled = at > now, onDone = { onPick(at) }) { } }
        else -> {
            CardQuestion(question)
            val labels = options.map { it.first } + "روز دیگر" + if (due == null) emptyList<String>() else listOf("ساعت ${PersianDate.formatTime(due)}", "بدون موعد")
            CardPills(labels, options.indexOfFirst { it.second == due }) { i ->
                when (i) { in options.indices -> onPick(options[i].second); 3 -> mode = 1; 4 -> mode = 2; else -> onPick(null) }
            }
        }
    }
}

/** ساعت با دو چرخ. */
@Composable
fun TimeStep(at: Long, onChange: (Long) -> Unit) {
    val time = Calendar.getInstance().apply { timeInMillis = at }
    val current by rememberUpdatedState(at)
    fun turn(field: Int, value: Int) = onChange(Calendar.getInstance().apply { timeInMillis = current; set(field, value); set(Calendar.SECOND, 0) }.timeInMillis)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        TimeWheel("ساعت", 24, 1, time.get(Calendar.HOUR_OF_DAY)) { turn(Calendar.HOUR_OF_DAY, it) }
        Text(":", fontSize = TypeSize.heading1, lineHeight = TypeLine.heading1, fontWeight = FontWeight.SemiBold)
        TimeWheel("دقیقه", 12, 5, time.get(Calendar.MINUTE)) { turn(Calendar.MINUTE, it) }
    }
}

/** ردیف نمادهای پایین کارت، با تیک طلایی ثبت در انتها. */
@Composable
fun CardTools(enabled: Boolean, onDone: () -> Unit, label: String? = null, tools: @Composable RowScope.() -> Unit) {
    val extra = LocalSarvakColors.current
    // هنگام حرف زدن، نوار صدا جای این ردیف را می‌گیرد
    if (LocalGlassCard.current?.voice?.active == true) return
    val haptics = LocalHapticFeedback.current
    val send = rememberCardSend()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).padding(end = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = tools)
        Box(
            (if (label == null) Modifier.size(46.dp) else Modifier.height(46.dp)).clip(RoundedCornerShape(999.dp)).background(if (enabled) extra.note else extra.mutedText.copy(alpha = 0.18f))
                .clickable(enabled = enabled) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); send(); onDone() }.then(if (label == null) Modifier.semantics { contentDescription = "ثبت" } else Modifier.padding(horizontal = 20.dp)),
            contentAlignment = Alignment.Center
        ) { if (label != null) Text(label, fontSize = TypeSize.body, lineHeight = TypeLine.body, fontWeight = FontWeight.SemiBold, maxLines = 1, color = onAccent()) else Icon(Icons.Rounded.Check, contentDescription = null, tint = if (enabled) onAccent() else extra.mutedText, modifier = Modifier.size(25.dp)) }
    }
}

/** تا چیزی انتخاب نشده فقط یک نماد است؛ بعد از انتخاب، [value] کنارش نوشته می‌شود. */
@Composable
fun RowScope.CardTool(icon: ImageVector, label: String, value: String? = null, on: Boolean = value != null, onClick: () -> Unit) {
    val extra = LocalSarvakColors.current
    Row(
        (if (value == null) Modifier.size(44.dp) else Modifier.weight(1f, fill = false).height(44.dp)).clip(RoundedCornerShape(999.dp))
            .background(if (!on) extra.mutedText.copy(alpha = 0.10f) else extra.noteSoft)
            .clickable(onClick = onClick).semantics { contentDescription = label; selected = on }.padding(horizontal = if (value == null) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(icon, contentDescription = null, tint = if (!on) extra.mutedText else extra.noteText, modifier = Modifier.size(21.dp))
        if (value != null) Text(value, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = extra.noteText)
    }
}

/** قدم دوم کارت: چند گزینه؛ انتخاب یکی کافی است و کارت برمی‌گردد. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardPills(labels: List<String>, chosen: Int, onPick: (Int) -> Unit) {
    val extra = LocalSarvakColors.current
    val haptics = LocalHapticFeedback.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == chosen
            Box(
                Modifier.height(44.dp).clip(RoundedCornerShape(999.dp)).background(if (on) extra.noteSoft else extra.mutedText.copy(alpha = 0.10f))
                    .semantics { selected = on }.clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPick(i) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, maxLines = 1, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) extra.noteText else MaterialTheme.colorScheme.onSurface) }
        }
    }
}

@Composable
fun CardQuestion(text: String) {
    Text(text, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, fontWeight = FontWeight.Medium, color = LocalSarvakColors.current.mutedText, modifier = Modifier.padding(horizontal = 4.dp))
}
