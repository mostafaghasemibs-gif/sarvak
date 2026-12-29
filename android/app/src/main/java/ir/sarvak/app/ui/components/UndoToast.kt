package ir.sarvak.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.ui.theme.TypeLine
import ir.sarvak.app.ui.theme.TypeSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STAY = 3500L

/**
 * خبر کوتاه «حذف شد» با دکمه‌ی واگرد: کپسول شیشه‌ای کوچک که نرم بالا می‌آید، خودش زود می‌رود
 * و با کشیدن به پایین هم کنار می‌رود. هر خبر تازه باید با `key` جدا ساخته شود.
 */
@Composable
fun UndoToast(message: String, onUndo: () -> Unit, onGone: () -> Unit) {
    val extra = LocalSarvakColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val shown = remember { Animatable(0f) }
    var drag by remember { mutableFloatStateOf(0f) }
    var leaving by remember { mutableStateOf(false) }
    // کسی که با صفحه‌خوان کار می‌کند، زمان بیشتری دارد
    val stay = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(STAY, containsText = true, containsControls = true) ?: STAY
    fun leave() { leaving = true }

    LaunchedEffect(Unit) { delay(stay); leave() }
    LaunchedEffect(leaving) {
        if (!leaving) shown.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 360f))
        else { shown.animateTo(0f, tween(220, easing = IosMotion.CupertinoEasing)); onGone() }
    }
    Popup(alignment = Alignment.BottomCenter, offset = IntOffset(0, with(density) { -84.dp.roundToPx() })) {
        // جای خالی دور کپسول برای سایه و حرکت است
        Box(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(999.dp), elevation = 10.dp, alphaLight = 1f, alphaDark = 1f,
                modifier = Modifier
                    .graphicsLayer {
                        val p = shown.value
                        alpha = p.coerceIn(0f, 1f)
                        scaleX = 0.92f + 0.08f * p; scaleY = scaleX
                        translationY = (1f - p) * 18.dp.toPx() + drag
                    }
                    .draggable(
                        rememberDraggableState { drag = (drag + it).coerceIn(0f, 80f * density.density) }, Orientation.Vertical, enabled = !leaving,
                        onDragStopped = { v ->
                            if (drag > 18f * density.density || v > 600f * density.density) leave()
                            else scope.launch { Animatable(drag).animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 380f)) { drag = value } }
                        }
                    )
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(Modifier.widthIn(max = 340.dp).heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            message, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        Box(Modifier.width(0.75.dp).height(20.dp).background(extra.hairline))
                        Row(
                            Modifier.iosPressScale(enabled = !leaving, pressedScale = 0.95f, onClick = { onUndo(); leave() }).heightIn(min = 46.dp).padding(start = 12.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            @Suppress("DEPRECATION") // مثل دکمه‌ی یادداشت همیشه رو به چپ؛ نسخه‌ی چرخان در راست‌چین شبیه «انجام دوباره» می‌شود
                            Icon(Icons.Rounded.Undo, contentDescription = null, tint = extra.link, modifier = Modifier.size(18.dp))
                            Text("واگرد", fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, fontWeight = FontWeight.SemiBold, color = extra.link, modifier = Modifier.padding(start = 5.dp))
                        }
                    }
                }
            }
        }
    }
}
