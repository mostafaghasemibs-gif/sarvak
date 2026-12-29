package ir.sarvak.app.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.sarvak.app.ui.theme.TypeLine
import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.util.MediaUtils
import ir.sarvak.app.util.PhotoFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** «جابه‌جایی و اندازه»: عکس زیر دایره با یک انگشت جابه‌جا و با دو انگشت بزرگ و کوچک می‌شود. */
@Composable
fun PhotoCropper(uri: Uri, onCancel: () -> Unit, onDone: (path: String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photo by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var frame by remember(uri) { mutableStateOf(PhotoFrame()) }
    var saving by remember(uri) { mutableStateOf(false) }
    suspend fun failed() = withContext(Dispatchers.Main) { Toast.makeText(context, "این عکس باز نشد.", Toast.LENGTH_SHORT).show(); onCancel() }
    LaunchedEffect(uri) {
        val opened = withContext(Dispatchers.IO) { MediaUtils.openPhoto(context, uri) }
        if (opened == null) failed() else photo = opened
    }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val circle = with(LocalDensity.current) { minOf(maxWidth - 32.dp, maxHeight - 260.dp, 420.dp).toPx() }
            val bmp = photo
            if (bmp == null) CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
            else {
                val image = remember(bmp) { bmp.asImageBitmap() }
                Canvas(
                    Modifier.fillMaxSize().semantics { contentDescription = "عکس انتخاب‌شده" }
                        .pointerInput(bmp, circle) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                if (!saving) frame = frame.moved(bmp.width, bmp.height, circle, zoom, pan.x, pan.y, centroid.x - size.width / 2f, centroid.y - size.height / 2f)
                            }
                        }
                        .pointerInput(bmp, circle) {
                            detectTapGestures(onDoubleTap = { at ->
                                if (!saving) frame = if (frame.zoom > 1.05f) PhotoFrame() else frame.moved(bmp.width, bmp.height, circle, 2f, 0f, 0f, at.x - size.width / 2f, at.y - size.height / 2f)
                            })
                        }
                ) {
                    val s = frame.scale(bmp.width, bmp.height, circle)
                    val w = bmp.width * s; val h = bmp.height * s
                    drawImage(
                        image, dstOffset = IntOffset((center.x + frame.x - w / 2).roundToInt(), (center.y + frame.y - h / 2).roundToInt()),
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.Medium
                    )
                    val ring = Rect(center, circle / 2)
                    drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addOval(ring) }, Color.Black.copy(alpha = 0.6f))
                    drawCircle(Color.White.copy(alpha = 0.9f), circle / 2, center, style = Stroke(1.dp.toPx()))
                }
            }
            Text(
                "عکس را جابه‌جا کنید؛ با دو انگشت بزرگ یا کوچک کنید", color = Color.White, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp)
            )
            Row(Modifier.align(Alignment.BottomCenter).systemBarsPadding().fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                CropButton("انصراف", bold = false, enabled = !saving, onClick = onCancel)
                Spacer(Modifier.weight(1f))
                CropButton("انتخاب", bold = true, enabled = bmp != null && !saving) {
                    val chosen = bmp ?: return@CropButton
                    saving = true
                    scope.launch {
                        val path = withContext(Dispatchers.IO) { MediaUtils.saveSquare(context, chosen, frame.square(chosen.width, chosen.height, circle)) }
                        if (path != null) onDone(path) else { saving = false; failed() }
                    }
                }
            }
        }
    }
}

@Composable
private fun CropButton(label: String, bold: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.iosPressScale(enabled = enabled, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Text(label, color = Color.White.copy(alpha = if (enabled) 1f else 0.4f), fontSize = TypeSize.body, lineHeight = TypeLine.body, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
    }
}
