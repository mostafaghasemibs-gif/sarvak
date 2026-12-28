package ir.sarvak.app.ui.components

import androidx.activity.compose.PredictiveBackHandler
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ir.sarvak.app.ui.theme.LocalSarvakColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * منحنی و فنرهای استاندارد iOS Cupertino
 */
object IosMotion {
    val CupertinoEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val PushSpringFloat = spring<Float>(dampingRatio = 0.85f, stiffness = 360f)
    val PushSpringIntOffset = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 360f)
    val PopoverSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 460f)
    val ContextBounceSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 380f)
    val PillSlideSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 420f)
}

/**
 * هایلایت تخت iOS (بدون موج دایره‌ای Material Ripple!)
 * هنگام لمس فوراً پس‌زمینه خاکستری نرم ظاهر و هنگام رهاکردن محو می‌شود.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.iosPressClickable(
    enabled: Boolean = true,
    baseColor: Color = Color.Transparent,
    pressColor: Color = Color.Unspecified,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val extra = LocalSarvakColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (!pressed) baseColor else if (pressColor != Color.Unspecified) pressColor else extra.pressHighlight,
        animationSpec = tween(durationMillis = if (pressed) 55 else 210),
        label = "iosPressBg"
    )
    this
        .background(bg)
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { cb ->
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    cb()
                }
            },
            onClick = onClick
        )
}

/** خاکستری ردیف فهرست هنگام لمس، مثل iOS. */
@Composable
fun rowPressColor(): Color =
    if (LocalSarvakColors.current.groupedBg == Color(0xFF000000)) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)

/**
 * مقیاس فنری ظریف هنگام لمس (scale: 0.94) بدون هیچ موج Material Ripple
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.iosPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) tween(75) else spring(dampingRatio = 0.68f, stiffness = 660f),
        label = "iosPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { cb ->
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    cb()
                }
            },
            onClick = onClick
        )
}

/** سرعتی که از آن به بالا، کشیدن کوتاه هم برگشت حساب می‌شود. */
private val FLING_BACK = 500.dp
/** در ژست برگشت گوشی، صفحه پیش از رها کردن تا این اندازه کنار می‌رود. */
private const val BACK_PEEK = 0.5f

/** صبر تا کشیدنِ افقیِ رو به برگشت؛ اگر لمس یا ورق زدن بود null. */
private suspend fun AwaitPointerEventScope.awaitEdgeDrag(down: PointerInputChange, direction: Float): Float? {
    val slop = viewConfiguration.touchSlop
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return null
        if (!change.pressed) return null
        val dx = (change.position.x - down.position.x) * direction
        val dy = abs(change.position.y - down.position.y)
        if (dx < -slop || (dy > slop && dy > abs(dx))) return null
        if (dx > slop && dx > dy) {
            change.consume()
            return dx - slop
        }
    }
}

/**
 * پوسته ناوبری iOS Cupertino با Parallax Push/Pop + ژست Swipe-Back تعاملی 1:1 از لبه صفحه
 */
@Composable
fun CupertinoParallaxOverlay(
    visible: Boolean,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    edgeSwipeWidthDp: Float = 28f,
    // لبه مال برگشت است (حتی روی ردیف‌های کشیدنی) و ضربه‌ی سریعِ کوتاه هم برمی‌گرداند
    edgeOwnsSwipe: Boolean = false,
    // ژست برگشت خود گوشی را می‌گیرد و صفحه همراه آن حرکت می‌کند
    followsSystemBack: Boolean = false,
    onProgressChange: (Float) -> Unit = {},
    content: @Composable BoxScope.(requestClose: () -> Unit) -> Unit
) {
    val density = LocalDensity.current
    val edgeWidthPx = with(density) { edgeSwipeWidthDp.dp.toPx() }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val direction = if (rtl) -1f else 1f
    val dismiss by androidx.compose.runtime.rememberUpdatedState(onDismissed)
    val scope = rememberCoroutineScope()
    var widthPx by remember { mutableFloatStateOf(1f) }
    var keepMounted by remember { mutableStateOf(visible) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val slideProgress = remember { Animatable(if (visible) 0f else 1f) }
    // سرعت انگشت هنگام رها کردن، به فنر داده می‌شود
    val releaseVelocity = remember { floatArrayOf(0f) }
    // فنر بدون پرش مثل ناوبری iOS: شروع سریع و توقف نرم
    val travel = spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = 0.001f)

    LaunchedEffect(visible) {
        if (visible) {
            keepMounted = true
            dragFraction = null
            // صبر تا صفحه‌ی تازه ساخته شود؛ وگرنه فریم سنگین اول، ابتدای حرکت را می‌خورد
            withFrameNanos { }
            withFrameNanos { }
            slideProgress.animateTo(0f, travel)
        } else if (keepMounted) {
            dragFraction?.let { slideProgress.snapTo(it) }
            dragFraction = null
            slideProgress.animateTo(1f, travel, releaseVelocity[0])
            releaseVelocity[0] = 0f
            keepMounted = false
        }
    }

    // مقدار حرکت در composition خوانده نمی‌شود تا هر فریم کل صفحه دوباره ساخته نشود
    val progressChanged by androidx.compose.runtime.rememberUpdatedState(onProgressChange)
    LaunchedEffect(Unit) {
        snapshotFlow { (dragFraction ?: slideProgress.value).coerceIn(0f, 1f) }
            .collect { progressChanged(1f - it) }
    }

    if (!keepMounted && !visible) return

    PredictiveBackHandler(enabled = followsSystemBack && visible) { gesture ->
        try {
            gesture.collect { dragFraction = it.progress * BACK_PEEK }
            dismiss()
        } catch (cancelled: CancellationException) {
            val from = dragFraction ?: 0f
            scope.launch { slideProgress.snapTo(from); dragFraction = null; slideProgress.animateTo(0f, travel) }
            throw cancelled
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
            .pointerInput(visible, rtl, edgeWidthPx, edgeOwnsSwipe) {
                if (!visible) return@pointerInput
                // در گذر Initial والد زودتر از ردیف‌ها لمس را می‌بیند
                val pass = if (edgeOwnsSwipe) PointerEventPass.Initial else PointerEventPass.Main
                val fling = FLING_BACK.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                    val atEdge = if (rtl) down.position.x >= widthPx - edgeWidthPx
                        else down.position.x <= edgeWidthPx
                    if (!atEdge || slideProgress.value > 0.02f) return@awaitEachGesture
                    val tracker = VelocityTracker()
                    tracker.addPointerInputChange(down)
                    var distance = 0f
                    var id = down.id
                    if (edgeOwnsSwipe) {
                        distance = awaitEdgeDrag(down, direction) ?: return@awaitEachGesture
                    } else {
                        id = (awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                            if (over * direction > 0f) {
                                change.consume()
                                distance = over * direction
                            }
                        } ?: return@awaitEachGesture).id
                    }
                    dragFraction = (distance / widthPx).coerceIn(0f, 1f)
                    var ended = false
                    while (true) {
                        val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == id } ?: break
                        if (change.isConsumed) break
                        tracker.addPointerInputChange(change)
                        if (!change.pressed) { ended = true; break }
                        distance = (distance + change.positionChange().x * direction).coerceIn(0f, widthPx)
                        dragFraction = distance / widthPx
                        change.consume()
                    }
                    val fraction = dragFraction ?: 0f
                    val speed = if (edgeOwnsSwipe) tracker.calculateVelocity().x * direction else 0f
                    val back = ended && when {
                        speed > fling -> true
                        speed < -fling -> false
                        else -> fraction > 0.30f
                    }
                    if (back) {
                        releaseVelocity[0] = (speed / widthPx).coerceAtLeast(0f)
                        dismiss()
                    } else {
                        scope.launch {
                            slideProgress.snapTo(fraction)
                            dragFraction = null
                            slideProgress.animateTo(0f, travel, speed / widthPx)
                        }
                    }
                }
            }
            .graphicsLayer {
                translationX = (dragFraction ?: slideProgress.value).coerceIn(0f, 1f) * widthPx * direction
            }
    ) {
        content { if (visible) dismiss() }
    }
}

/**
 * منوی Popover شیشه‌ای شناور که دقیقاً از گوشه دکمه ... باز و جمع می‌شود (scale 0.25 -> 1)
 */
@Composable
fun IosGlassPopoverMenu(
    expanded: Boolean,
    transformOrigin: TransformOrigin = TransformOrigin(0.05f, 0f),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (expanded) 1f else 0.85f,
        animationSpec = if (expanded) IosMotion.PopoverSpring else tween(140, easing = IosMotion.CupertinoEasing),
        label = "popoverScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(durationMillis = if (expanded) 180 else 120),
        label = "popoverAlpha"
    )
    if (!expanded && alpha <= 0.01f) return

    Box(modifier = Modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, _ -> }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }
        SarvakMenuSurface(
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                this.transformOrigin = transformOrigin
            }
        ) {
            content()
        }
    }
}

/** Follow the scroll position directly, including when a fling reverses. */
fun Modifier.collapseTitle(state: androidx.compose.foundation.lazy.LazyListState, index: Int = 0): Modifier = composed {
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    this.graphicsLayer {
        val item = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        val fraction = if (item == null) 0f else
            (-item.offset.toFloat() / item.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        transformOrigin = TransformOrigin(
            if (direction == androidx.compose.ui.unit.LayoutDirection.Rtl) 1f else 0f, 1f
        )
        scaleX = 1f - 0.22f * fraction
        scaleY = scaleX
        alpha = 1f - fraction * fraction
    }
}
