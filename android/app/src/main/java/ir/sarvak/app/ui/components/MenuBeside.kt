package ir.sarvak.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * منوی نگه‌داشتن: نرم از کنار همان پیامی باز می‌شود که [from] جای آن است؛
 * زیرش، و اگر جا نبود بالایش. [right] یعنی پیام سمت راست است.
 */
@Composable
fun MenuBeside(key: Any, from: Rect?, right: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val open = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { open.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 700f)) }
    // جای پیام نسبت به منو، برای اینکه منو از همان طرف بزرگ شود
    val originY = remember { floatArrayOf(0.5f) }
    val insets = WindowInsets.safeDrawing
    Layout(
        content = {
            Box(Modifier.graphicsLayer {
                val p = open.value
                alpha = p.coerceIn(0f, 1f)
                scaleX = 0.9f + 0.1f * p
                scaleY = scaleX
                transformOrigin = TransformOrigin(if (right) 1f else 0f, originY[0])
            }) { content() }
        },
        modifier = Modifier.fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.20f * open.value.coerceIn(0f, 1f))) }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
    ) { measurables, constraints ->
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val top = insets.getTop(this)
        val bottom = screenH - insets.getBottom(this)
        val width = (screenW * 0.78f).roundToInt()
        val menu = measurables.single().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = (bottom - top).coerceAtLeast(0)))
        val gap = 6.dp.roundToPx()
        val side = 12.dp.roundToPx()
        val y = when {
            from == null -> (screenH - menu.height) / 2
            from.bottom.roundToInt() + gap + menu.height <= bottom -> from.bottom.roundToInt() + gap
            from.top.roundToInt() - gap - menu.height >= top -> from.top.roundToInt() - gap - menu.height
            else -> (bottom - menu.height).coerceAtLeast(top)
        }
        originY[0] = if (from == null || menu.height == 0) 0.5f else ((from.center.y - y) / menu.height).coerceIn(0f, 1f)
        layout(screenW, screenH) { menu.place(if (right) screenW - menu.width - side else side, y) }
    }
}
