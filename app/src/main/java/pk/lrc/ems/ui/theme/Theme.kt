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
    val Navy = Color(0xFF0A1630)
    val Navy2 = Color(0xFF10224A)
    val Blue = Color(0xFF1D5BD8)
    val Blue2 = Color(0xFF3B7BFF)
    val BlueSoft = Color(0xFFE8F0FF)
    val Green = Color(0xFF0F9F6E)
    val GreenSoft = Color(0xFFE3F6EE)
    val Amber = Color(0xFFC27803)
    val AmberSoft = Color(0xFFFFF4DC)
    val Violet = Color(0xFF6D4CE0)
    val VioletSoft = Color(0xFFEFEAFF)
    val Red = Color(0xFFD92D4B)
    val RedSoft = Color(0xFFFDE8EC)
    val Ink = Color(0xFF0F172A)
    val Ink2 = Color(0xFF334155)
    val Muted = Color(0xFF64748B)
    val Line = Color(0xFFE4E9F2)
    val Bg = Color(0xFFF3F6FB)
    val Mint = Color(0xFF4FE0A8)

    val HeroBrush = Brush.linearGradient(listOf(Color(0xFF0D2257), Color(0xFF133A8A), Color(0xFF1D5BD8)))
    val NightBrush = Brush.verticalGradient(listOf(Color(0xFF08132B), Color(0xFF0F2B6B), Color(0xFF1747B3)))
    val ButtonBrush = Brush.horizontalGradient(listOf(Blue2, Blue))
    val AvatarBrush = Brush.linearGradient(listOf(Blue2, Green))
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
    surface = Color.White,
    onSurface = Ems.Ink,
    surfaceVariant = Color(0xFFF8FAFD),
    onSurfaceVariant = Ems.Muted,
    outline = Color(0xFFD8E0EC),
    outlineVariant = Ems.Line,
    error = Ems.Red,
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EmsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColors, typography = AppTypography, shapes = AppShapes, content = content)
}
