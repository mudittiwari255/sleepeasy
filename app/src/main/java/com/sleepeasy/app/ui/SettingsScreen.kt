package com.sleepeasy.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.ClipPlayer
import com.sleepeasy.app.audio.VoiceId
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.data.fmt
import com.sleepeasy.app.routine.Reminders
import kotlinx.coroutines.launch

fun openClockAlarm(ctx: android.content.Context, minutes: Int) {
    val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, minutes / 60)
        putExtra(AlarmClock.EXTRA_MINUTES, minutes % 60)
        putExtra(AlarmClock.EXTRA_MESSAGE, "Good morning. Same time every day.")
        putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, arrayListOf(1, 2, 3, 4, 5, 6, 7))
        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
    }
    try { ctx.startActivity(i) } catch (_: ActivityNotFoundException) {
        Toast.makeText(ctx, "No alarm app found", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun VoicePicker(store: Store) {
    val ctx = LocalContext.current
    val clips = remember { ClipPlayer(ctx) }
    val scope = rememberCoroutineScope()
    var voice by remember { mutableStateOf(store.voiceId) }
    DisposableEffect(Unit) { onDispose { clips.stop() } }
    Pills(VoiceId.entries.map { it to it.label }, voice, {
        voice = it; store.voiceId = it
        scope.launch { clips.play(it, "b01") }
    })
    Spacer(Modifier.height(8.dp))
    SecondaryButton("Preview voice", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
        scope.launch { clips.play(voice, "b03") }
    }
}

@Composable
fun SettingsScreen(store: Store, onDimChanged: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var wake by remember { mutableIntStateOf(store.wakeAt) }
    var windOn by remember { mutableStateOf(store.windDownOn) }
    var windAt by remember { mutableIntStateOf(store.windDownAt) }
    var dim by remember { mutableStateOf(store.dimScreen) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) Toast.makeText(ctx, "Turn on notifications for SleepEasy in system settings to get reminders", Toast.LENGTH_LONG).show()
    }
    fun setWind(on: Boolean, at: Int) {
        windOn = on; windAt = at; store.windDownOn = on; store.windDownAt = at; Reminders.schedule(ctx)
    }

    Column(Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        PageTitle("Settings")

        SectionLabel("Routine")
        NightCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
            SettingRow(Icons.Rounded.WbSunny, "Wake-up time", "Same time every day, weekends too") {
                TimeChip(wake) { wake = it; store.wakeAt = it }
            }
            HorizontalDivider(color = C.Line)
            SettingRow(Icons.Rounded.Alarm, "Set daily alarm", "Adds it to your Clock app", onClick = { openClockAlarm(ctx, wake) })
            HorizontalDivider(color = C.Line)
            SettingRow(Icons.Rounded.Notifications, "Wind-down reminder", "A nudge to dim lights and put screens away") {
                NightSwitch(windOn) { on ->
                    if (on && Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
                    setWind(on, windAt)
                }
            }
            if (windOn) {
                SettingRow(null, "Remind me at") { TimeChip(windAt) { setWind(true, it) } }
            }
        }

        SectionLabel("Voice")
        NightCard {
            SettingRow(Icons.Rounded.RecordVoiceOver, "Guide voice", "Used for Shuffle, Body scan and breathing cues")
            Spacer(Modifier.height(6.dp))
            VoicePicker(store)
        }

        SectionLabel("Display")
        NightCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
            SettingRow(Icons.Rounded.DarkMode, "Extra dim", "Lowers brightness inside the app") {
                NightSwitch(dim) { dim = it; store.dimScreen = it; onDimChanged(it) }
            }
        }

        SectionLabel("Tip")
        NightCard {
            SettingRow(Icons.Rounded.TouchApp, "Start without opening the app", null)
            Text(
                "Pull down your quick settings, tap the pencil (edit) and drag the “Sleep” tile in. One tap starts your mix.",
                style = MaterialTheme.typography.bodySmall, color = C.TextDim,
            )
        }

        SectionLabel("About")
        Text(
            "SleepEasy has no clock on screen and no sleep scores on purpose. Watching numbers at night keeps you awake. " +
                "Everything stays on your phone. If insomnia lasts more than a few weeks, talk to a doctor about CBT-I.",
            style = MaterialTheme.typography.bodySmall, color = C.TextFaint,
        )
        Spacer(Modifier.height(32.dp))
    }
}
