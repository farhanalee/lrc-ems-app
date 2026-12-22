package pk.lrc.roadupdates.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object Lrc {
    // v3 palette — lime green + beige (names kept so every screen picks up the new colours)
    val Dark = Color(0xFF1E2E0E)      // deep olive (top bars, dark cards)
    val Green = Color(0xFF2F4A14)     // olive
    val Green2 = Color(0xFF4E7A1E)    // leaf green
    val Green3 = Color(0xFF6A9B26)
    val Gold = Color(0xFFA6D33C)      // lime (main accent / buttons)
    val Gold2 = Color(0xFFF3E9CF)     // light beige (text on dark)
    val Mint = Color(0xFF2FB36A)
    val Blue = Color(0xFF4F8FE0)
    val Red = Color(0xFFD64545)
    val Bg = Color(0xFFF6F1E6)        // beige page background
    val Ink = Color(0xFF1F2A14)
    val Muted = Color(0xFF6B7258)
    val Line = Color(0xFFE7DFCB)

    // extra v3 colours
    val Lime = Color(0xFFA6D33C)
    val LimeSoft = Color(0xFFDCEFA6)
    val Beige = Color(0xFFF6F1E6)
    val Beige2 = Color(0xFFEADFC4)
    val Sand = Color(0xFFB89B5E)
    val SosRed = Color(0xFFE3262F)

    val heroBrush = Brush.linearGradient(listOf(Color(0xFF16230A), Green, Green2))
    val goldBrush = Brush.linearGradient(listOf(Gold, Color(0xFFD8EC8A)))
    val limeBrush = Brush.linearGradient(listOf(Color(0xFFB9E05A), Color(0xFF7FAE2A), Color(0xFF4E7A1E)))
    val oliveBrush = Brush.linearGradient(listOf(Color(0xFF6A9B26), Color(0xFF3B5C17), Color(0xFF1E2E0E)))
    val sosBrush = Brush.linearGradient(listOf(Color(0xFFFF6A5A), Color(0xFFE3262F), Color(0xFF8D0F16)))
    val pageBrush = Brush.verticalGradient(listOf(Color(0xFFF8F3E7), Color(0xFFF1EEDA), Color(0xFFE9F2D2)))

    fun statusColor(status: String): Color = when (status) {
        "Ongoing" -> Gold
        "Planned" -> Blue
        "Resolved", "Approved" -> Mint
        "Hidden" -> Muted
        "Pending" -> Gold
        else -> Muted
    }
}

@Composable
fun LrcTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Lrc.Green2,
            onPrimary = Color.White,
            primaryContainer = Lrc.Gold2,
            onPrimaryContainer = Lrc.Dark,
            secondary = Lrc.Gold,
            onSecondary = Lrc.Dark,
            background = Lrc.Bg,
            onBackground = Lrc.Ink,
            surface = Color.White,
            onSurface = Lrc.Ink,
            surfaceVariant = Color(0xFFF1ECDD),
            onSurfaceVariant = Lrc.Muted,
            error = Lrc.Red,
            outline = Color(0xFFD8CFB6)
        ),
        content = content
    )
}
