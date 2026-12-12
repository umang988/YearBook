package com.bdaycal.app.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bdaycal.app.R

// ---- Kawaii notebook: a pink page, one cream sheet of grid paper, hand-cut lavender labels,
// a pink cloud for each title, and little drawn faces for avatars.

/** The colours that change between light and dark mode. */
@Immutable
data class Paper(
    /** Behind the sheet. */
    val page: Color,
    /** The grid-paper sheet everything sits on. */
    val sheet: Color,
    val grid: Color,
    val pageShadow: Color,
    val navShadow: Color,
    /** Text straight on the sheet. */
    val ink: Color,
    /** Lilac labels over each box, and icon strokes. */
    val label: Color,
    /** The hand-cut boxes: one per person, field and setting. */
    val bar: Color,
    val barInk: Color,
    val barSoft: Color,
    /** Countdown numbers on the list: raspberry pink in light mode, soft pink in dark. */
    val num: Color,
    val error: Color,
    val dark: Boolean,
)

val LightPaper = Paper(
    page = Color(0xFFFFD3E4),
    sheet = Color(0xFFFFF9E8),
    grid = Color(0xFFFBEFC8),
    pageShadow = Color(0x61C45C8C),
    navShadow = Color(0x52C45C8C),
    ink = Color(0xFF3E3557),
    label = Color(0xFF6A55B8),
    bar = Color(0xFFD5CCF6),
    barInk = Color(0xFF3E3557),
    barSoft = Color(0xFF4E4370),
    num = Color(0xFFC93673),
    error = Color(0xFFB4235A),
    dark = false,
)

val DarkPaper = Paper(
    page = Color(0xFF2B1D33),
    sheet = Color(0xFF221E36),
    grid = Color(0xFF2A2541),
    pageShadow = Color(0x8C000000),
    navShadow = Color(0x80000000),
    ink = Color(0xFFF1EDFF),
    label = Color(0xFFC9BDFF),
    bar = Color(0xFF3A3360),
    barInk = Color(0xFFF1EDFF),
    barSoft = Color(0xFFC9BDFF),
    num = Color(0xFFFFB8D2),
    error = Color(0xFFFFB4C8),
    dark = true,
)

/** Part way from this paper to [other], for fading between light and dark. */
fun Paper.lerp(other: Paper, t: Float) = Paper(
    page = lerp(page, other.page, t),
    sheet = lerp(sheet, other.sheet, t),
    grid = lerp(grid, other.grid, t),
    pageShadow = lerp(pageShadow, other.pageShadow, t),
    navShadow = lerp(navShadow, other.navShadow, t),
    ink = lerp(ink, other.ink, t),
    label = lerp(label, other.label, t),
    bar = lerp(bar, other.bar, t),
    barInk = lerp(barInk, other.barInk, t),
    barSoft = lerp(barSoft, other.barSoft, t),
    num = lerp(num, other.num, t),
    error = lerp(error, other.error, t),
    dark = if (t < 0.5f) dark else other.dark,
)

val LocalPaper = staticCompositionLocalOf { LightPaper }

/** Colours that stay the same in both modes: the pink cloud, the big card, the doodles. */
object Kawaii {
    /** The cloud behind titles, the + button, Save and other main buttons. */
    val Cloud = Color(0xFFFFB8D2)
    val CloudInk = Color(0xFF6A55B8)
    val Wind = Color(0xFF9C8CE0)
    val Card = Color(0xFFFFC9DC)
    val CardBack = Color(0xFFC9B8F5)
    val CardInk = Color(0xFF3E3557)
    val CardSoft = Color(0xFF4E4370)
    val Lavender = Color(0xFFD5CCF6)
    val Star = Color(0xFFA797E8)
    val Heart = Color(0xFFFFB0CB)
    val Flame = Color(0xFFFF8FB5)
    /** Badges for anniversaries and occasions. */
    val Rose = Color(0xFFE86E99)
    /** A deeper pink for countdown numbers on light lavender and on pink: Rose is too pale to read there. */
    val Raspberry = Color(0xFFC93673)
    /** Sparkles and the pompom on the party hat. */
    val Sun = Color(0xFFFCD86B)
    /** Star friends: a gold star sticker on a butter paper layer. */
    val Gold = Color(0xFFF2B53A)
    val Butter = Color(0xFFFCE39A)
    /** Eyes and smiles. */
    val FaceInk = Color(0xFF2D2638)
    val Blush = Color(0xFFFF7FA6)
    /** Remembrance avatars: a white flower on soft grey-lilac. */
    val Remembrance = Color(0xFFCFC8DD)
    val Bunting = listOf(Color(0xFFA9CFF2), Color(0xFFFCE39A), Color(0xFFBFE0A9), Color(0xFFB9A8EE), Color.White)
}

/**
 * Avatar colours, by stored index. Indexes 0 to 5 were coral, mango, mint, sky, lilac and bubblegum
 * before the redesign, so each keeps the nearest pastel; aqua is new.
 */
val AvatarColors = listOf(
    Color(0xFFF9C3A6), // peach
    Color(0xFFF8DC7A), // butter
    Color(0xFFBFE0A9), // sage
    Color(0xFFA9CFF2), // sky
    Color(0xFFCDBDF3), // lilac
    Color(0xFFF6A9C1), // pink
    Color(0xFFA8DDE0), // aqua
)
val AvatarColorNames = listOf("Peach", "Butter", "Sage", "Sky", "Lilac", "Pink", "Aqua")

/** The order the colour picker shows them in: pink first, round the rainbow. */
val AvatarColorOrder = listOf(5, 0, 1, 2, 3, 4, 6)

fun avatarColor(index: Int): Color = AvatarColors[index.mod(AvatarColors.size)]

// ---- Type: Fredoka, round and bouncy, for titles, labels and numbers; Nunito for reading.
// Static weights rather than variable fonts: variable resource fonts don't reliably honour weight.

val Fredoka = FontFamily(
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
)
val Nunito = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

fun fredoka(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = Fredoka, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
)

fun nunito(size: Int, line: Int, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = Nunito, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
)

/** The handful of styles the screens use, named for what they are. */
object Type {
    val cloud = fredoka(28, 34, FontWeight.Bold)
    val heroName = fredoka(28, 34, FontWeight.Bold)
    val countdown = fredoka(46, 46, FontWeight.Bold)
    val countdownUnit = fredoka(20, 24)
    val todayBig = fredoka(26, 32, FontWeight.Bold)
    /** The lilac date or field name over each box. */
    val label = fredoka(15, 20)
    val name = fredoka(17, 21)
    val line = nunito(13, 17)
    val heroLine = nunito(15, 20, FontWeight.ExtraBold)
    val days = fredoka(20, 22, FontWeight.Bold)
    val daysUnit = nunito(11, 13, FontWeight.ExtraBold)
    /** "days to go" under the big number on the next-date card. */
    val countdownSmallUnit = fredoka(16, 20)
    /** The little calendar page on each row, and its bigger copy on the next-date card. */
    val pageMonth = nunito(9, 15, FontWeight.Black).copy(letterSpacing = 0.1.em)
    val pageDay = fredoka(20, 23, FontWeight.Bold)
    val pageWeekday = nunito(9, 11, FontWeight.ExtraBold)
    val pageMonthBig = nunito(11, 19, FontWeight.Black).copy(letterSpacing = 0.1.em)
    val pageDayBig = fredoka(28, 30, FontWeight.Bold)
    val pageWeekdayBig = nunito(11, 13, FontWeight.ExtraBold)
    val field = nunito(16, 22)
    val button = fredoka(17, 22)
    val bigButton = fredoka(18, 22, FontWeight.Bold)
    val body = nunito(15, 21, FontWeight.SemiBold)
    val small = nunito(13, 17, FontWeight.SemiBold)
}

val AppTypography = Typography(
    displayLarge = fredoka(46, 46, FontWeight.Bold),
    displayMedium = fredoka(36, 42, FontWeight.Bold),
    displaySmall = fredoka(30, 36, FontWeight.Bold),
    headlineLarge = fredoka(28, 34, FontWeight.Bold),
    headlineMedium = fredoka(24, 30, FontWeight.Bold),
    headlineSmall = fredoka(22, 28, FontWeight.SemiBold),
    titleLarge = fredoka(20, 26, FontWeight.SemiBold),
    titleMedium = fredoka(16, 22),
    titleSmall = fredoka(14, 20),
    bodyLarge = nunito(16, 23, FontWeight.SemiBold),
    bodyMedium = nunito(14, 20, FontWeight.SemiBold),
    bodySmall = nunito(12, 16, FontWeight.SemiBold),
    labelLarge = fredoka(15, 20),
    labelMedium = nunito(12, 16, FontWeight.ExtraBold),
    labelSmall = nunito(11, 14, FontWeight.ExtraBold),
)

// Material colours, for the parts still drawn by Material: dialogs, menus, the switch, the time picker.
private val LightColors = lightColorScheme(
    primary = LightPaper.label,
    onPrimary = Color.White,
    primaryContainer = LightPaper.bar,
    onPrimaryContainer = LightPaper.ink,
    secondary = Kawaii.Rose,
    onSecondary = Color.White,
    secondaryContainer = Kawaii.Cloud,
    onSecondaryContainer = LightPaper.ink,
    tertiary = Kawaii.Rose,
    onTertiary = Color.White,
    background = LightPaper.page,
    onBackground = LightPaper.ink,
    surface = LightPaper.sheet,
    onSurface = LightPaper.ink,
    surfaceVariant = LightPaper.bar,
    onSurfaceVariant = LightPaper.barSoft,
    surfaceContainerLowest = LightPaper.sheet,
    surfaceContainerLow = LightPaper.sheet,
    surfaceContainer = LightPaper.sheet,
    surfaceContainerHigh = LightPaper.sheet,
    surfaceContainerHighest = Color(0xFFEDE7FB),
    outline = Kawaii.Star,
    outlineVariant = LightPaper.bar,
    inverseSurface = LightPaper.ink,
    inverseOnSurface = LightPaper.sheet,
    inversePrimary = Kawaii.Cloud,
    error = LightPaper.error,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = DarkPaper.label,
    onPrimary = Color(0xFF2B1D33),
    primaryContainer = DarkPaper.bar,
    onPrimaryContainer = DarkPaper.ink,
    secondary = Kawaii.Cloud,
    onSecondary = Kawaii.CardInk,
    secondaryContainer = Kawaii.Cloud,
    onSecondaryContainer = Kawaii.CardInk,
    tertiary = Kawaii.Cloud,
    onTertiary = Kawaii.CardInk,
    background = DarkPaper.page,
    onBackground = DarkPaper.ink,
    surface = DarkPaper.sheet,
    onSurface = DarkPaper.ink,
    surfaceVariant = DarkPaper.bar,
    onSurfaceVariant = DarkPaper.barSoft,
    surfaceContainerLowest = DarkPaper.sheet,
    surfaceContainerLow = DarkPaper.sheet,
    surfaceContainer = DarkPaper.sheet,
    surfaceContainerHigh = DarkPaper.sheet,
    surfaceContainerHighest = DarkPaper.bar,
    outline = Color(0xFF7A6CB8),
    outlineVariant = DarkPaper.bar,
    inverseSurface = DarkPaper.ink,
    inverseOnSurface = DarkPaper.sheet,
    inversePrimary = DarkPaper.label,
    error = DarkPaper.error,
    onError = Color(0xFF4A0F2A),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BirthdaysTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // Switching themes in Settings fades the paper across rather than snapping. Starts settled, so no fade on launch.
    val t by animateFloatAsState(if (darkTheme) 1f else 0f, tween(420), label = "theme")
    val paper = when (t) {
        0f -> LightPaper
        1f -> DarkPaper
        else -> LightPaper.lerp(DarkPaper, t)
    }
    CompositionLocalProvider(LocalPaper provides paper) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
