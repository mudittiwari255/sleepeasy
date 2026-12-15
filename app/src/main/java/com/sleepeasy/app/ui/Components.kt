package com.sleepeasy.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.data.fmt
import kotlin.math.sin
import kotlin.random.Random

/** Top bar for full-screen sub pages. */
@Composable
fun BackBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = C.TextDim)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.Text)
    }
}

@Composable
fun PageTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(top = 20.dp, bottom = 16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = C.Text)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = C.TextDim)
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.titleSmall,
        color = C.TextFaint,
        modifier = modifier.padding(top = 24.dp, bottom = 10.dp),
    )
}

@Composable
fun NightCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    var m = modifier
        .clip(shape)
        .background(if (highlighted) C.AmberGlow else C.Surface)
        .border(1.dp, if (highlighted) C.AmberDeep.copy(alpha = 0.6f) else C.Line, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(contentPadding), content = content)
}

@Composable
fun IconBadge(icon: ImageVector, size: Dp = 44.dp, active: Boolean = false) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) C.Amber else C.AmberGlow),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) C.Bg else C.Amber, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = C.Amber, contentColor = C.Bg),
        contentPadding = PaddingValues(horizontal = 28.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, C.Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = C.Surface, contentColor = C.Text),
        contentPadding = PaddingValues(horizontal = 22.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), tint = C.Amber)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Segmented pill selector. */
@Composable
fun <T> Pills(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(C.Surface)
            .border(1.dp, C.Line, RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (on) C.Amber else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) C.Bg else C.TextDim,
                    maxLines = 1,
                )
            }
        }
    }
}

val TIMER_OPTIONS = listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 0 to "Off")

@Composable
fun SettingRow(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    var m = Modifier.fillMaxWidth()
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, tint = C.Amber, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = C.Text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = C.TextDim)
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun NightSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = C.Bg,
            checkedTrackColor = C.Amber,
            checkedBorderColor = C.Amber,
            uncheckedThumbColor = C.TextFaint,
            uncheckedTrackColor = C.Surface,
            uncheckedBorderColor = C.Line,
        ),
    )
}

@Composable
fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = C.TextDim, modifier = Modifier.weight(1f))
        RoundIcon(Icons.Rounded.Remove, "Less", onMinus)
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = C.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(92.dp),
        )
        RoundIcon(Icons.Rounded.Add, "More", onPlus)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = C.SurfaceHi,
        border = BorderStroke(1.dp, C.Line),
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, desc, tint = C.Amber, modifier = Modifier.size(20.dp)) }
    }
}

/** Tappable time value that opens a clock-face picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeChip(minutes: Int, onPicked: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        color = C.AmberGlow,
    ) {
        Text(
            minutes.fmt(),
            style = MaterialTheme.typography.titleMedium,
            color = C.Amber,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
    if (open) {
        val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = C.Surface,
            confirmButton = {
                TextButton(onClick = { onPicked(state.hour * 60 + state.minute); open = false }) {
                    Text("Done", color = C.Amber)
                }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel", color = C.TextDim) } },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = C.SurfaceHi,
                        selectorColor = C.Amber,
                        clockDialSelectedContentColor = C.Bg,
                        clockDialUnselectedContentColor = C.TextDim,
                        periodSelectorBorderColor = C.Line,
                        periodSelectorSelectedContainerColor = C.AmberGlow,
                        periodSelectorSelectedContentColor = C.Amber,
                        periodSelectorUnselectedContentColor = C.TextDim,
                        timeSelectorSelectedContainerColor = C.AmberGlow,
                        timeSelectorSelectedContentColor = C.Amber,
                        timeSelectorUnselectedContainerColor = C.SurfaceHi,
                        timeSelectorUnselectedContentColor = C.TextDim,
                    ),
                )
            },
        )
    }
}

/** Slowly twinkling stars. Purely decorative. */
@Composable
fun StarField(modifier: Modifier = Modifier, count: Int = 46, seed: Int = 7) {
    val stars = remember(count, seed) {
        val r = Random(seed)
        List(count) { Triple(Offset(r.nextFloat(), r.nextFloat()), r.nextFloat() * 1.6f + 0.6f, r.nextFloat() * 6.28f) }
    }
    val t by rememberInfiniteTransition(label = "stars").animateFloat(
        initialValue = 0f, targetValue = 6.28f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Canvas(modifier.fillMaxSize()) {
        stars.forEach { (pos, r, phase) ->
            val a = 0.25f + 0.35f * (0.5f + 0.5f * sin(t + phase))
            drawCircle(C.Text.copy(alpha = a), radius = r.dp.toPx() / 2, center = Offset(pos.x * size.width, pos.y * size.height))
        }
    }
}
