package com.sleepeasy.app.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.ClipPlayer
import com.sleepeasy.app.data.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Phase(val name: String, val cue: String, val sec: Int, val target: Float)
private data class Pattern(val label: String, val about: String, val rounds: Int, val phases: List<Phase>)

private val IN = { s: Int -> Phase("Breathe in", "cue_in", s, 1f) }
private val HOLD_FULL = { s: Int -> Phase("Hold", "cue_hold", s, 1f) }
private val OUT = { s: Int -> Phase("Breathe out", "cue_out", s, 0.3f) }
private val HOLD_EMPTY = { s: Int -> Phase("Hold", "cue_hold", s, 0.3f) }

private val PATTERNS = listOf(
    Pattern("Relax · 4-7-8", "In through the nose for 4, hold for 7, slowly out through the mouth for 8.", 4,
        listOf(IN(4), HOLD_FULL(7), OUT(8))),
    Pattern("Slow · 4-6", "Longer breaths out slow your heart rate. Easy to keep going.", 20,
        listOf(IN(4), OUT(6))),
    Pattern("Box · 4-4-4-4", "Equal sides. Steadying when you feel anxious.", 8,
        listOf(IN(4), HOLD_FULL(4), OUT(4), HOLD_EMPTY(4))),
)

@Composable
fun BreathingScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    val view = LocalView.current
    val clips = remember { ClipPlayer(ctx) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    var cues by remember { mutableStateOf(store.breathCues) }
    val scale = remember { Animatable(0.45f) }
    val p = PATTERNS[idx]

    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false; clips.stop() }
    }

    LaunchedEffect(running, idx) {
        if (!running) {
            phase = ""
            scale.animateTo(0.45f, tween(900))
            return@LaunchedEffect
        }
        finished = false
        for (r in 1..p.rounds) {
            round = r
            for (ph in p.phases) {
                phase = ph.name
                tick(ctx)
                if (cues) launch { clips.play(store.voiceId, ph.cue, 0.7f) }
                val anim = launch { scale.animateTo(ph.target, tween(ph.sec * 1000, easing = FastOutSlowInEasing)) }
                for (sec in ph.sec downTo 1) { count = sec; delay(1000) }
                anim.join()
            }
        }
        running = false
        finished = true
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())) {
            BackBar("Breathe", onBack)
            Column(Modifier.padding(horizontal = 24.dp)) {
                Pills(PATTERNS.indices.map { it to PATTERNS[it].label.substringBefore(" ·") }, idx, {
                    running = false; idx = it
                })
                Spacer(Modifier.height(10.dp))
                Text(p.about, style = MaterialTheme.typography.bodyMedium, color = C.TextDim)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { running = !running },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(300.dp)) {
                    val maxR = size.minDimension / 2
                    val r = maxR * scale.value
                    drawCircle(C.Line, radius = maxR, style = Stroke(width = 2f))
                    drawCircle(
                        Brush.radialGradient(listOf(C.Amber.copy(alpha = 0.55f), C.AmberGlow.copy(alpha = 0.6f)), radius = r.coerceAtLeast(1f)),
                        radius = r,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when {
                            running -> phase
                            finished -> "Well done"
                            else -> "Tap to\nbegin"
                        },
                        style = MaterialTheme.typography.headlineSmall, color = C.Text, textAlign = TextAlign.Center,
                    )
                    if (running) Text("$count", style = MaterialTheme.typography.titleLarge, color = C.TextDim)
                }
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    if (running) "Round $round of ${p.rounds} · tap the circle to stop"
                    else "${p.rounds} rounds. A soft buzz and voice mark each change, so you can close your eyes.",
                    style = MaterialTheme.typography.bodySmall, color = C.TextFaint,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                NightCard {
                    SettingRow(null, "Voice cues", "“Breathe in… hold… breathe out”") {
                        NightSwitch(cues) { cues = it; store.breathCues = it }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun tick(ctx: Context) {
    val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    try { vib?.vibrate(VibrationEffect.createOneShot(25, 60)) } catch (_: Exception) {}
}
