package com.sleepeasy.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepeasy.app.data.DiaryEntry
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.data.fmt
import com.sleepeasy.app.data.fmtDuration
import com.sleepeasy.app.data.suggestWindow
import com.sleepeasy.app.routine.Reminders
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        color = Night.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Night.RedFaint),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

private fun wrap(m: Int) = ((m % 1440) + 1440) % 1440

// ---------------------------------------------------------------- Brain dump

@Composable
fun BrainDumpScreen(store: Store, onBack: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var dumps by remember { mutableStateOf(store.dumps()) }
    var saved by remember { mutableStateOf(false) }

    Screen("Brain dump", onBack) {
        Body("Write down everything circling in your head: worries, to-dos, things to remember. Don't tidy it. Once it's written, your brain doesn't need to keep holding it.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; saved = false },
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
            placeholder = { Text("Call the bank. That thing I said at lunch. Buy milk…", color = Night.RedFaint) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Night.Red,
                unfocusedTextColor = Night.Red,
                focusedBorderColor = Night.RedDim,
                unfocusedBorderColor = Night.RedFaint,
                cursorColor = Night.Red,
                focusedContainerColor = Night.Black,
                unfocusedContainerColor = Night.Black,
            ),
        )
        Spacer(Modifier.height(8.dp))
        BigButton("Put it away", "Saved here. Pick it up tomorrow, not tonight.") {
            if (text.isNotBlank()) {
                store.addDump(text.trim())
                dumps = store.dumps()
                text = ""
                saved = true
            }
        }
        if (saved) Body("Done. It's out of your head now. Nothing more to do with it tonight.")

        if (dumps.isNotEmpty()) {
            Label("Earlier")
            dumps.forEachIndexed { i, d ->
                Card {
                    Text(d.date, color = Night.RedDim, fontSize = 12.sp)
                    Text(d.text, color = Night.Red, fontSize = 15.sp)
                    TextButton(onClick = { store.deleteDump(i); dumps = store.dumps() }) {
                        Text("Delete", color = Night.RedDim, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Diary

@Composable
fun DiaryScreen(store: Store, onBack: () -> Unit) {
    var entries by remember { mutableStateOf(store.diary()) }
    val today = LocalDate.now().toString()
    val last = entries.firstOrNull()
    var bed by remember { mutableIntStateOf(last?.bedAt ?: (23 * 60)) }
    var up by remember { mutableIntStateOf(last?.upAt ?: store.wakeAt) }
    var awake by remember { mutableIntStateOf(last?.awakeMin ?: 60) }
    val doneToday = entries.any { it.date == today }
    val window = suggestWindow(entries, store.wakeAt)

    Screen("Morning diary", onBack) {
        Body("Fill this in each morning. Rough guesses are fine. Never check the clock at night to get these numbers.")
        Card {
            Stepper("Got into bed", bed.fmt(), { bed = wrap(bed - 15) }, { bed = wrap(bed + 15) })
            Stepper("Got out of bed", up.fmt(), { up = wrap(up - 15) }, { up = wrap(up + 15) })
            Stepper("Total time awake in bed", awake.fmtDuration(),
                { awake = (awake - 10).coerceAtLeast(0) }, { awake = (awake + 10).coerceAtMost(720) })
            Body("Include time to fall asleep and any waking in the night.")
        }
        BigButton(if (doneToday) "Update today's entry" else "Save today") {
            store.saveDiary(DiaryEntry(today, bed, up, awake))
            entries = store.diary()
        }

        Label("Your sleep window")
        Card {
            if (window == null) {
                Body("Log at least 3 mornings and a suggested bedtime will appear here.")
            } else {
                Text("Bed at ${window.bedAt.fmt()}  →  up at ${store.wakeAt.fmt()}", color = Night.Red, fontSize = 20.sp)
                Spacer(Modifier.height(6.dp))
                Body(
                    "You've been sleeping about ${window.avgSleepMin.fmtDuration()} a night, " +
                        "${(window.avgEfficiency * 100).roundToInt()}% of your time in bed. " +
                        "Spending only ${window.lengthMin.fmtDuration()} in bed builds stronger sleep pressure, " +
                        "so you fall asleep faster and wake less. As your sleep gets more solid, this window grows."
                )
                Spacer(Modifier.height(6.dp))
                Body(
                    "This is the 'sleep restriction' part of CBT-I. The first week can feel tiring. " +
                        "Don't drive drowsy. Check with your doctor first if you have bipolar disorder, " +
                        "epilepsy, or a job where sleepiness is dangerous."
                )
            }
        }

        if (entries.isNotEmpty()) {
            Label("Last 7 mornings")
            entries.take(7).forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.date.substring(5), color = Night.RedDim, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(e.asleepMin.fmtDuration(), color = Night.Red, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${(e.efficiency * 100).roundToInt()}%", color = Night.RedDim, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { store.deleteDiary(e.date); entries = store.diary() }) {
                        Text("×", color = Night.RedDim)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Routine

@Composable
fun RoutineScreen(store: Store, onBack: () -> Unit, onDimChanged: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var wake by remember { mutableIntStateOf(store.wakeAt) }
    var windOn by remember { mutableStateOf(store.windDownOn) }
    var windAt by remember { mutableIntStateOf(store.windDownAt) }
    var dim by remember { mutableStateOf(store.dimScreen) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(ctx, "Reminders need notification permission", Toast.LENGTH_LONG).show()
    }

    fun setWind(on: Boolean, at: Int) {
        windOn = on; windAt = at
        store.windDownOn = on; store.windDownAt = at
        Reminders.schedule(ctx)
    }

    Screen("Routine & settings", onBack) {
        Label("Fixed wake-up time")
        Body("The same time every day, weekends too. This is the single strongest fix for your body clock.")
        Card {
            Stepper("Wake at", wake.fmt(),
                { wake = wrap(wake - 15); store.wakeAt = wake },
                { wake = wrap(wake + 15); store.wakeAt = wake })
        }
        BigButton("Set daily alarm in Clock app", "Opens your phone's alarm app, every day at ${wake.fmt()}") {
            val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, wake / 60)
                putExtra(AlarmClock.EXTRA_MINUTES, wake % 60)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Get up. Same time every day.")
                putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, arrayListOf(1, 2, 3, 4, 5, 6, 7))
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
            try { ctx.startActivity(i) } catch (_: ActivityNotFoundException) {
                Toast.makeText(ctx, "No alarm app found", Toast.LENGTH_LONG).show()
            }
        }

        Label("Wind-down reminder")
        Body("A gentle notification about an hour before bed: dim the lights, put the screen away.")
        Card {
            ToggleRow("Remind me", windOn) { on ->
                if (on && Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                setWind(on, windAt)
            }
            Stepper("At", windAt.fmt(), { setWind(windOn, wrap(windAt - 15)) }, { setWind(windOn, wrap(windAt + 15)) })
        }

        Label("Screen")
        Card {
            ToggleRow("Dim screen inside the app", dim) {
                dim = it; store.dimScreen = it; onDimChanged(it)
            }
            Body("Keeps the app very dim so it doesn't wake you up. Turn off if it's too dark to read in the morning.")
        }

        Label("About")
        Body(
            "SleepEasy has no clock on purpose, no sleep scores, and no tracking. Watching numbers at night keeps you awake. " +
                "Everything stays on your phone. If insomnia lasts more than a few weeks, see a doctor and ask about CBT-I."
        )
    }
}
