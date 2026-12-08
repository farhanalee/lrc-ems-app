package pk.lrc.ems.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * SPATIAL design system (glass panels floating in depth).
 * Function names are kept from the earlier versions so every screen picks up the new look.
 *  - clay()      : floating glass panel = frosted translucent fill + light-edge rim + soft coloured depth shadow.
 *                  Solid / gradient blocks become glowing "lit" surfaces with a glossy top sheen.
 *  - clayInset() : recessed glass well for inputs.
 *  - clayPress() : press pushes the panel back in depth (scale down + dim lift).
 */

/** Rim light: bright top-left edge fading out, like light catching a glass pane. */
private val RimBrush = Brush.linearGradient(
    listOf(Color(0xF2FFFFFF), Color(0x40FFFFFF), Color(0x1AFFFFFF), Color(0x80FFFFFF)),
)
private val RimDark = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x14FFFFFF), Color(0x40FFFFFF)))
/** Dark mode rim: a cooler, dimmer edge light. */
private val RimNight = Brush.linearGradient(
    listOf(Color(0x66B7BCFF), Color(0x1AFFFFFF), Color(0x0AFFFFFF), Color(0x40B7BCFF)),
)

/** Glossy sheen on the top half of a panel. */
private val Sheen = Brush.verticalGradient(0f to Color(0x59FFFFFF), 0.45f to Color(0x0DFFFFFF), 1f to Color(0x00FFFFFF))
private val SheenNight = Brush.verticalGradient(0f to Color(0x1FFFFFFF), 0.45f to Color(0x05FFFFFF), 1f to Color(0x00FFFFFF))

private fun isGlass(color: Color, hasBrush: Boolean) = !hasBrush && color.luminance() > 0.72f

/**
 * Floating spatial panel.
 * @param depth how far the panel floats above the scene (0 = flat).
 */
fun Modifier.clay(
    color: Color = Ems.Card,
    radius: Dp = 28.dp,
    depth: Dp = 14.dp,
    brush: Brush? = null,
    shadowColor: Color? = null,
): Modifier {
    val flat = depth.value <= 0f
    val shape = RoundedCornerShape(radius)
    val dark = ThemeMode.dark
    val lightInput = isGlass(color, brush != null)
    // in dark mode every light panel colour becomes deep glass, keeping a hint of its tint
    val glass = lightInput || (dark && brush == null && color == Ems.Card)
    val base = if (dark && lightInput) lerp(Ems.Card, color, 0.10f) else color
    val glow = shadowColor ?: when {
        glass -> if (dark) Color(0xFF000000) else Color(0xFF3B2DB8)
        brush != null -> Ems.Violet
        else -> color
    }
    val elevation = (depth.value * 1.4f).coerceIn(0f, 26f).dp
    val fill = if (glass) base.copy(alpha = if (dark) 0.80f else 0.74f) else color
    val sheen = if (dark) SheenNight else Sheen
    val rim = when {
        glass -> if (dark) RimNight else RimBrush
        else -> RimDark
    }
    return this
        .then(
            if (!flat) Modifier.shadow(elevation, shape, clip = false, ambientColor = glow.copy(alpha = 0.35f), spotColor = glow.copy(alpha = if (glass) (if (dark) 0.6f else 0.30f) else 0.65f))
            else Modifier,
        )
        .clip(shape)
        .then(if (brush != null) Modifier.background(brush) else Modifier.background(fill))
        .then(
            if (!flat) Modifier.drawWithContent {
                drawRect(sheen)
                drawContent()
            } else Modifier,
        )
        .then(if (!flat) Modifier.border(if (glass) 1.2.dp else 1.dp, rim, shape) else Modifier)
}

/** Recessed glass well for text fields and pickers. */
fun Modifier.clayInset(color: Color = Color.White, radius: Dp = 20.dp, depth: Dp = 8.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    val dark = ThemeMode.dark
    val light = color.luminance() > 0.72f
    val fill = when {
        dark && light -> Color(0xB30A0D2B)
        light -> color.copy(alpha = 0.55f)
        else -> color
    }
    val inner = if (dark) Brush.verticalGradient(0f to Color(0x40000000), 0.25f to Color(0x00000000), 1f to Color(0x0AFFFFFF))
    else Brush.verticalGradient(0f to Color(0x1A1B1550), 0.25f to Color(0x00000000), 1f to Color(0x14FFFFFF))
    val edge = if (dark) Brush.verticalGradient(listOf(Color(0x66000000), Color(0x40B7BCFF)))
    else Brush.verticalGradient(listOf(Color(0x332A2470), Color(0xE6FFFFFF)))
    return this
        .clip(shape)
        .background(fill)
        .background(inner)
        .border(1.2.dp, edge, shape)
}

/** Press: the panel sinks back into the scene. */
fun Modifier.clayPress(interaction: MutableInteractionSource): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    graphicsLayer {
        val s = 1f - 0.05f * p
        scaleX = s
        scaleY = s
        alpha = 1f - 0.08f * p
    }
}

/** Panel with optional click (no ripple - it sinks back instead). */
@Composable
fun ClayBox(
    modifier: Modifier = Modifier,
    color: Color = Ems.Card,
    radius: Dp = 28.dp,
    depth: Dp = 14.dp,
    brush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .then(if (onClick != null) Modifier.clayPress(interaction) else Modifier)
            .clay(color, radius, depth, brush)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier),
        content = content,
    )
}

/** Vivid accents for action tiles (each shown as a lit gradient orb). */
val MaxiAccents = listOf(Color(0xFF4F5BFF), Color(0xFF8B3DFF), Color(0xFFFF3D8B), Color(0xFF00B8D9), Color(0xFFFF7A1A), Color(0xFF00B37A))

/** Gradient for an accent: lighter top-left to the accent. */
fun accentBrush(c: Color): Brush = Brush.linearGradient(listOf(lerpWhite(c, 0.35f), c, lerpDark(c, 0.15f)))
private fun lerpWhite(c: Color, t: Float) = Color(c.red + (1 - c.red) * t, c.green + (1 - c.green) * t, c.blue + (1 - c.blue) * t, 1f)
private fun lerpDark(c: Color, t: Float) = Color(c.red * (1 - t), c.green * (1 - t), c.blue * (1 - t), 1f)
