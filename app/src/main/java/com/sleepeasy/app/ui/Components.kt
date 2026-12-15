package com.sleepeasy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepeasy.app.audio.Session

@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) ->
            val on = value == selected
            OutlinedButton(
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (on) Night.Red else Night.RedFaint),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (on) Night.RedFaint else Night.Black,
                    contentColor = if (on) Night.Red else Night.RedDim,
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 8.dp),
            ) { Text(label, fontSize = 13.sp, maxLines = 1) }
        }
    }
}

val TIMER_OPTIONS = listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m", 0 to "Off")

@Composable
fun TimerChooser() {
    val state by Session.state.collectAsState()
    Label("Fade out after")
    ChoiceRow(TIMER_OPTIONS, state.timerMinutes) { Session.setTimer(it) }
}

@Composable
fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Night.RedDim, fontSize = 15.sp, modifier = Modifier.weight(1f))
        SmallBtn("−", onMinus)
        Text(
            value, color = Night.Red, fontSize = 18.sp,
            modifier = Modifier.width(84.dp).padding(horizontal = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        SmallBtn("+", onPlus)
    }
}

@Composable
private fun SmallBtn(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Night.RedFaint),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Night.Surface, contentColor = Night.Red),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) { Text(text, fontSize = 20.sp) }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Night.Red, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Night.Black,
                checkedTrackColor = Night.Red,
                uncheckedThumbColor = Night.RedDim,
                uncheckedTrackColor = Night.Black,
                uncheckedBorderColor = Night.RedFaint,
                checkedBorderColor = Night.Red,
            ),
        )
    }
}

/** Shown on Home whenever anything is playing. */
@Composable
fun NowPlayingBar() {
    val state by Session.state.collectAsState()
    if (!state.isActive) return
    BigButton("■  Stop everything", "Something is playing") { Session.stopAll() }
}

@Composable
fun rememberStartSession(): (() -> Unit) -> Unit {
    val ctx = LocalContext.current
    return { mutate ->
        mutate()
        com.sleepeasy.app.audio.SleepService.ensureRunning(ctx)
    }
}
