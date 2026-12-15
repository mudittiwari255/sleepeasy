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
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sleepeasy.app.MainActivity
import com.sleepeasy.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
    private val clips by lazy { ClipPlayer(this) }
    private val voiceId get() = com.sleepeasy.app.data.Store(this).voiceId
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
                clips.stop()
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

    private suspend fun speak(name: String) = clips.play(voiceId, name, 0.85f * fade)

    private suspend fun runShuffle(intervalSec: Int) {
        delay(600)
        speak("intro")
        delay(3000)
        val n = Script.get(this).words.size
        val recent = ArrayDeque<Int>()
        while (true) {
            var i: Int
            do { i = (0 until n).random() } while (i in recent)
            recent.addLast(i); if (recent.size > 40) recent.removeFirst()
            speak("w%03d".format(i))
            delay(intervalSec * 1000L)
        }
    }

    private suspend fun runBodyScan() {
        delay(600)
        Script.get(this).bodyScan.forEachIndexed { i, step ->
            speak("b%02d".format(i))
            delay(step.pauseSec * 1000L)
        }
        Session.setVoice(Voice.NONE)
    }

    private fun shutdown() {
        voiceJob?.cancel()
        clips.stop()
        if (engineOn) { engine.stop(); engineOn = false }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (engineOn) engine.stop()
        clips.stop()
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
