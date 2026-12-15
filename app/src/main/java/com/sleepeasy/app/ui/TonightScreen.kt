package com.sleepeasy.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.SleepService
import com.sleepeasy.app.audio.Sound
import com.sleepeasy.app.data.Store
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TonightScreen(store: Store, open: (Page) -> Unit, goSounds: () -> Unit, goJournal: () -> Unit) {
    val ctx = LocalContext.current
    val s by Session.state.collectAsState()
    val hour = remember { LocalTime.now().hour }
    val morning = hour in 5..11
    val loggedToday = remember { store.diary().any { it.date == LocalDate.now().toString() } }
    val mix = store.mix
    val mixText = Sound.entries.filter { (mix[it] ?: 0f) > 0.001f }.joinToString(" + ") { it.label }.ifEmpty { "Brown noise" }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Rest well"
    }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        // Hero
        Box(Modifier.fillMaxWidth().height(420.dp)) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(C.AmberGlow.copy(alpha = 0.55f), C.Bg))
                )
            )
            StarField(Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(28.dp))
                Text(greeting, style = MaterialTheme.typography.displaySmall, color = C.Text)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.isActive) "Close your eyes. Everything is playing." else "One tap, then put the phone down.",
                    style = MaterialTheme.typography.bodyMedium, color = C.TextDim, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
                SleepOrb(active = s.isActive) {
                    if (s.isActive) Session.stopAll()
                    else {
                        Session.startSleep(store.mix, store.timerMinutes)
                        SleepService.ensureRunning(ctx)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "$mixText · ${if (store.timerMinutes > 0) "fades in ${store.timerMinutes} min" else "no timer"}",
                    style = MaterialTheme.typography.bodySmall, color = C.TextDim, textAlign = TextAlign.Center,
                    modifier = Modifier.clickable(onClick = goSounds).padding(8.dp),
                )
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            if (morning && !loggedToday) {
                NightCard(onClick = goJournal, highlighted = true, modifier = Modifier.padding(bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.WbSunny)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("How did you sleep?", style = MaterialTheme.typography.titleMedium, color = C.Text)
                            Text("3 quick questions · 20 seconds", style = MaterialTheme.typography.bodySmall, color = C.TextDim)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = C.Amber)
                    }
                }
            }

            SectionLabel("Quiet your mind")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolCard(Icons.Rounded.Spa, "Breathe", "2–5 min", Modifier.weight(1f)) { open(Page.BREATHE) }
                ToolCard(Icons.Rounded.Shuffle, "Shuffle", "Racing mind", Modifier.weight(1f)) { open(Page.SHUFFLE) }
                ToolCard(Icons.Rounded.SelfImprovement, "Body scan", "8 min", Modifier.weight(1f)) { open(Page.BODY_SCAN) }
            }

            Spacer(Modifier.height(12.dp))
            NightCard(onClick = { open(Page.CANT_SLEEP) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.NightsStay)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Can't sleep?", style = MaterialTheme.typography.titleMedium, color = C.Text)
                        Text("What to do when you've been lying awake", style = MaterialTheme.typography.bodySmall, color = C.TextDim)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = C.TextFaint)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToolCard(icon: ImageVector, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    NightCard(modifier = modifier, onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        IconBadge(icon, size = 40.dp)
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = C.Text, maxLines = 1)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = C.TextDim, maxLines = 1)
    }
}

/** The big breathing "start sleep" button. */
@Composable
private fun SleepOrb(active: Boolean, onClick: () -> Unit) {
    val t by rememberInfiniteTransition(label = "orb").animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "o",
    )
    Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2
            val glow = if (active) 0.95f + 0.05f * t else 0.85f + 0.08f * t
            drawCircle(
                Brush.radialGradient(listOf(C.Amber.copy(alpha = 0.28f), C.Amber.copy(alpha = 0f)), radius = r),
                radius = r * glow,
            )
            drawCircle(C.AmberGlow, radius = r * 0.72f)
        }
        Box(
            Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(if (active) C.SurfaceHi else C.Amber)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null,
                    tint = if (active) C.Amber else C.Bg, modifier = Modifier.size(44.dp),
                )
                Text(
                    if (active) "Stop" else "Start sleep",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) C.Amber else C.Bg,
                )
            }
        }
    }
}
