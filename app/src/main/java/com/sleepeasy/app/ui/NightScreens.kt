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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepeasy.app.Dest
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.Sound
import com.sleepeasy.app.audio.Voice
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- Home

@Composable
fun HomeScreen(go: (Dest) -> Unit) {
    Screen("SleepEasy", onBack = null) {
        NowPlayingBar()
        Body("Pick one. Close your eyes. Let the phone do the work.")
        Spacer(Modifier.height(12.dp))
        BigButton("Cognitive Shuffle", "Random calm words to picture. Stops racing thoughts.") { go(Dest.SHUFFLE) }
        BigButton("Breathe", "4-7-8 and slow breathing with a soft circle") { go(Dest.BREATHING) }
        BigButton("Body scan", "Guided muscle relaxation, voice only") { go(Dest.BODY_SCAN) }
        BigButton("Sounds", "Brown noise, rain, ocean, fan. Mix and fade out.") { go(Dest.SOUNDS) }
        BigButton("Brain dump", "Get worries out of your head and onto the page") { go(Dest.BRAIN_DUMP) }
        Spacer(Modifier.height(10.dp))
        BigButton("Can't sleep?", "Awake for a while? Tap here.") { go(Dest.CANT_SLEEP) }
        Spacer(Modifier.height(10.dp))
        BigButton("Morning diary", "30 seconds. Builds your sleep window.") { go(Dest.DIARY) }
        BigButton("Routine & settings", "Wake alarm, wind-down reminder, screen dimming") { go(Dest.ROUTINE) }
    }
}

// ---------------------------------------------------------------- Shuffle

@Composable
fun ShuffleScreen(onBack: () -> Unit) {
    val state by Session.state.collectAsState()
    val start = rememberStartSession()
    val on = state.voice == Voice.SHUFFLE
    Screen("Cognitive Shuffle", onBack) {
        Body(
            "A slow voice says random, unrelated words. For each one, picture it in detail: " +
                "its colour, its shape, where it sits. Don't connect the words. " +
                "This keeps your mind busy in a way that feels like drifting off, " +
                "and leaves no room for worry."
        )
        Label("Pace")
        ChoiceRow(listOf(5 to "Faster", 8 to "Normal", 12 to "Slow", 16 to "Very slow"), state.shuffleIntervalSec) {
            Session.setShuffleInterval(it)
        }
        TimerChooser()
        Spacer(Modifier.height(20.dp))
        if (on) {
            BigButton("■  Stop", "Playing. Close your eyes.") { Session.setVoice(Voice.NONE) }
        } else {
            BigButton("▶  Start", "Then put the phone face down") { start { Session.setVoice(Voice.SHUFFLE) } }
        }
        Spacer(Modifier.height(8.dp))
        Body("Tip: add brown noise in Sounds underneath the voice. Both keep playing with the screen off.")
    }
}

// ---------------------------------------------------------------- Body scan

@Composable
fun BodyScanScreen(onBack: () -> Unit) {
    val state by Session.state.collectAsState()
    val start = rememberStartSession()
    val on = state.voice == Voice.BODY_SCAN
    Screen("Body scan", onBack) {
        Body(
            "A calm voice guides you to tense and release each part of your body, from your toes " +
                "to your face. It takes about 8 minutes. Releasing physical tension lowers your " +
                "heart rate and tells your body it is safe to sleep."
        )
        TimerChooser()
        Spacer(Modifier.height(20.dp))
        if (on) {
            BigButton("■  Stop", "Playing. Just follow the voice.") { Session.setVoice(Voice.NONE) }
        } else {
            BigButton("▶  Start", "Lie down first") { start { Session.setVoice(Voice.BODY_SCAN) } }
        }
    }
}

// ---------------------------------------------------------------- Sounds

@Composable
fun SoundsScreen(onBack: () -> Unit) {
    val state by Session.state.collectAsState()
    val start = rememberStartSession()
    Screen("Sounds", onBack) {
        Body("Slide up any sounds you like. Mix as many as you want. Brown noise is the deepest and most popular for sleep.")
        Sound.entries.forEach { s ->
            Label(s.label)
            Slider(
                value = state.volumes[s] ?: 0f,
                onValueChange = { v -> start { Session.setVolume(s, v) } },
                colors = SliderDefaults.colors(
                    thumbColor = Night.Red,
                    activeTrackColor = Night.RedDim,
                    inactiveTrackColor = Night.RedFaint,
                ),
            )
        }
        TimerChooser()
        Spacer(Modifier.height(16.dp))
        if (state.isActive) BigButton("■  Stop everything") { Session.stopAll() }
    }
}

// ---------------------------------------------------------------- Breathing

private data class Phase(val name: String, val sec: Int, val target: Float)
private data class Pattern(val label: String, val phases: List<Phase>, val about: String)

private val PATTERNS = listOf(
    Pattern(
        "4-7-8",
        listOf(Phase("Breathe in", 4, 1f), Phase("Hold", 7, 1f), Phase("Breathe out", 8, 0.35f)),
        "In through the nose for 4, hold for 7, out through the mouth for 8. Start with 4 rounds.",
    ),
    Pattern(
        "4-6 slow",
        listOf(Phase("Breathe in", 4, 1f), Phase("Breathe out", 6, 0.35f)),
        "Longer out-breaths slow your heart. Easy to keep going for as long as you like.",
    ),
    Pattern(
        "Box",
        listOf(Phase("Breathe in", 4, 1f), Phase("Hold", 4, 1f), Phase("Breathe out", 4, 0.35f), Phase("Hold", 4, 0.35f)),
        "Equal 4-second sides. Steadying when you feel anxious.",
    ),
)

@Composable
fun BreathingScreen(onBack: () -> Unit) {
    var patternIdx by rememberSaveable { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var phaseName by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(0.35f) }
    val ctx = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pattern = PATTERNS[patternIdx]

    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(running, patternIdx) {
        if (!running) {
            phaseName = ""
            scale.animateTo(0.35f, tween(800))
            return@LaunchedEffect
        }
        while (true) {
            for (ph in pattern.phases) {
                phaseName = ph.name
                tick(ctx)
                val anim = launch { scale.animateTo(ph.target, tween(ph.sec * 1000, easing = FastOutSlowInEasing)) }
                for (s in ph.sec downTo 1) {
                    count = s
                    kotlinx.coroutines.delay(1000)
                }
                anim.join()
            }
        }
    }

    Screen("Breathe", onBack) {
        ChoiceRow(PATTERNS.indices.map { it to PATTERNS[it].label }, patternIdx) {
            patternIdx = it
        }
        Spacer(Modifier.height(8.dp))
        Body(pattern.about)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(280.dp)) {
                val maxR = size.minDimension / 2
                drawCircle(Night.RedFaint, radius = maxR, style = Stroke(width = 2f))
                drawCircle(Night.RedFaint, radius = maxR * scale.value)
                drawCircle(Night.RedDim, radius = maxR * scale.value, style = Stroke(width = 3f))
            }
            if (running) {
                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(phaseName, color = Night.Red, fontSize = 22.sp)
                    Text("$count", color = Night.RedDim, fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (running) {
            BigButton("■  Stop") { running = false }
        } else {
            BigButton("▶  Start", "A soft buzz marks each change, so you can close your eyes") {
                scope.launch { running = true }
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
    vib?.vibrate(VibrationEffect.createOneShot(25, 60))
}

// ---------------------------------------------------------------- Can't sleep

@Composable
fun CantSleepScreen(onBack: () -> Unit, go: (Dest) -> Unit) {
    Screen("Can't sleep?", onBack) {
        Body("That's okay. Lying in bed frustrated teaches your brain that bed is for being awake. Let's break that.")
        Label("1. Get up")
        Body("If you've been awake about 20 minutes (a guess is fine, don't check the clock), get out of bed. Go somewhere dim and comfortable.")
        Label("2. Do something calm and boring")
        Body("Read a paper book under a low lamp. Fold laundry. Listen to the shuffle. No news, no social media, no work.")
        Label("3. Go back only when sleepy")
        Body("Heavy eyes, head nodding. Not just tired. Then return to bed. Repeat as many times as needed.")
        Label("4. Get up at the same time anyway")
        Body("Even after a bad night. This is what resets your body clock over the next few weeks.")
        Spacer(Modifier.height(16.dp))
        BigButton("Start Cognitive Shuffle") { go(Dest.SHUFFLE) }
        BigButton("Breathe for a few minutes") { go(Dest.BREATHING) }
        BigButton("Brain dump what's on your mind") { go(Dest.BRAIN_DUMP) }
    }
}
