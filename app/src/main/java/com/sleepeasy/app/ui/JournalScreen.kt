package com.sleepeasy.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.data.DiaryEntry
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.data.fmt
import com.sleepeasy.app.data.fmtDuration
import com.sleepeasy.app.data.suggestWindow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private fun wrap(m: Int) = ((m % 1440) + 1440) % 1440

@Composable
fun JournalScreen(store: Store) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        PageTitle("Journal")
        Pills(listOf(0 to "Sleep diary", 1 to "Brain dump"), tab, { tab = it })
        Spacer(Modifier.height(8.dp))
        if (tab == 0) Diary(store) else BrainDumpPane(store)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Diary(store: Store) {
    var entries by remember { mutableStateOf(store.diary()) }
    val today = LocalDate.now().toString()
    val last = entries.firstOrNull()
    var bed by remember { mutableIntStateOf(last?.bedAt ?: (23 * 60)) }
    var up by remember { mutableIntStateOf(last?.upAt ?: store.wakeAt) }
    var awake by remember { mutableIntStateOf(last?.awakeMin ?: 45) }
    val doneToday = entries.any { it.date == today }
    var editing by remember { mutableStateOf(!doneToday) }
    val window = suggestWindow(entries, store.wakeAt)

    SectionLabel("Last night")
    if (editing) {
        NightCard {
            Stepper("Went to bed", bed.fmt(), { bed = wrap(bed - 15) }, { bed = wrap(bed + 15) })
            Stepper("Got up", up.fmt(), { up = wrap(up - 15) }, { up = wrap(up + 15) })
            Stepper("Time awake in bed", awake.fmtDuration(),
                { awake = (awake - 10).coerceAtLeast(0) }, { awake = (awake + 10).coerceAtMost(720) })
            Text("Rough guesses are fine. Include time to fall asleep and any waking.", style = MaterialTheme.typography.bodySmall, color = C.TextFaint)
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Save", Modifier.fillMaxWidth(), Icons.Rounded.Check) {
                store.saveDiary(DiaryEntry(today, bed, up, awake))
                entries = store.diary()
                editing = false
            }
        }
    } else {
        val e = entries.first { it.date == today }
        NightCard(onClick = { editing = true }) {
            Text("You slept about ${e.asleepMin.fmtDuration()}", style = MaterialTheme.typography.headlineSmall, color = C.Text)
            Text("${e.bedAt.fmt()} – ${e.upAt.fmt()} · tap to edit", style = MaterialTheme.typography.bodySmall, color = C.TextDim)
        }
    }

    SectionLabel("Your sleep window")
    NightCard(highlighted = window != null) {
        if (window == null) {
            Text("Log 3 mornings to get a suggested bedtime", style = MaterialTheme.typography.titleMedium, color = C.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                "Based on CBT-I, the most effective treatment for insomnia. ${entries.size}/3 logged.",
                style = MaterialTheme.typography.bodySmall, color = C.TextDim,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Bed", style = MaterialTheme.typography.bodySmall, color = C.TextDim)
                    Text(window.bedAt.fmt(), style = MaterialTheme.typography.headlineMedium, color = C.Amber)
                }
                Column(Modifier.weight(1f)) {
                    Text("Up", style = MaterialTheme.typography.bodySmall, color = C.TextDim)
                    Text(store.wakeAt.fmt(), style = MaterialTheme.typography.headlineMedium, color = C.Amber)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "You're sleeping about ${window.avgSleepMin.fmtDuration()} (${(window.avgEfficiency * 100).roundToInt()}% of time in bed). " +
                    "Staying in bed only ${window.lengthMin.fmtDuration()} builds sleep pressure, so you fall asleep faster. The window grows as sleep improves.",
                style = MaterialTheme.typography.bodySmall, color = C.TextDim,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "The first week can feel tiring. Don't drive drowsy. Ask your doctor first if you have bipolar disorder, epilepsy or a safety-critical job.",
                style = MaterialTheme.typography.bodySmall, color = C.TextFaint,
            )
        }
    }

    if (entries.isNotEmpty()) {
        SectionLabel("Past week")
        NightCard { WeekBars(entries.take(7).reversed()) }
    }
}

@Composable
private fun WeekBars(list: List<DiaryEntry>) {
    val maxMin = 600f
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        list.forEach { e ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(e.asleepMin.fmtDuration(), style = MaterialTheme.typography.bodySmall, color = C.TextDim, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Canvas(Modifier.width(18.dp).height(90.dp)) {
                    val h = size.height * (e.asleepMin / maxMin).coerceIn(0.04f, 1f)
                    drawRoundRect(C.Line, cornerRadius = CornerRadius(9f, 9f))
                    drawRoundRect(C.Amber, topLeft = Offset(0f, size.height - h), size = Size(size.width, h), cornerRadius = CornerRadius(9f, 9f))
                }
                Spacer(Modifier.height(6.dp))
                val d = LocalDate.parse(e.date)
                Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), style = MaterialTheme.typography.bodySmall, color = C.TextFaint)
            }
        }
    }
}

@Composable
private fun BrainDumpPane(store: Store) {
    var text by rememberSaveable { mutableStateOf("") }
    var dumps by remember { mutableStateOf(store.dumps()) }
    var saved by remember { mutableStateOf(false) }

    Text(
        "Write down everything circling in your head. Once it's on the page, your brain can stop holding it.",
        style = MaterialTheme.typography.bodyMedium, color = C.TextDim, modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
    )
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; saved = false },
        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
        shape = RoundedCornerShape(20.dp),
        placeholder = { Text("Call the bank. That thing I said at lunch. Buy milk…", color = C.TextFaint) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = C.Text, unfocusedTextColor = C.Text,
            focusedBorderColor = C.AmberDeep, unfocusedBorderColor = C.Line,
            cursorColor = C.Amber, focusedContainerColor = C.Surface, unfocusedContainerColor = C.Surface,
        ),
    )
    Spacer(Modifier.height(12.dp))
    PrimaryButton("Put it away", Modifier.fillMaxWidth()) {
        if (text.isNotBlank()) {
            store.addDump(text.trim()); dumps = store.dumps(); text = ""; saved = true
        }
    }
    if (saved) {
        Text(
            "Done. It's out of your head now. Nothing more to do with it tonight.",
            style = MaterialTheme.typography.bodyMedium, color = C.Amber, modifier = Modifier.padding(top = 12.dp),
        )
    }
    if (dumps.isNotEmpty()) {
        SectionLabel("Earlier")
        val fmt = DateTimeFormatter.ofPattern("EEE d MMM")
        dumps.forEachIndexed { i, d ->
            NightCard(Modifier.padding(bottom = 8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(LocalDate.parse(d.date).format(fmt), style = MaterialTheme.typography.bodySmall, color = C.TextFaint)
                        Text(d.text, style = MaterialTheme.typography.bodyMedium, color = C.Text)
                    }
                    IconButton(onClick = { store.deleteDump(i); dumps = store.dumps() }) {
                        Icon(Icons.Rounded.Close, "Delete", tint = C.TextFaint)
                    }
                }
            }
        }
    }
}
