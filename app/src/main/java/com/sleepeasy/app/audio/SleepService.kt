package com.sleepeasy.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sleepeasy.app.MainActivity
import com.sleepeasy.app.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Foreground service that keeps sounds and the voice guide playing with the
 * screen off. Driven entirely by [Session.state].
 */
class SleepService : Service() {

    companion object {
        private const val CHANNEL = "session"
        private const val NOTIF_ID = 1
        const val ACTION_STOP = "com.sleepeasy.app.STOP"

        fun ensureRunning(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, SleepService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val engine = NoiseEngine()
    private var engineOn = false
    private var tts: TextToSpeech? = null
    private var ttsReady = CompletableDeferred<Boolean>()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private var voiceJob: Job? = null
    private var timerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var started = false

    /** 0..1 fade multiplier applied to voice (engine has its own master). */
    @Volatile private var fade = 1f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SleepEasy:session")
            .apply { setReferenceCounted(false) }
        tts = TextToSpeech(this) { status ->
            val ok = status == TextToSpeech.SUCCESS
            if (ok) {
                tts?.apply {
                    val loc = Locale.getDefault()
                    setLanguage(if (isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE) loc else Locale.US)
                    setSpeechRate(0.72f)
                    setPitch(0.9f)
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            utteranceId?.let { pending.remove(it)?.complete(Unit) }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            utteranceId?.let { pending.remove(it)?.complete(Unit) }
                        }
                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            utteranceId?.let { pending.remove(it)?.complete(Unit) }
                        }
                    })
                }
            }
            ttsReady.complete(ok)
        }
        observe()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!started) {
            started = true
            ServiceCompat.startForeground(
                this, NOTIF_ID, buildNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
            )
            wakeLock?.acquire(4 * 60 * 60 * 1000L)
        }
        if (intent?.action == ACTION_STOP) Session.stopAll()
        return START_NOT_STICKY
    }

    private fun observe() {
        // Volumes -> engine
        scope.launch {
            Session.state.map { it.volumes }.distinctUntilChanged().collect { vols ->
                Sound.entries.forEach { engine.setVolume(it, vols[it] ?: 0f) }
                val any = vols.values.any { it > 0.001f }
                if (any && !engineOn) { engine.master = fade; engine.start(); engineOn = true }
            }
        }
        // Voice mode / shuffle interval -> voice job
        scope.launch {
            Session.state.map { it.voice to it.shuffleIntervalSec }.distinctUntilChanged().collect { (voice, interval) ->
                voiceJob?.cancel()
                tts?.stop()
                voiceJob = when (voice) {
                    Voice.NONE -> null
                    Voice.SHUFFLE -> scope.launch { runShuffle(interval) }
                    Voice.BODY_SCAN -> scope.launch { runBodyScan() }
                }
            }
        }
        // Timer
        scope.launch {
            Session.state.map { it.timerMinutes to it.timerToken }.distinctUntilChanged().collect { (min, _) ->
                timerJob?.cancel()
                setFade(1f)
                if (min > 0) timerJob = scope.launch { runTimer(min) }
            }
        }
        // Stop when idle
        scope.launch {
            Session.state.map { it.isActive }.distinctUntilChanged().collect { active ->
                if (!active) {
                    delay(1500) // let the volume ramp down
                    if (!Session.state.value.isActive) shutdown()
                }
            }
        }
    }

    private fun setFade(f: Float) {
        fade = f
        engine.master = f
    }

    private suspend fun runTimer(minutes: Int) {
        val fadeMs = 90_000L
        val total = minutes * 60_000L
        delay((total - fadeMs).coerceAtLeast(0))
        val steps = 90
        for (i in steps downTo 0) {
            setFade(i / steps.toFloat())
            delay(fadeMs / steps)
        }
        Session.stopAll()
    }

    private suspend fun speak(text: String) {
        if (!ttsReady.await()) return
        val id = UUID.randomUUID().toString()
        val done = CompletableDeferred<Unit>()
        pending[id] = done
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.7f * fade)
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
        withTimeoutOrNull(20_000) { done.await() }
        pending.remove(id)
    }

    private suspend fun runShuffle(intervalSec: Int) {
        delay(800)
        var last = ""
        while (true) {
            var w: String
            do { w = SHUFFLE_WORDS.random() } while (w == last)
            last = w
            speak(w)
            delay(intervalSec * 1000L)
        }
    }

    private suspend fun runBodyScan() {
        delay(800)
        for (step in BODY_SCAN) {
            speak(step.text)
            delay(step.pauseSec * 1000L)
        }
        // Script done: hand over to quiet shuffle if nothing else? Just stop the voice.
        Session.setVoice(Voice.NONE)
    }

    private fun shutdown() {
        voiceJob?.cancel()
        tts?.stop()
        if (engineOn) { engine.stop(); engineOn = false }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (engineOn) engine.stop()
        tts?.shutdown()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Sleep session", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                setSound(null, null)
            }
        )
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, SleepService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle("SleepEasy")
            .setContentText("Playing. Rest now.")
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setColor(0xFF7A2E27.toInt())
            .build()
    }
}
