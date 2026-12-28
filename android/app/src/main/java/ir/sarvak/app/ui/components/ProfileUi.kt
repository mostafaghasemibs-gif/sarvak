package ir.sarvak.app.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.sarvak.app.data.local.Preferences
import ir.sarvak.app.data.model.UserProfile
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.ui.theme.TypeLine
import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.util.MediaUtils
import ir.sarvak.app.util.PersianDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** ردیف حساب در تنظیمات: تصویر، اسم و زیر آن موبایل. لمسش کارت کوچک ویرایش را باز می‌کند. */
@Composable
fun ProfileRow(user: UserProfile, isLoggedIn: Boolean, onSignIn: () -> Unit) {
    val extra = LocalSarvakColors.current
    val context = LocalContext.current
    val prefs = remember { Preferences(context) }
    val account = user.email
    // سرور هنگام ورود با پیامک، شماره را جای اسم می‌گذارد؛ شماره اسم نیست
    val given = user.name.takeIf { it != account && it.any(Char::isLetter) }.orEmpty()
    var name by remember(account) { mutableStateOf(prefs.myName(account).ifBlank { given }) }
    var photo by remember(account) { mutableStateOf(prefs.myPhoto(account)) }
    var editing by remember { mutableStateOf(false) }

    Surface(color = extra.cardBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().iosPressClickable { if (isLoggedIn) editing = true else onSignIn() }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MyPhoto(if (isLoggedIn) photo else "", 56.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    if (!isLoggedIn) "حساب ابری Kin" else name.ifBlank { "اسم خود را بنویسید" }, fontSize = TypeSize.body, lineHeight = TypeLine.body, fontWeight = FontWeight.Medium,
                    color = if (isLoggedIn && name.isBlank()) extra.mutedText else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (!isLoggedIn) "آفلاین روی گوشی · اتصال به کلود" else phoneLabel(account).ifBlank { "متصل به فضای ابری" },
                    style = if (isLoggedIn && account.isNotBlank()) LocalTextStyle.current.copy(textDirection = TextDirection.Ltr) else LocalTextStyle.current,
                    fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, color = extra.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            RowChevron(modifier = Modifier, tint = Color(0xFFC7C7CC), size = 13.dp)
        }
    }
    if (editing) ProfileCard(name, photo, onDismiss = { editing = false }) { n, p ->
        editing = false; name = n; photo = p
        prefs.saveMe(account, n, p)
    }
}

/** ۰۹۱۲ ۰۰۰ ۰۰۰۰؛ ایمیل همان‌طور می‌ماند. */
internal fun phoneLabel(account: String): String =
    if (account.length == 11 && account.all { it in '0'..'9' }) PersianDate.toPersianDigits("${account.take(4)} ${account.substring(4, 7)} ${account.drop(7)}") else account

@Composable
private fun MyPhoto(path: String, size: Dp) {
    if (path.isNotBlank()) ContactAvatar("تصویر شما", 0, size, path)
    else Box(Modifier.size(size).clip(CircleShape).background(LocalSarvakColors.current.mutedText.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Person, contentDescription = null, tint = LocalSarvakColors.current.mutedText, modifier = Modifier.size(size * 0.56f))
    }
}

/** لمس بیرون هم، مثل بقیه‌ی کارت‌ها، نوشته را نگه می‌دارد. */
@Composable
private fun ProfileCard(name: String, photo: String, onDismiss: () -> Unit, onSave: (name: String, photo: String) -> Unit) {
    val extra = LocalSarvakColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(name) }
    var picture by remember { mutableStateOf(photo) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val saved = withContext(Dispatchers.IO) { MediaUtils.saveCompressedImage(context, uri) }
            if (saved != null) picture = saved.second.absolutePath else Toast.makeText(context, "این عکس باز نشد.", Toast.LENGTH_SHORT).show()
        }
    }
    fun leave() { if (text.trim() == name && picture == photo) onDismiss() else onSave(text.trim(), picture) }
    GlassCard(onLeave = { leave() }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier.semantics(mergeDescendants = true) { contentDescription = "انتخاب تصویر" }.iosPressScale(pressedScale = 0.95f, onClick = {
                    runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .onFailure { Toast.makeText(context, "گالری در این گوشی باز نشد.", Toast.LENGTH_SHORT).show() }
                })
            ) {
                MyPhoto(picture, 92.dp)
                Box(Modifier.align(Alignment.BottomEnd).size(30.dp).background(extra.note, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color(0xFF1C1C1E), modifier = Modifier.size(17.dp))
                }
            }
            if (picture.isNotBlank()) Text(
                "برداشتن تصویر", fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, color = extra.mutedText,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { picture = "" }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        CardField(text, "اسم شما", "اسم شما", big = true, onDone = { leave() }) { text = it }
        CardTools(enabled = true, onDone = { leave() }) { }
    }
}
