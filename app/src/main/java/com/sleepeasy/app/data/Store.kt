package com.sleepeasy.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Minutes since midnight, e.g. 7:00 = 420. */
typealias Mins = Int

private val timeFmt = java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)

/** Formats in the phone's style, e.g. "7:00 AM" or "07:00". */
fun Mins.fmt(): String {
    val m = ((this % 1440) + 1440) % 1440
    return java.time.LocalTime.of(m / 60, m % 60).format(timeFmt)
}

fun Int.fmtDuration(): String {
    val h = this / 60
    val m = this % 60
    return when {
        h == 0 -> "${m}m"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

data class DiaryEntry(
    val date: String,      // ISO date of the morning
    val bedAt: Mins,       // got into bed
    val upAt: Mins,        // got out of bed
    val awakeMin: Int,     // total minutes awake in bed (falling asleep + night)
) {
    val inBedMin: Int get() = ((upAt - bedAt) % 1440 + 1440) % 1440
    val asleepMin: Int get() = (inBedMin - awakeMin).coerceAtLeast(0)
    val efficiency: Float get() = if (inBedMin == 0) 0f else asleepMin / inBedMin.toFloat()
}

data class BrainDump(val date: String, val text: String)

class Store(context: Context) {
    private val p: SharedPreferences =
        context.applicationContext.getSharedPreferences("sleepeasy", Context.MODE_PRIVATE)

    // --- settings ---
    var wakeAt: Mins
        get() = p.getInt("wakeAt", 7 * 60)
        set(v) = p.edit().putInt("wakeAt", v).apply()

    var windDownOn: Boolean
        get() = p.getBoolean("windDownOn", false)
        set(v) = p.edit().putBoolean("windDownOn", v).apply()

    var windDownAt: Mins
        get() = p.getInt("windDownAt", 22 * 60 + 30)
        set(v) = p.edit().putInt("windDownAt", v).apply()

    var dimScreen: Boolean
        get() = p.getBoolean("dimScreen2", false)
        set(v) = p.edit().putBoolean("dimScreen2", v).apply()

    var onboarded: Boolean
        get() = p.getBoolean("onboarded", false)
        set(v) = p.edit().putBoolean("onboarded", v).apply()

    var voiceId: com.sleepeasy.app.audio.VoiceId
        get() = runCatching { com.sleepeasy.app.audio.VoiceId.valueOf(p.getString("voiceId", "FEMALE")!!) }
            .getOrDefault(com.sleepeasy.app.audio.VoiceId.FEMALE)
        set(v) = p.edit().putString("voiceId", v.name).apply()

    var breathCues: Boolean
        get() = p.getBoolean("breathCues", true)
        set(v) = p.edit().putBoolean("breathCues", v).apply()

    var timerMinutes: Int
        get() = p.getInt("timerMinutes", 45)
        set(v) = p.edit().putInt("timerMinutes", v).apply()

    /** The sound mix "Start sleep" plays. */
    var mix: Map<com.sleepeasy.app.audio.Sound, Float>
        get() {
            val o = JSONObject(p.getString("mix", null) ?: return mapOf(
                com.sleepeasy.app.audio.Sound.BROWN to 0.55f,
                com.sleepeasy.app.audio.Sound.RAIN to 0.3f,
            ))
            return com.sleepeasy.app.audio.Sound.entries.mapNotNull { s ->
                if (o.has(s.name)) s to o.getDouble(s.name).toFloat() else null
            }.toMap()
        }
        set(v) {
            val o = JSONObject()
            v.filterValues { it > 0.001f }.forEach { (k, f) -> o.put(k.name, f.toDouble()) }
            p.edit().putString("mix", o.toString()).apply()
        }

    // --- diary ---
    fun diary(): List<DiaryEntry> {
        val arr = JSONArray(p.getString("diary", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            DiaryEntry(o.getString("date"), o.getInt("bed"), o.getInt("up"), o.getInt("awake"))
        }.sortedByDescending { it.date }
    }

    fun saveDiary(e: DiaryEntry) {
        val list = diary().filterNot { it.date == e.date } + e
        val arr = JSONArray()
        list.sortedByDescending { it.date }.take(120).forEach {
            arr.put(JSONObject().put("date", it.date).put("bed", it.bedAt).put("up", it.upAt).put("awake", it.awakeMin))
        }
        p.edit().putString("diary", arr.toString()).apply()
    }

    fun deleteDiary(date: String) {
        val arr = JSONArray()
        diary().filterNot { it.date == date }.forEach {
            arr.put(JSONObject().put("date", it.date).put("bed", it.bedAt).put("up", it.upAt).put("awake", it.awakeMin))
        }
        p.edit().putString("diary", arr.toString()).apply()
    }

    // --- brain dumps ---
    fun dumps(): List<BrainDump> {
        val arr = JSONArray(p.getString("dumps", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            BrainDump(o.getString("date"), o.getString("text"))
        }
    }

    private fun writeDumps(list: List<BrainDump>) {
        val arr = JSONArray()
        list.take(60).forEach { arr.put(JSONObject().put("date", it.date).put("text", it.text)) }
        p.edit().putString("dumps", arr.toString()).apply()
    }

    fun addDump(text: String) = writeDumps(listOf(BrainDump(LocalDate.now().toString(), text)) + dumps())

    fun deleteDump(index: Int) = writeDumps(dumps().filterIndexed { i, _ -> i != index })
}

/**
 * CBT-I style sleep window from the last 7 diary entries.
 * Returns null until there are at least 3 entries.
 */
data class SleepWindow(val bedAt: Mins, val lengthMin: Int, val avgSleepMin: Int, val avgEfficiency: Float)

fun suggestWindow(entries: List<DiaryEntry>, wakeAt: Mins): SleepWindow? {
    val recent = entries.take(7)
    if (recent.size < 3) return null
    val avgSleep = recent.map { it.asleepMin }.average().toInt()
    val avgEff = recent.map { it.efficiency }.average().toFloat()
    var length = avgSleep
    if (avgEff >= 0.90f) length += 15
    length = ((length + 7) / 15) * 15
    length = length.coerceIn(330, 540) // never below 5.5h, never above 9h
    return SleepWindow(wakeAt - length, length, avgSleep, avgEff)
}
