package com.sleepeasy.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.SleepService
import com.sleepeasy.app.audio.Sound
import com.sleepeasy.app.data.Store

val Sound.icon: ImageVector
    get() = when (this) {
        Sound.BROWN -> Icons.Rounded.GraphicEq
        Sound.PINK -> Icons.Rounded.BlurOn
        Sound.WHITE -> Icons.Rounded.Grain
        Sound.RAIN -> Icons.Rounded.WaterDrop
        Sound.OCEAN -> Icons.Rounded.Waves
        Sound.FAN -> Icons.Rounded.Cyclone
        Sound.FIRE -> Icons.Rounded.LocalFireDepartment
        Sound.WIND -> Icons.Rounded.Air
    }

val Sound.hint: String
    get() = when (this) {
        Sound.BROWN -> "Deep, soft rumble"
        Sound.PINK -> "Balanced, gentle"
        Sound.WHITE -> "Bright, masks noise"
        Sound.RAIN -> "Steady rainfall"
        Sound.OCEAN -> "Slow rolling waves"
        Sound.FAN -> "Steady hum"
        Sound.FIRE -> "Crackling logs"
        Sound.WIND -> "Gusts through trees"
    }

@Composable
fun SoundsScreen(store: Store) {
    val ctx = LocalContext.current
    val s by Session.state.collectAsState()
    var timer by remember { mutableIntStateOf(store.timerMinutes) }
    val vols = s.volumes

    fun set(sound: Sound, v: Float) {
        val next = vols + (sound to v)
        val playing = next.values.any { it > 0.001f }
        if (playing) store.mix = next // remembered for "Start sleep"
        Session.setVolume(sound, v)
        if (playing) SleepService.ensureRunning(ctx)
    }

    Column(
        Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)
    ) {
        PageTitle("Sounds", "Tap to play, mix as many as you like. “Start sleep” plays your last mix.")
        Sound.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                row.forEach { snd ->
                    SoundTile(snd, vols[snd] ?: 0f, Modifier.weight(1f)) { set(snd, it) }
                }
            }
        }
        SectionLabel("Fade out after")
        Pills(TIMER_OPTIONS, timer, {
            timer = it
            store.timerMinutes = it
            Session.setTimer(it)
        })
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SoundTile(sound: Sound, volume: Float, modifier: Modifier, onVolume: (Float) -> Unit) {
    val on = volume > 0.001f
    val bg by animateColorAsState(if (on) C.AmberGlow else C.Surface, label = "bg")
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (on) C.AmberDeep.copy(alpha = 0.7f) else C.Line, shape)
            .clickable { onVolume(if (on) 0f else 0.5f) }
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (on) 4.dp else 16.dp)
    ) {
        IconBadge(sound.icon, size = 40.dp, active = on)
        Spacer(Modifier.height(12.dp))
        Text(sound.label, style = MaterialTheme.typography.titleMedium, color = C.Text, maxLines = 1)
        Text(sound.hint, style = MaterialTheme.typography.bodySmall, color = C.TextDim, maxLines = 1)
        if (on) {
            Slider(
                value = volume,
                onValueChange = { onVolume(it.coerceAtLeast(0.02f)) },
                modifier = Modifier.fillMaxWidth().height(36.dp),
                colors = SliderDefaults.colors(
                    thumbColor = C.Amber,
                    activeTrackColor = C.Amber,
                    inactiveTrackColor = C.Line,
                ),
            )
        }
    }
}
