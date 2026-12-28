package ir.sarvak.app.ui.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sarvak.app.util.RichBlockType

/** تنها اندازه‌های متن برنامه. اندازه‌ی تازه فقط اینجا اضافه می‌شود. */
object TypeSize {
    val largeTitle = 34.sp
    val noteTitle = 28.sp
    val heading1 = 22.sp
    val heading2 = 20.sp
    val subheading = 18.sp
    val body = 17.sp
    val callout = 16.sp
    val secondary = 15.sp
    val listDate = 14.sp
    val footnote = 13.sp
    val caption1 = 12.sp
    val caption2 = 11.sp
}

/** ارتفاع خط هر اندازه، سنجیده برای نقطه‌ها و اعراب فارسی. */
object TypeLine {
    val largeTitle = 46.sp
    val noteTitle = 38.sp
    val heading1 = 32.sp
    val heading2 = 30.sp
    val subheading = 28.sp
    val body = 27.sp
    val quote = 28.sp
    val navTitle = 26.sp
    val callout = 25.sp
    val secondary = 24.sp
    val toolbar = 23.sp
    val listPreview = 23.sp
    val listDate = 22.sp
    val footnote = 21.sp
    val caption1 = 19.sp
    val caption2 = 18.sp
}

private val NoPadding = PlatformTextStyle(includeFontPadding = false)
private val Centered = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)

private fun style(size: TextUnit, line: TextUnit, weight: FontWeight) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size, lineHeight = line,
    letterSpacing = 0.sp, platformStyle = NoPadding, lineHeightStyle = Centered,
    // مثل بقیه‌ی برنامه: چینش از چپ، جهت خواندن از خود متن
    textAlign = TextAlign.Left, textDirection = TextDirection.ContentOrRtl
)

/** سبک‌های معنادار متن؛ ویرایشگر و فهرست از همین‌ها می‌خوانند. */
object AppTypography {
    val noteTitle = style(TypeSize.noteTitle, TypeLine.noteTitle, FontWeight.Bold)
    val heading1 = style(TypeSize.heading1, TypeLine.heading1, FontWeight.SemiBold)
    val subheading = style(TypeSize.subheading, TypeLine.subheading, FontWeight.SemiBold)
    val body = style(TypeSize.body, TypeLine.body, FontWeight.Normal)
    val quote = style(TypeSize.body, TypeLine.quote, FontWeight.Normal)
    val metadata = style(TypeSize.footnote, TypeLine.footnote, FontWeight.Normal)
    val noteListTitle = style(TypeSize.body, TypeLine.navTitle, FontWeight.SemiBold)
    val noteListPreview = style(TypeSize.secondary, TypeLine.listPreview, FontWeight.Normal)

    /** سبک متن هر نوع پاراگراف؛ [scale] همان اندازه‌ی قلمی است که کاربر انتخاب کرده. */
    fun block(type: RichBlockType, scale: Float): TextStyle {
        val base = when (type) {
            RichBlockType.TITLE -> noteTitle
            RichBlockType.HEADING -> heading1
            RichBlockType.SUBHEADING -> subheading
            RichBlockType.QUOTE -> quote
            else -> body
        }
        return base.copy(fontSize = base.fontSize * scale, lineHeight = base.lineHeight * scale)
    }
}

/** فاصله‌ها و حاشیه‌های نوشتن. */
object AppSpacing {
    val editorHorizontal = 20.dp
    val readingWidth = 680.dp
    val paragraph = 8.dp
    val listItem = 4.dp
    val titleToBody = 12.dp
    val titleToHeading = 16.dp
    val quote = 12.dp
    val headingBefore = 20.dp
    val headingAfter = 6.dp
    val subheadingBefore = 14.dp
    val subheadingAfter = 4.dp
    val indent = 20.dp
    val markerGap = 8.dp
    val checkGap = 10.dp
    val quoteGap = 12.dp
    val metadataBottom = 16.dp
    val listRowHorizontal = 16.dp
    val listRowVertical = 12.dp
    val listRowMin = 64.dp

    private val lists = setOf(RichBlockType.BULLET, RichBlockType.NUMBERED, RichBlockType.CHECKLIST)

    /**
     * فاصله‌ی بالای یک پاراگراف نسبت به پاراگراف قبلی.
     * فاصله‌ها جمع نمی‌شوند؛ فقط یکی از آن‌ها اعمال می‌شود.
     */
    fun between(previous: RichBlockType?, current: RichBlockType) = when {
        previous == null -> 0.dp
        current == RichBlockType.HEADING -> if (previous == RichBlockType.TITLE) titleToHeading else headingBefore
        current == RichBlockType.SUBHEADING -> if (previous == RichBlockType.TITLE) titleToHeading else subheadingBefore
        previous == RichBlockType.TITLE -> titleToBody
        previous == RichBlockType.HEADING -> headingAfter
        previous == RichBlockType.SUBHEADING -> subheadingAfter
        current == RichBlockType.QUOTE || previous == RichBlockType.QUOTE -> quote
        current in lists && previous in lists -> listItem
        else -> paragraph
    }
}
