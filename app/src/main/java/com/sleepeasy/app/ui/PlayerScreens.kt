package com.sleepeasy.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.SleepService
import com.sleepeasy.app.audio.Voice
import com.sleepeasy.app.data.Store

/** Shared layout for the voice-guided players. */
@Composable
private fun VoicePlayer(
    store: Store,
    title: String,
    blurb: String,
    voice: Voice,
    onBack: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val ctx = LocalContext.current
    val s by Session.state.collectAsState()
    val on = s.voice == voice
    var timer by remember { mutableIntStateOf(store.timerMinutes) }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Box(Modifier.fillMaxWidth().height(380.dp).background(Brush.verticalGradient(listOf(C.AmberGlow.copy(alpha = 0.4f), C.Bg))))
        StarField(Modifier.height(380.dp), seed = title.length)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
        ) {
            BackBar(title, onBack)
            Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                BreathingGlow(active = on)
                Spacer(Modifier.height(20.dp))
                Text(
                    if (on) "Playing. Close your eyes." else blurb,
                    style = MaterialTheme.typography.bodyLarge, color = C.TextDim, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                if (on) {
                    SecondaryButton("Stop", Modifier.fillMaxWidth(), Icons.Rounded.Stop) { Session.setVoice(Voice.NONE) }
                } else {
                    PrimaryButton("Start", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
                        Session.setTimer(timer)
                        Session.setVoice(voice)
                        SleepService.ensureRunning(ctx)
                    }
                }
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                extra()
                SectionLabel("Fade out after")
                Pills(TIMER_OPTIONS, timer, { timer = it; store.timerMinutes = it; Session.setTimer(it) })
                Spacer(Modifier.height(12.dp))
                Text(
                    "Keeps playing with the screen off. Add a sound from the Sounds tab underneath if you like.",
                    style = MaterialTheme.typography.bodySmall, color = C.TextFaint,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun BreathingGlow(active: Boolean) {
    val t by rememberInfiniteTransition(label = "g").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "t",
    )
    Canvas(Modifier.size(180.dp)) {
        val r = size.minDimension / 2
        val k = if (active) 0.6f + 0.4f * t else 0.62f
        drawCircle(Brush.radialGradient(listOf(C.Amber.copy(alpha = 0.35f), C.Amber.copy(alpha = 0f)), radius = r), radius = r)
        drawCircle(C.Amber.copy(alpha = 0.85f), radius = r * 0.42f * k + r * 0.12f)
    }
}

@Composable
fun ShuffleScreen(store: Store, onBack: () -> Unit) {
    val s by Session.state.collectAsState()
    VoicePlayer(
        store, "Cognitive Shuffle",
        "A calm voice says random, unrelated words. Picture each one in detail. It keeps your mind busy in a way that feels like drifting off, with no room left for worry.",
        Voice.SHUFFLE, onBack,
    ) {
        SectionLabel("Pace")
        Pills(listOf(6 to "Faster", 9 to "Normal", 13 to "Slow", 18 to "Slowest"), s.shuffleIntervalSec, { Session.setShuffleInterval(it) })
    }
}

@Composable
fun BodyScanScreen(store: Store, onBack: () -> Unit) {
    VoicePlayer(
        store, "Body scan",
        "About 8 minutes. A calm voice guides you to tense and release each part of your body, from your toes to your face, until everything feels heavy and warm.",
        Voice.BODY_SCAN, onBack,
    )
}
