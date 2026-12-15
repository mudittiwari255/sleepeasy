package com.sleepeasy.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.data.Store

@Composable
fun OnboardingScreen(store: Store, onDone: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var wake by remember { mutableIntStateOf(store.wakeAt) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        store.onboarded = true; onDone()
    }
    fun finish() {
        store.wakeAt = wake
        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { store.onboarded = true; onDone() }
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Box(Modifier.fillMaxWidth().height(460.dp).background(Brush.verticalGradient(listOf(C.AmberGlow.copy(alpha = 0.6f), C.Bg))))
        StarField(Modifier.height(460.dp))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        ) {
            AnimatedContent(step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "ob", modifier = Modifier.weight(1f)) { s ->
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(48.dp))
                    when (s) {
                        0 -> {
                            IconBadge(Icons.Rounded.Bedtime, size = 64.dp, active = true)
                            Spacer(Modifier.height(28.dp))
                            Text("Welcome to SleepEasy", style = MaterialTheme.typography.displaySmall, color = C.Text)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Simple, proven tools to quiet your mind and fall asleep. No accounts, no ads, nothing leaves your phone.",
                                style = MaterialTheme.typography.bodyLarge, color = C.TextDim,
                            )
                            Spacer(Modifier.height(32.dp))
                            Feature(Icons.Rounded.GraphicEq, "Calming sounds", "Rain, ocean, fire, brown noise and more")
                            Feature(Icons.Rounded.Shuffle, "Cognitive Shuffle", "A gentle voice that stops racing thoughts")
                            Feature(Icons.Rounded.Spa, "Breathing & body scan", "Slow your body down, eyes closed")
                        }
                        1 -> {
                            Text("When do you want to wake up?", style = MaterialTheme.typography.displaySmall, color = C.Text)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Getting up at the same time every day, even weekends, is the single best thing you can do for your sleep.",
                                style = MaterialTheme.typography.bodyLarge, color = C.TextDim,
                            )
                            Spacer(Modifier.height(28.dp))
                            NightCard {
                                SettingRow(null, "Wake up at", "Tap the time to change it") { TimeChip(wake) { wake = it } }
                            }
                        }
                        else -> {
                            Text("Pick a voice", style = MaterialTheme.typography.displaySmall, color = C.Text)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "It guides the Shuffle, Body scan and breathing. You can change it later in Settings.",
                                style = MaterialTheme.typography.bodyLarge, color = C.TextDim,
                            )
                            Spacer(Modifier.height(28.dp))
                            VoicePicker(store)
                            Spacer(Modifier.height(20.dp))
                            Text(
                                "Next, we'll ask to show notifications. That lets sounds keep playing with the screen off and lets you stop them from the lock screen.",
                                style = MaterialTheme.typography.bodySmall, color = C.TextFaint,
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(3) { i ->
                    Box(
                        Modifier.padding(4.dp).size(if (i == step) 22.dp else 8.dp, 8.dp).clip(CircleShape)
                            .background(if (i == step) C.Amber else C.Line)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(if (step < 2) "Continue" else "Start sleeping better", Modifier.fillMaxWidth()) {
                if (step < 2) step++ else finish()
            }
            if (step > 0) {
                TextButton(onClick = { step-- }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Back", color = C.TextDim)
                }
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, sub: String) {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = C.Text)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = C.TextDim)
        }
    }
}
