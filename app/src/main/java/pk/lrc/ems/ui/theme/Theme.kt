package pk.lrc.ems.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Light / dark mode switch (saved on the phone by EmsApp). Reading it inside composition re-themes the app. */
object ThemeMode {
    var dark by mutableStateOf(false)
}

private inline fun dl(light: Long, dark: Long): Color = Color(if (ThemeMode.dark) dark else light)

object Ems {
    // ---- Spatial palette: light = airy glass, dark = deep space glass ----
    val Navy: Color get() = dl(0xFF0E1236, 0xFF0B0E2A)
    val Navy2: Color get() = dl(0xFF262B6B, 0xFF2B3277)
    val Blue: Color get() = dl(0xFF4F5BFF, 0xFF7C86FF)
    val Blue2: Color get() = dl(0xFF7C86FF, 0xFF9DA5FF)
    val BlueSoft: Color get() = dl(0xFFE4E7FF, 0xFF262E6E)
    val Green: Color get() = dl(0xFF00A86F, 0xFF2BD99A)
    val GreenSoft: Color get() = dl(0xFFD9F7EA, 0xFF113F35)
    val Amber: Color get() = dl(0xFFF07A00, 0xFFFFA23D)
    val AmberSoft: Color get() = dl(0xFFFFEBD6, 0xFF45301A)
    val Violet: Color get() = dl(0xFF8B3DFF, 0xFFB085FF)
    val VioletSoft: Color get() = dl(0xFFEEE3FF, 0xFF35246A)
    val Red: Color get() = dl(0xFFF0306F, 0xFFFF6B9A)
    val RedSoft: Color get() = dl(0xFFFFE0EA, 0xFF4A1D35)
    val Peach = Color(0xFFFF9A6B)
    val Pink = Color(0xFFFF3D8B)
    val Yellow = Color(0xFFFFC233)
    val Teal = Color(0xFF00B8D9)
    val Lime = Color(0xFF7EE0B4)
    val Ink: Color get() = dl(0xFF0E1236, 0xFFEEF0FF)
    val Ink2: Color get() = dl(0xFF2E3466, 0xFFC9CDF5)
    val Muted: Color get() = dl(0xFF5E6590, 0xFF9CA2D0)
    val Line: Color get() = dl(0x33262B6B, 0x33FFFFFF)
    val Bg: Color get() = dl(0xFFEEEFFF, 0xFF0D1030)
    /** Panel colour: white glass in light mode, deep navy glass in dark mode. */
    val Card: Color get() = dl(0xFFFFFFFF, 0xFF1B2052)
    val Mint = Color(0xFF7EE0B4)

    val HeroBrush = Brush.linearGradient(listOf(Color(0xFF4F5BFF), Color(0xFF8B3DFF), Color(0xFFFF3D8B)))
    val NightBrush = Brush.linearGradient(listOf(Color(0xFF1B1F5E), Color(0xFF5B2DD6), Color(0xFFB531C9)))
    val ButtonBrush = Brush.linearGradient(listOf(Color(0xFF5B67FF), Color(0xFF8B3DFF), Color(0xFFE0399A)))
    val AvatarBrush = Brush.linearGradient(listOf(Color(0xFFFFB36B), Color(0xFFFF5D8F), Color(0xFF8B3DFF)))
    private val BgLight = Brush.verticalGradient(listOf(Color(0xFFF4F2FF), Color(0xFFE7ECFF), Color(0xFFF7E9FF)))
    private val BgDark = Brush.verticalGradient(listOf(Color(0xFF090B24), Color(0xFF111641), Color(0xFF1C1240)))
    val BgBrush: Brush get() = if (ThemeMode.dark) BgDark else BgLight
}

private fun appColors() = if (ThemeMode.dark) darkColorScheme(
    primary = Ems.Blue,
    onPrimary = Color.White,
    primaryContainer = Ems.BlueSoft,
    onPrimaryContainer = Ems.Ink,
    secondary = Ems.Green,
    onSecondary = Color.White,
    secondaryContainer = Ems.GreenSoft,
    tertiary = Ems.Violet,
    background = Ems.Bg,
    onBackground = Ems.Ink,
    surface = Ems.Card,
    onSurface = Ems.Ink,
    surfaceVariant = Color(0xFF232A60),
    onSurfaceVariant = Ems.Muted,
    surfaceContainer = Ems.Card,
    surfaceContainerHigh = Color(0xFF222861),
    surfaceContainerHighest = Color(0xFF29306B),
    outline = Ems.Muted,
    outlineVariant = Ems.Line,
    error = Ems.Red,
) else lightColorScheme(
    primary = Ems.Blue,
    onPrimary = Color.White,
    primaryContainer = Ems.BlueSoft,
    onPrimaryContainer = Ems.Navy2,
    secondary = Ems.Green,
    onSecondary = Color.White,
    secondaryContainer = Ems.GreenSoft,
    tertiary = Ems.Violet,
    background = Ems.Bg,
    onBackground = Ems.Ink,
    surface = Ems.Card,
    onSurface = Ems.Ink,
    surfaceVariant = Color(0xFFF2F3FF),
    onSurfaceVariant = Ems.Muted,
    outline = Ems.Muted,
    outlineVariant = Ems.Line,
    error = Ems.Red,
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 20.sp),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun EmsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = appColors(), typography = AppTypography, shapes = AppShapes, content = content)
}
