package ir.sarvak.app.ui.theme

import ir.sarvak.app.ui.components.IosIndication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import ir.sarvak.app.R
import ir.sarvak.app.data.model.EntryType
import ir.sarvak.app.data.model.ThemeMode

val AppFont = FontFamily(
    Font(R.font.estedad_regular, FontWeight.Normal),
    Font(R.font.estedad_medium, FontWeight.Medium),
    Font(R.font.estedad_semibold, FontWeight.SemiBold),
    Font(R.font.estedad_bold, FontWeight.Bold)
)

// فیزیک فنری دقیق iOS Cupertino (mass: 1, stiffness: 360, damping: 32 ≈ dampingRatio 0.85)
val IosSpringFloat = spring<Float>(dampingRatio = 0.85f, stiffness = 360f)
val IosSpringOffset = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 360f)
val IosPopSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 380f)

data class SarvakExtraColors(
    val note: Color,
    /** زرد مناسب متن؛ در حالت روشن تیره‌تر است تا خوانا باشد. */
    val noteText: Color,
    val noteSoft: Color,
    val action: Color,
    val actionSoft: Color,
    val feedback: Color,
    val feedbackSoft: Color,
    val deal: Color,
    val dealSoft: Color,
    val sms: Color,
    val smsSoft: Color,
    val mediaOrange: Color,
    val mediaSoft: Color,
    val red: Color,
    val hairline: Color,
    val groupedBg: Color,
    val cardBg: Color,
    val editorBg: Color,
    val bodyText: Color,
    val searchBg: Color,
    val pressHighlight: Color,
    val mutedText: Color,
    val privacyBg: Color,
    val cursor: Color,
    val selection: Color,
    val link: Color
)

// پالت دقیق Apple iOS 26 Liquid Glass (Light Mode)
private val LightExtra = SarvakExtraColors(
    note = Color(0xFFE5AF0A),
    noteText = Color(0xFF806000),
    noteSoft = Color(0xFFFFF6DC),
    action = Color(0xFF007AFF),
    actionSoft = Color(0xFFE8F2FF),
    feedback = Color(0xFF0F9D8A),
    feedbackSoft = Color(0xFFE6F7F5),
    deal = Color(0xFFAF52DE),
    dealSoft = Color(0xFFF3ECFF),
    sms = Color(0xFF248A3D),
    smsSoft = Color(0xFFE6F6EA),
    mediaOrange = Color(0xFFFF9500),
    mediaSoft = Color(0x1FFF9500),
    red = Color(0xFFFF3B30),
    hairline = Color(0x493C3C43),
    groupedBg = Color(0xFFF2F2F7),
    cardBg = Color(0xFFFFFFFF),
    editorBg = Color(0xFFFFFFFF),
    bodyText = Color(0xFF000000),
    searchBg = Color(0xFFFDFDFE),
    pressHighlight = Color(0x0D000000), // rgba(0, 0, 0, 0.05)
    mutedText = Color(0xFF636366),
    privacyBg = Color(0x1AE5AF0A),
    cursor = Color(0xFFB88600),
    selection = Color(0x33FFCC00),
    link = Color(0xFF0066CC)
)

// پالت دقیق Apple Notes (iOS 26 Dark Mode)
private val DarkExtra = SarvakExtraColors(
    note = Color(0xFFFFD60A),
    noteText = Color(0xFFFFD60A),
    noteSoft = Color(0x29FFD60A),
    action = Color(0xFF0A84FF),
    actionSoft = Color(0x260A84FF),
    feedback = Color(0xFF30D158),
    feedbackSoft = Color(0x2630D158),
    deal = Color(0xFFBF5AF2),
    dealSoft = Color(0x26BF5AF2),
    sms = Color(0xFF30D158),
    smsSoft = Color(0x2630D158),
    mediaOrange = Color(0xFFFF9F0A),
    mediaSoft = Color(0x26FF9F0A),
    red = Color(0xFFFF453A),
    hairline = Color(0x99545458),
    groupedBg = Color(0xFF000000),
    cardBg = Color(0xFF1C1C1E),
    editorBg = Color(0xFF000000),
    bodyText = Color(0xFFFFFFFF),
    searchBg = Color(0xFF2C2C2E),
    pressHighlight = Color(0xFF2C2C2E),
    mutedText = Color(0xFFAEAEB2),
    privacyBg = Color(0x24FFD60A),
    cursor = Color(0xFFFFD60A),
    selection = Color(0x40FFD60A),
    link = Color(0xFF64B5FF)
)

val LocalSarvakColors = staticCompositionLocalOf { LightExtra }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF806000),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF4CC),
    onPrimaryContainer = Color(0xFF3A2800),
    secondary = Color(0xFF34C759),
    onSecondary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    // زمینه‌ی پنجره‌ها و منوها سفید، نه ته‌رنگ پیش‌فرض متریال
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    outline = Color(0xFFC6C6C8),
    error = Color(0xFFFF3B30)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFD60A),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF3B3008),
    onPrimaryContainer = Color(0xFFFFE680),
    secondary = Color(0xFF30D158),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF2C2C2E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    outline = Color(0xFF38383A),
    error = Color(0xFFFF453A)
)

private val IosPlatformStyle = PlatformTextStyle(includeFontPadding = false)
private val IosLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private val SarvakTypography = Typography(
    // عنوان صفحه فقط می‌گوید کجاییم؛ آرام می‌ماند تا خود فهرست دیده شود
    displaySmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = TypeSize.noteTitle, lineHeight = TypeLine.noteTitle, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    headlineSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Bold, fontSize = TypeSize.noteTitle, lineHeight = TypeLine.noteTitle, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    titleLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = TypeSize.heading1, lineHeight = TypeLine.heading1, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    titleMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = TypeSize.body, lineHeight = TypeLine.body, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    titleSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = TypeSize.callout, lineHeight = TypeLine.callout, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    bodyLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = TypeSize.body, lineHeight = TypeLine.body, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    bodyMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = TypeSize.secondary, lineHeight = TypeLine.secondary, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    bodySmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    labelLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = TypeSize.secondary, lineHeight = TypeLine.toolbar, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    labelMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle),
    labelSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = TypeSize.caption1, lineHeight = TypeLine.caption1, letterSpacing = 0.sp, platformStyle = IosPlatformStyle, lineHeightStyle = IosLineHeightStyle)
)

val AvatarPalette = listOf(
    Color(0xFFD49B00),
    Color(0xFF007AFF),
    Color(0xFF34C759),
    Color(0xFFAF52DE),
    Color(0xFFFF9500),
    Color(0xFF32ADE6),
    Color(0xFFFF2D55)
)

fun SarvakExtraColors.colorFor(type: EntryType): Color = when (type) {
    EntryType.NOTE -> note
    EntryType.ACTION -> action
    EntryType.FEEDBACK -> feedback
    EntryType.DEAL -> deal
    EntryType.OKR -> Color(0xFF5856D6)
}

fun SarvakExtraColors.softFor(type: EntryType): Color = when (type) {
    EntryType.NOTE -> noteSoft
    EntryType.ACTION -> actionSoft
    EntryType.FEEDBACK -> feedbackSoft
    EntryType.DEAL -> dealSoft
    EntryType.OKR -> if (groupedBg == Color(0xFF000000)) Color(0xFF232248) else Color(0xFFEEEDFB)
}

@Composable
fun SarvakTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(
        // چینش مثل Notes اپل چپ‌به‌راست است؛ متن فارسی داخل آن طبیعی خوانده می‌شود
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalSarvakColors provides if (isDark) DarkExtra else LightExtra
    ) {
        MaterialTheme(
            colorScheme = if (isDark) DarkScheme else LightScheme,
            typography = SarvakTypography.startingLeft(),
            // همه‌ی دکمه‌ها به‌جای موج اندروید، مثل iOS زیر انگشت فرو می‌روند
            content = {
                val extra = LocalSarvakColors.current
                CompositionLocalProvider(
                    LocalIndication provides IosIndication,
                    LocalTextSelectionColors provides TextSelectionColors(handleColor = extra.cursor, backgroundColor = extra.selection),
                    content = content
                )
            }
        )
    }
}

private fun Typography.startingLeft(): Typography {
    // جهت خواندن از خود متن گرفته می‌شود تا جمله‌های فارسی عددی به‌هم نریزند
    fun TextStyle.left() = copy(textAlign = TextAlign.Left, textDirection = TextDirection.ContentOrRtl)
    return Typography(
        displayLarge.left(), displayMedium.left(), displaySmall.left(),
        headlineLarge.left(), headlineMedium.left(), headlineSmall.left(),
        titleLarge.left(), titleMedium.left(), titleSmall.left(),
        bodyLarge.left(), bodyMedium.left(), bodySmall.left(),
        labelLarge.left(), labelMedium.left(), labelSmall.left()
    )
}
