package pk.lrc.ems.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Ems {
    // ---- Spatial palette: deep ink text, vivid lit accents, airy glass ----
    val Navy = Color(0xFF0E1236)
    val Navy2 = Color(0xFF262B6B)
    val Blue = Color(0xFF4F5BFF)
    val Blue2 = Color(0xFF7C86FF)
    val BlueSoft = Color(0xFFE4E7FF)
    val Green = Color(0xFF00A86F)
    val GreenSoft = Color(0xFFD9F7EA)
    val Amber = Color(0xFFF07A00)
    val AmberSoft = Color(0xFFFFEBD6)
    val Violet = Color(0xFF8B3DFF)
    val VioletSoft = Color(0xFFEEE3FF)
    val Red = Color(0xFFF0306F)
    val RedSoft = Color(0xFFFFE0EA)
    val Peach = Color(0xFFFF9A6B)
    val Pink = Color(0xFFFF3D8B)
    val Yellow = Color(0xFFFFC233)
    val Teal = Color(0xFF00B8D9)
    val Lime = Color(0xFF7EE0B4)
    val Ink = Color(0xFF0E1236)
    val Ink2 = Color(0xFF2E3466)
    val Muted = Color(0xFF5E6590)
    val Line = Color(0x33262B6B)
    val Bg = Color(0xFFEEEFFF)
    val Card = Color(0xFFFFFFFF)
    val Mint = Color(0xFF7EE0B4)

    val HeroBrush = Brush.linearGradient(listOf(Color(0xFF4F5BFF), Color(0xFF8B3DFF), Color(0xFFFF3D8B)))
    val NightBrush = Brush.linearGradient(listOf(Color(0xFF1B1F5E), Color(0xFF5B2DD6), Color(0xFFB531C9)))
    val ButtonBrush = Brush.linearGradient(listOf(Color(0xFF5B67FF), Color(0xFF8B3DFF), Color(0xFFE0399A)))
    val AvatarBrush = Brush.linearGradient(listOf(Color(0xFFFFB36B), Color(0xFFFF5D8F), Color(0xFF8B3DFF)))
    val BgBrush = Brush.verticalGradient(listOf(Color(0xFFF4F2FF), Color(0xFFE7ECFF), Color(0xFFF7E9FF)))
}

private val AppColors = lightColorScheme(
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
    MaterialTheme(colorScheme = AppColors, typography = AppTypography, shapes = AppShapes, content = content)
}
