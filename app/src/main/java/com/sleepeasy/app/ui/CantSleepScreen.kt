package com.sleepeasy.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val STEPS = listOf(
    "It's okay" to "Lying in bed frustrated teaches your brain that bed is for being awake. Let's gently break that.",
    "Get up" to "If you've been awake for roughly 20 minutes (a guess is fine, don't check the clock), get out of bed and go somewhere dim.",
    "Do something calm" to "A paper book under a low lamp, folding laundry, or the Shuffle. No news, social media or work.",
    "Return when sleepy" to "Heavy eyes, nodding head. Then go back to bed. Repeat as often as you need.",
    "Same wake time" to "Get up at your usual time even after a rough night. This is what resets your body clock.",
)

@Composable
fun CantSleepScreen(onBack: () -> Unit, open: (Page) -> Unit) {
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())) {
            BackBar("Can't sleep?", onBack)
            Column(Modifier.padding(horizontal = 24.dp)) {
                STEPS.forEachIndexed { i, (title, body) ->
                    Row(Modifier.padding(vertical = 10.dp)) {
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(C.AmberGlow),
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = C.Amber) }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = C.Text)
                            Spacer(Modifier.height(2.dp))
                            Text(body, style = MaterialTheme.typography.bodyMedium, color = C.TextDim)
                        }
                    }
                }
                SectionLabel("Try one now")
                SecondaryButton("Cognitive Shuffle", Modifier.fillMaxWidth(), Icons.Rounded.Shuffle) { open(Page.SHUFFLE) }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Breathe", Modifier.fillMaxWidth(), Icons.Rounded.Spa) { open(Page.BREATHE) }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Body scan", Modifier.fillMaxWidth(), Icons.Rounded.SelfImprovement) { open(Page.BODY_SCAN) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
