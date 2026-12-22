package pk.lrc.ems.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.lrc.ems.ui.theme.ClayBox
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay
import pk.lrc.ems.ui.theme.clayInset
import pk.lrc.ems.ui.theme.clayPress

/* ---------------- cards & headings ---------------- */

/** Puffy clay card. */
@Composable
fun EmsCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    color: Color = Ems.Card,
    content: @Composable ColumnScope.() -> Unit,
) {
    ClayBox(modifier = modifier, color = color, radius = 24.dp, depth = 12.dp, onClick = onClick) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // glowing accent capsule + bold title
        Box(
            Modifier
                .size(width = 6.dp, height = 22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ems.HeroBrush)
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Ems.Ink)
        }
        trailing?.invoke()
    }
}

/** Little clay blob holding an icon. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, background: Color, size: Dp = 44.dp, iconSize: Dp = 22.dp) {
    Box(
        Modifier.size(size).clay(background, size * 0.36f, depth = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun Avatar(initials: String, size: Dp = 48.dp, fontSize: Int = 17) {
    Box(
        Modifier.size(size).clay(Ems.Peach, size * 0.36f, depth = 8.dp, brush = Ems.AvatarBrush),
        contentAlignment = Alignment.Center,
    ) { Text(initials, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = fontSize.sp) }
}

/* ---------------- buttons & fields ---------------- */

/** Big puffy clay button (blue). */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    brush: Brush = Ems.ButtonBrush,
    color: Color = Ems.Blue,
) {
    val active = enabled && !loading
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .height(58.dp)
            .clayPress(interaction)
            .clay(color, 22.dp, depth = if (active) 12.dp else 4.dp, brush = if (active) brush else Brush.verticalGradient(listOf(Color(0xFFB9BEE6), Color(0xFFA3A9D6))))
            .clickable(interactionSource = interaction, indication = null, enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 0.2.sp)
                if (icon != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Soft clay button for secondary actions (white clay, coloured text). */
@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Ems.Blue,
    color: Color = Ems.Card,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(50.dp)
            .clayPress(interaction)
            .clay(color, 18.dp, depth = 8.dp)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
            if (text.isNotEmpty()) Spacer(Modifier.width(7.dp))
        }
        if (text.isNotEmpty()) Text(text, color = tint, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1)
    }
}

/** Round clay icon button. */
@Composable
fun ClayIconButton(icon: ImageVector, contentDescription: String?, onClick: () -> Unit, tint: Color = Ems.Ink, color: Color = Ems.Card, size: Dp = 44.dp, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clayPress(interaction)
            .clay(color, size / 2, depth = 7.dp)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f)) }
}

@Composable
fun emsFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    cursorColor = Ems.Blue,
    focusedLabelColor = Ems.Blue,
    unfocusedLabelColor = Ems.Muted,
    disabledLabelColor = Ems.Muted,
    disabledTextColor = Ems.Ink,
    focusedLeadingIconColor = Ems.Blue,
    unfocusedLeadingIconColor = Ems.Muted,
    disabledLeadingIconColor = Ems.Muted,
    disabledTrailingIconColor = Ems.Muted,
)

/** Text field pressed into the clay (inset look). */
@Composable
fun EmsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val leadingSlot: (@Composable () -> Unit)? = if (leading != null) {
        { Icon(leading, null) }
    } else null
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier.fillMaxWidth().clayInset(radius = 20.dp, depth = 7.dp),
        singleLine = true,
        enabled = enabled,
        readOnly = readOnly,
        leadingIcon = leadingSlot,
        trailingIcon = trailing,
        shape = RoundedCornerShape(20.dp),
        colors = emsFieldColors(),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
    )
}

/** Puffy white search box used on the coloured headers. */
@Composable
fun HeroSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    plateStyle: Boolean = false,
    loading: Boolean = false,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().clay(Ems.Card, 24.dp, depth = 10.dp),
        placeholder = { Text(placeholder, color = Color(0xFF9DA3C2), fontSize = 15.sp, maxLines = 1) },
        leadingIcon = {
            Box(Modifier.size(36.dp).clay(Ems.BlueSoft, 12.dp, depth = 4.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Search, null, tint = Ems.Blue, modifier = Modifier.size(20.dp))
            }
        },
        trailingIcon = {
            when {
                loading -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp), color = Ems.Blue)
                value.isNotEmpty() -> IconButton(onClick = { onValueChange("") }) { Icon(Icons.Rounded.Close, "Clear", tint = Ems.Muted) }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        textStyle = if (plateStyle)
            MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = 1.5.sp, color = Ems.Ink)
        else MaterialTheme.typography.bodyLarge.copy(color = Ems.Ink),
        keyboardOptions = KeyboardOptions(
            capitalization = if (plateStyle) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
            imeAction = ImeAction.Search,
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Ems.Blue,
        ),
    )
}

/** Floating clay header slab with title, subtitle and optional content (e.g. a search box). */
@Composable
fun HeroHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Box(
        Modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clay(Ems.Blue, 34.dp, depth = 16.dp, brush = Ems.HeroBrush)
    ) {
        ClayBubbles()
        Column(Modifier.padding(horizontal = 18.dp).padding(top = 16.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    ClayIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, tint = Ems.Blue, size = 42.dp)
                } else {
                    Box(Modifier.size(42.dp).clay(Color(0x38FFFFFF), 14.dp, depth = 0.dp).border(1.dp, Color(0x80FFFFFF), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Text(subtitle, color = Color(0xFFE2E8FF), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

/** Floating glass orbs drifting in depth - decoration on lit (coloured) panels. */
@Composable
fun ClayBubbles(light: Color = Color(0x33FFFFFF)) {
    val t = rememberInfiniteTransition(label = "orbs")
    val bob by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "bob")
    val bob2 by t.animateFloat(5f, -5f, infiniteRepeatable(tween(3400), RepeatMode.Reverse), label = "bob2")
    Box(Modifier.fillMaxWidth()) {
        GlassOrb(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 14.dp)
                .graphicsLayer { translationY = bob * density }
                .size(58.dp)
        )
        GlassOrb(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 74.dp, end = 70.dp)
                .graphicsLayer { translationY = bob2 * density }
                .size(24.dp)
        )
    }
}

/** A glossy glass sphere: radial body + specular highlight + rim. */
@Composable
fun GlassOrb(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0x66FFFFFF), Color(0x1FFFFFFF), Color(0x0AFFFFFF)),
                center = androidx.compose.ui.geometry.Offset(center.x - r * 0.35f, center.y - r * 0.35f),
                radius = r * 1.4f,
            ),
            r,
        )
        drawCircle(Color(0x8CFFFFFF), r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
        drawCircle(Color(0xCCFFFFFF), r * 0.18f, androidx.compose.ui.geometry.Offset(center.x - r * 0.38f, center.y - r * 0.42f))
    }
}

/* ---------------- vehicle bits ---------------- */

@Composable
fun PlateChip(text: String, large: Boolean = false, masked: Boolean = false) {
    val shape = RoundedCornerShape(if (large) 14.dp else 10.dp)
    Row(
        Modifier
            .clay(Color.White, if (large) 14.dp else 10.dp, depth = if (large) 7.dp else 4.dp)
            .border(if (large) 2.dp else 1.2.dp, Color(0xFF2E3466), shape)
            .padding(start = if (large) 8.dp else 5.dp, end = if (large) 16.dp else 10.dp, top = if (large) 7.dp else 4.dp, bottom = if (large) 7.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(5.dp)).background(Ems.Green).padding(horizontal = 4.dp, vertical = 2.dp)
        ) { Text("PK", color = Color.White, fontSize = if (large) 11.sp else 9.sp, fontWeight = FontWeight.ExtraBold) }
        Spacer(Modifier.width(if (large) 10.dp else 7.dp))
        Text(
            if (masked) "•••• ••••" else text.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (large) 22.sp else 14.sp,
            letterSpacing = if (large) 2.sp else 1.sp,
            color = if (masked) Ems.Muted else Ems.Ink,
            maxLines = 1,
        )
    }
}

data class StatusStyle(val color: Color, val soft: Color, val icon: ImageVector, val label: String, val note: String)

/** Shown with every pending vehicle (change the wording here only). */
const val PENDING_NOTE = "Removed by Government of Sindh. Exemption letter required from Works & Services Department."

fun statusStyle(status: String, text: String = ""): StatusStyle = when (status) {
    "exempted" -> StatusStyle(Ems.Green, Ems.GreenSoft, Icons.Rounded.CheckCircle, text.ifBlank { "Fully Exempted" }, "No challan for this vehicle")
    "discounted" -> StatusStyle(Ems.Violet, Ems.VioletSoft, Icons.Rounded.Percent, text.ifBlank { "50% Discounted" }, "Only 50% challan applies")
    "pending" -> StatusStyle(Ems.Amber, Ems.AmberSoft, Icons.Rounded.HourglassTop, text.ifBlank { "Pending Approval" }, PENDING_NOTE)
    else -> StatusStyle(Ems.Muted, Color(0xFFEDEFF8), Icons.AutoMirrored.Rounded.HelpOutline, text.ifBlank { "No Concession" }, "Approved, but no concession selected")
}

/** Small clay pill. */
@Composable
fun Pill(text: String, color: Color, background: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clay(background, 50.dp, depth = 3.dp).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
fun InfoRow(label: String, value: String, icon: ImageVector? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Box(Modifier.size(30.dp).clay(Ems.BlueSoft, 10.dp, depth = 3.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Ems.Blue, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        Text(label, color = Ems.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value.ifBlank { "—" }, color = Ems.Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.3f),
        )
    }
}

/* ---------------- states ---------------- */

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String = "", modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "empty")
    val bob by t.animateFloat(-4f, 4f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "bob")
    Column(modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.graphicsLayer { translationY = bob * density }.size(84.dp).clay(Ems.BlueSoft, 30.dp, depth = 12.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Ems.Blue, modifier = Modifier.size(36.dp)) }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ems.Ink, textAlign = TextAlign.Center)
        if (text.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Ems.Muted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).clay(Ems.RedSoft, 30.dp, depth = 12.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.WifiOff, null, tint = Ems.Red, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Ems.Ink2, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            ClayButton("Try again", onRetry, icon = Icons.Rounded.Refresh)
        }
    }
}

@Composable
fun LoadingBlock(text: String = "Loading…") {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clay(Ems.Card, 32.dp, depth = 10.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Ems.Blue, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(text, color = Ems.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun MessageBanner(text: String, color: Color, background: Color, icon: ImageVector, visible: Boolean = true) {
    AnimatedVisibility(visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Row(
            Modifier.fillMaxWidth().clay(background, 20.dp, depth = 6.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Text(text, color = color, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}


/** Full-screen photo viewer: whole image fitted to the screen, pinch to zoom, drag to move, double-tap to reset. */
@Composable
fun ImageViewer(url: String, title: String, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        var scale by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val state = androidx.compose.foundation.gestures.rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 5f)
            offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan
        }
        Box(Modifier.fillMaxSize().background(Color(0xF2050716))) {
            coil.compose.AsyncImage(
                model = url,
                contentDescription = title,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            Row(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color(0x33FFFFFF))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
            }
            Text(
                "Pinch to zoom",
                color = Color(0x99FFFFFF), fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(18.dp),
            )
        }
    }
}
