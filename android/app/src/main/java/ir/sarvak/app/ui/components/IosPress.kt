package ir.sarvak.app.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max

/**
 * واکنش لمس همه‌ی برنامه به سبک iOS: به‌جای موج دایره‌ای، خود دکمه زیر انگشت
 * کمی کوچک و کم‌رنگ می‌شود و نرم برمی‌گردد.
 */
object IosIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun hashCode() = -1
    override fun equals(other: Any?) = other === this

    private class PressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private val down = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                var pressing: Job? = null
                source.interactions.collect { touch ->
                    when (touch) {
                        is PressInteraction.Press -> pressing = launch { down.animateTo(1f, tween(70)) }
                        // لمس خیلی کوتاه هم دیده شود: اول فرو می‌رود، بعد برمی‌گردد
                        is PressInteraction.Release, is PressInteraction.Cancel -> {
                            val before = pressing
                            launch { before?.join(); down.animateTo(0f, spring(dampingRatio = 1f, stiffness = 380f)) }
                        }
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            val p = down.value.coerceIn(0f, 1f)
            if (p <= 0f) return drawContent()
            // دکمه‌ی کوچک بیشتر و ردیف پهن کمتر کوچک می‌شود
            val shrink = 1f - p * (6.dp.toPx() / max(size.width, size.height).coerceAtLeast(1f)).coerceAtMost(0.04f)
            drawIntoCanvas { canvas ->
                canvas.saveLayer(size.toRect(), Paint().apply { alpha = 1f - 0.34f * p })
                scale(shrink) { this@draw.drawContent() }
                canvas.restore()
            }
        }
    }
}

/**
 * رفتن و برگشتن میان صفحه‌ها که با ژست برگشت خود گوشی، همراه انگشت حرکت می‌کند.
 * [parent] صفحه‌ای است که برگشت به آن می‌رسد. صفحه‌ی زیرین هنگام کشیدن دیده می‌شود
 * و اگر انگشت برگردد، همان‌جا سر جایش می‌نشیند.
 */
@OptIn(ExperimentalTransitionApi::class)
@Composable
fun <T> PushPages(
    target: T,
    parent: T,
    canGoBack: Boolean,
    onBack: () -> Unit,
    label: String,
    spec: AnimatedContentTransitionScope<T>.(followingFinger: Boolean) -> ContentTransform,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedContentScope.(T) -> Unit
) {
    val seek = remember { SeekableTransitionState(target) }
    var following by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val back by rememberUpdatedState(onBack)
    val under by rememberUpdatedState(parent)
    LaunchedEffect(target) {
        seek.animateTo(target)
        following = false
    }
    PredictiveBackHandler(enabled = canGoBack) { gesture ->
        try {
            gesture.collect {
                following = true
                seek.seekTo((it.progress * PEEK).coerceIn(0f, 1f), under)
            }
            back()
        } catch (cancelled: CancellationException) {
            scope.launch { seek.animateTo(seek.currentState); following = false }
            throw cancelled
        }
    }
    rememberTransition(seek, label).AnimatedContent(modifier = modifier, transitionSpec = { spec(following) }, content = content)
}

/** صفحه پیش از رها کردن انگشت تا این اندازه کنار می‌رود. */
private const val PEEK = 0.5f
