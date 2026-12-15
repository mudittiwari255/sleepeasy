package com.sleepeasy.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class Step(val text: String, val pauseSec: Int)

/** Content shared by the app and the voice generator (assets/voice/script.json). */
class Script(val words: List<String>, val bodyScan: List<Step>) {
    companion object {
        @Volatile private var cached: Script? = null

        fun get(context: Context): Script = cached ?: run {
            val json = context.assets.open("voice/script.json").bufferedReader().use { it.readText() }
            val o = JSONObject(json)
            val w = o.getJSONArray("words")
            val b = o.getJSONArray("body_scan")
            Script(
                words = List(w.length()) { w.getString(it) },
                bodyScan = List(b.length()) { b.getJSONObject(it).let { s -> Step(s.getString("t"), s.getInt("p")) } },
            ).also { cached = it }
        }
    }
}

enum class VoiceId(val dir: String, val label: String) {
    FEMALE("f", "Soft female"),
    MALE("m", "Calm male"),
}

/** Plays the pre-recorded natural voice clips bundled in assets/voice/<id>/. */
class ClipPlayer(private val context: Context) {
    private var player: MediaPlayer? = null

    /** Plays one clip and suspends until it finishes. Missing clips are skipped silently. */
    suspend fun play(voice: VoiceId, name: String, volume: Float = 0.85f) {
        stop()
        val done = CompletableDeferred<Unit>()
        val mp = try {
            context.assets.openFd("voice/${voice.dir}/$name.ogg").use { fd ->
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    setVolume(volume, volume)
                    setOnCompletionListener { done.complete(Unit) }
                    setOnErrorListener { _, _, _ -> done.complete(Unit); true }
                    prepare()
                }
            }
        } catch (_: Exception) {
            return
        }
        player = mp
        mp.start()
        withTimeoutOrNull(30_000) { done.await() }
        if (player === mp) stop()
    }

    fun stop() {
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
    }
}
