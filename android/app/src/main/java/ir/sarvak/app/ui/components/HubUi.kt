package ir.sarvak.app.ui.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.CloudOff
import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.ui.theme.TypeLine
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.util.PersianDate

/*
 * قطعه‌های مشترک صفحه‌های پوشه‌ای: مخاطبان، یادداشت‌ها و پیگیری‌ها.
 * اندازه، وزن و رنگ فقط همین‌جا تعیین می‌شود تا سه صفحه همیشه یکسان بمانند.
 */

/** وقتی همگام‌سازی نشده پر است: نشان کوچک ابر خط‌خورده کنار عنوان می‌آید و با زدنش دوباره امتحان می‌شود. */
object CloudLink { var retry by mutableStateOf<(() -> Unit)?>(null) }

/** عنوان صفحه و زیرنویس خاکستری. */
@Composable
fun HubTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            CloudLink.retry?.let { retry ->
                Icon(
                    Icons.Rounded.CloudOff, contentDescription = "به فضای ابری وصل نیست", tint = LocalSarvakColors.current.mutedText,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = retry).padding(8.dp).size(20.dp)
                )
            }
        }
        if (subtitle != null) {
            Text(subtitle, fontSize = TypeSize.callout, lineHeight = TypeLine.callout, color = LocalSarvakColors.current.mutedText, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** تیتر بخش؛ با [onToggle] باز و بسته می‌شود. */
@Composable
fun HubSectionHeader(title: String, collapsed: Boolean = false, showChevron: Boolean = true, onToggle: (() -> Unit)? = null) {
    val rotation by animateFloatAsState(if (collapsed) 180f else 0f, spring(dampingRatio = 0.9f, stiffness = 400f), label = "sectionChevron")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(start = 4.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = TypeSize.subheading, lineHeight = TypeLine.subheading, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
        if (onToggle != null && (showChevron || collapsed)) {
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = LocalSarvakColors.current.mutedText, modifier = Modifier.size(21.dp).rotate(rotation))
        }
    }
}

@Composable
fun HubCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = LocalSarvakColors.current.cardBg, shape = RoundedCornerShape(26.dp), modifier = modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

/** ردیف پوشه. [actions] در حالت ویرایش جای عدد و فلش می‌نشیند. */
@Composable
fun HubRow(
    icon: ImageVector,
    label: String,
    count: Int?,
    onLongClick: ((Rect?) -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    onClick: () -> Unit
) {
    val extra = LocalSarvakColors.current
    val bounds = remember { arrayOfNulls<Rect>(1) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .onGloballyPositioned { bounds[0] = it.boundsInRoot() }
            .iosPressClickable(pressColor = rowPressColor(), onLongClick = onLongClick?.let { action -> { action(bounds[0]) } }, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = extra.note, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            label, fontSize = TypeSize.body, lineHeight = TypeLine.body, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        if (actions != null) actions() else {
            if (count != null) {
                Text(PersianDate.toPersianDigits(count.toString()), fontSize = TypeSize.callout, lineHeight = TypeLine.callout, color = extra.mutedText)
                Spacer(Modifier.width(8.dp))
            }
            RowChevron(modifier = Modifier, tint = Color(0xFFC7C7CC), size = 13.dp)
        }
    }
}

/** ردیف شروع: چه کار و برای چه. فقط جایی که کاربر باید قدم بعدی را انتخاب کند. */
@Composable
fun HubActionRow(icon: ImageVector, label: String, hint: String, onClick: () -> Unit) {
    val extra = LocalSarvakColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).iosPressClickable(pressColor = rowPressColor(), onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = extra.note, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = TypeSize.body, lineHeight = TypeLine.body, color = MaterialTheme.colorScheme.onSurface)
            Text(hint, fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, color = extra.mutedText)
        }
    }
}

@Composable
fun HubDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = LocalSarvakColors.current.hairline, modifier = Modifier.padding(start = 52.dp))
}
