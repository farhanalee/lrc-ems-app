package pk.lrc.ems.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import pk.lrc.ems.ui.theme.Ems

/* ---------------- cards & headings ---------------- */

@Composable
fun EmsCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = Color(0x14101C3A), spotColor = Color(0x1A101C3A))
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Ems.Line),
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Ems.Ink, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, background: Color, size: Dp = 44.dp, iconSize: Dp = 22.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(background),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun Avatar(initials: String, size: Dp = 48.dp, fontSize: Int = 17) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(Ems.AvatarBrush),
        contentAlignment = Alignment.Center,
    ) { Text(initials, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = fontSize.sp) }
}

/* ---------------- buttons & fields ---------------- */

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val active = enabled && !loading
    Button(
        onClick = onClick,
        enabled = active,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(if (active) Ems.ButtonBrush else Brush.horizontalGradient(listOf(Color(0xFF9DB4E8), Color(0xFF8EA6DD)))),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (icon != null) {
                        Spacer(Modifier.width(8.dp))
                        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun emsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ems.Blue2,
    unfocusedBorderColor = Color(0xFFD8E0EC),
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color(0xFFFBFCFE),
    disabledContainerColor = Color(0xFFF4F7FB),
    disabledBorderColor = Color(0xFFE1E7F0),
    disabledTextColor = Ems.Ink,
    disabledLabelColor = Ems.Muted,
    disabledLeadingIconColor = Ems.Muted,
    disabledTrailingIconColor = Ems.Muted,
    focusedLeadingIconColor = Ems.Blue,
    unfocusedLeadingIconColor = Ems.Muted,
)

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
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    val leadingSlot: (@Composable () -> Unit)? = if (leading != null) {
        { Icon(leading, null) }
    } else null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        readOnly = readOnly,
        leadingIcon = leadingSlot,
        trailingIcon = trailing,
        shape = RoundedCornerShape(14.dp),
        colors = emsFieldColors(),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
    )
}

/** White search box used inside the blue headers. */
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
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(18.dp), spotColor = Color(0x55000000)),
        placeholder = { Text(placeholder, color = Color(0xFF94A3B8), fontSize = 15.sp) },
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Ems.Blue) },
        trailingIcon = {
            when {
                loading -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp), color = Ems.Blue)
                value.isNotEmpty() -> IconButton(onClick = { onValueChange("") }) { Icon(Icons.Rounded.Close, "Clear", tint = Ems.Muted) }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        textStyle = if (plateStyle)
            MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = 1.5.sp, color = Ems.Ink)
        else MaterialTheme.typography.bodyLarge.copy(color = Ems.Ink),
        keyboardOptions = KeyboardOptions(
            capitalization = if (plateStyle) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
            imeAction = ImeAction.Search,
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Ems.Blue,
        ),
    )
}

/** Blue gradient page header with title, subtitle and optional content (e.g. a search box). */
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
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Ems.HeroBrush)
    ) {
        // decorative ring
        Box(
            Modifier
                .padding(start = 250.dp, top = 10.dp)
                .size(220.dp)
                .border(34.dp, Color(0x10FFFFFF), CircleShape)
        )
        Column(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0x26FFFFFF))
                        .then(if (onBack != null) Modifier.clickable(onClick = onBack) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (onBack != null) Icons.AutoMirrored.Rounded.ArrowBack else icon, if (onBack != null) "Back" else null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Text(subtitle, color = Color(0xFFC4D6FF), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

/* ---------------- vehicle bits ---------------- */

@Composable
fun PlateChip(text: String, large: Boolean = false, masked: Boolean = false) {
    val shape = RoundedCornerShape(if (large) 12.dp else 8.dp)
    Row(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEEF2F7))))
            .border(if (large) 3.dp else 2.dp, Color(0xFF1B2537), shape)
            .padding(start = if (large) 8.dp else 5.dp, end = if (large) 16.dp else 10.dp, top = if (large) 7.dp else 4.dp, bottom = if (large) 7.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(4.dp)).background(Ems.Green).padding(horizontal = 4.dp, vertical = 2.dp)
        ) { Text("PK", color = Color.White, fontSize = if (large) 11.sp else 9.sp, fontWeight = FontWeight.ExtraBold) }
        Spacer(Modifier.width(if (large) 10.dp else 7.dp))
        Text(
            if (masked) "•••• ••••" else text.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (large) 22.sp else 14.sp,
            letterSpacing = if (large) 2.sp else 1.sp,
            color = if (masked) Ems.Muted else Color(0xFF0B1220),
            maxLines = 1,
        )
    }
}

data class StatusStyle(val color: Color, val soft: Color, val icon: ImageVector, val label: String, val note: String)

fun statusStyle(status: String, text: String = ""): StatusStyle = when (status) {
    "exempted" -> StatusStyle(Ems.Green, Ems.GreenSoft, Icons.Rounded.CheckCircle, text.ifBlank { "Fully Exempted" }, "No challan for this vehicle")
    "discounted" -> StatusStyle(Ems.Violet, Ems.VioletSoft, Icons.Rounded.Percent, text.ifBlank { "50% Discounted" }, "Only 50% challan applies")
    "pending" -> StatusStyle(Ems.Amber, Ems.AmberSoft, Icons.Rounded.HourglassTop, text.ifBlank { "Pending Approval" }, "Waiting for approval - normal rules apply")
    else -> StatusStyle(Ems.Muted, Color(0xFFEEF1F6), Icons.AutoMirrored.Rounded.HelpOutline, text.ifBlank { "No Concession" }, "Approved, but no concession selected")
}

@Composable
fun Pill(text: String, color: Color, background: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(background).padding(horizontal = 10.dp, vertical = 5.dp),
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
            Icon(icon, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(17.dp))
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
    Column(modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFE9EEF7)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFF8FA3C4), modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(14.dp))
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
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Ems.RedSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.WifiOff, null, tint = Ems.Red, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Ems.Ink2, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(14.dp))
            Button(onClick = onRetry, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Ems.Navy2)) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Try again")
            }
        }
    }
}

@Composable
fun LoadingBlock(text: String = "Loading…") {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Ems.Blue, strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(text, color = Ems.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun MessageBanner(text: String, color: Color, background: Color, icon: ImageVector, visible: Boolean = true) {
    AnimatedVisibility(visible) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(background).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Text(text, color = color, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
