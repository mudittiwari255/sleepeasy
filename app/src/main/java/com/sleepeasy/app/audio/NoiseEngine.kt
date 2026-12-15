package com.sleepeasy.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class Sound(val label: String) {
    BROWN("Brown noise"),
    PINK("Pink noise"),
    WHITE("White noise"),
    RAIN("Rain"),
    OCEAN("Ocean waves"),
    FAN("Fan"),
    FIRE("Fireplace"),
    WIND("Wind"),
}

/**
 * Generates all sounds procedurally (no audio files) and mixes them on a
 * background thread. Volumes and master gain are smoothed per-sample so
 * changes never click.
 */
class NoiseEngine {
    private val rate = 44100
    private val targets = FloatArray(Sound.entries.size)
    @Volatile var master = 1f

    @Volatile private var running = false
    private var thread: Thread? = null

    fun setVolume(sound: Sound, v: Float) {
        targets[sound.ordinal] = v.coerceIn(0f, 1f)
    }

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "noise-engine").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
    }

    // --- generator state ---
    private var seed = 0x2545F491L
    private fun white(): Float {
        seed = seed xor (seed shl 13)
        seed = seed xor (seed ushr 7)
        seed = seed xor (seed shl 17)
        return ((seed ushr 40).toInt() and 0xFFFFFF) / 8388608f - 1f
    }

    private var p0 = 0f; private var p1 = 0f; private var p2 = 0f
    private var p3 = 0f; private var p4 = 0f; private var p5 = 0f; private var p6 = 0f
    private fun pink(w: Float): Float {
        p0 = 0.99886f * p0 + w * 0.0555179f
        p1 = 0.99332f * p1 + w * 0.0750759f
        p2 = 0.96900f * p2 + w * 0.1538520f
        p3 = 0.86650f * p3 + w * 0.3104856f
        p4 = 0.55000f * p4 + w * 0.5329522f
        p5 = -0.7616f * p5 - w * 0.0168980f
        val out = p0 + p1 + p2 + p3 + p4 + p5 + p6 + w * 0.5362f
        p6 = w * 0.115926f
        return out * 0.11f
    }

    private var brownState = 0f
    private fun brown(w: Float): Float {
        brownState = (brownState + 0.02f * w) / 1.02f
        return brownState * 3.5f
    }

    // rain
    private var rainLp = 0f
    private var dropEnv = 0f
    private var dropLp = 0f
    private fun rain(w: Float, pk: Float): Float {
        rainLp += 0.35f * (w - rainLp)
        val hiss = (w - rainLp) * 0.25f + pk * 0.45f
        if (dropEnv < 0.01f && white() > 0.9993f) dropEnv = 0.6f + 0.4f * abs(white())
        dropEnv *= 0.9965f
        dropLp += 0.5f * (w - dropLp)
        return hiss + dropLp * dropEnv * 0.5f
    }

    // ocean
    private var t = 0.0
    private var oceanLp = 0f
    private fun ocean(br: Float): Float {
        t += 1.0 / rate
        val s1 = 0.5 + 0.5 * sin(2 * PI * t / 9.0)
        val s2 = 0.5 + 0.5 * sin(2 * PI * t / 13.7 + 1.3)
        val swell = (0.15 + 0.85 * (s1 * s1 * 0.7 + s2 * 0.3)).toFloat()
        oceanLp += 0.25f * (br - oceanLp)
        return oceanLp * swell * 1.3f
    }

    // fan
    private var fan1 = 0f; private var fan2 = 0f
    private fun fan(w: Float): Float {
        fan1 += 0.12f * (w - fan1)
        fan2 += 0.12f * (fan1 - fan2)
        return fan2 * 2.2f
    }

    // fireplace: low rumble + random crackles
    private var fireLp = 0f
    private var crackle = 0f
    private var crackleHp = 0f
    private fun fire(w: Float, br: Float): Float {
        fireLp += 0.05f * (br - fireLp)
        if (crackle < 0.02f && white() > 0.9985f) crackle = 0.4f + 0.6f * abs(white())
        crackle *= 0.985f
        crackleHp = w - crackleHp * 0.2f
        return fireLp * 2.2f + crackleHp * crackle * 0.35f
    }

    // wind: band-limited noise with slow gusts
    private var windA = 0f; private var windB = 0f
    private fun wind(w: Float): Float {
        val g1 = 0.5 + 0.5 * sin(2 * PI * t / 7.3)
        val g2 = 0.5 + 0.5 * sin(2 * PI * t / 3.1 + 2.0)
        val gust = (0.25 + 0.6 * g1 + 0.15 * g2).toFloat()
        val k = 0.02f + 0.06f * gust
        windA += k * (w - windA)
        windB += k * (windA - windB)
        return (windA - windB * 0.6f) * gust * 3.2f
    }

    private fun loop() {
        val minBuf = AudioTrack.getMinBufferSize(
            rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val frames = 2048
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, frames * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val buf = ShortArray(frames)
        val cur = FloatArray(Sound.entries.size)
        var curMaster = 0f
        track.play()
        try {
            while (running) {
                for (i in 0 until frames) {
                    val w = white()
                    val pk = pink(w)
                    val br = brown(w)
                    var mix = 0f
                    for (s in cur.indices) {
                        cur[s] += (targets[s] - cur[s]) * 0.0004f
                    }
                    if (cur[0] > 0.0005f) mix += br * cur[0]
                    if (cur[1] > 0.0005f) mix += pk * cur[1]
                    if (cur[2] > 0.0005f) mix += w * 0.3f * cur[2]
                    if (cur[3] > 0.0005f) mix += rain(w, pk) * cur[3] else rain(w, pk)
                    if (cur[4] > 0.0005f) mix += ocean(br) * cur[4] else ocean(br)
                    if (cur[5] > 0.0005f) mix += fan(w) * cur[5] else fan(w)
                    if (cur[6] > 0.0005f) mix += fire(w, br) * cur[6] else fire(w, br)
                    if (cur[7] > 0.0005f) mix += wind(w) * cur[7] else wind(w)
                    curMaster += (master - curMaster) * 0.0002f
                    var out = mix * curMaster * 0.6f
                    // soft clip
                    out = out / (1f + abs(out))
                    buf[i] = (out * 32000f).toInt().toShort()
                }
                track.write(buf, 0, frames)
            }
        } finally {
            track.stop()
            track.release()
        }
    }
}
