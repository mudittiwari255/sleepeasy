package com.sleepeasy.app.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Voice { NONE, SHUFFLE, BODY_SCAN }

data class SessionState(
    val volumes: Map<Sound, Float> = emptyMap(),
    val voice: Voice = Voice.NONE,
    val shuffleIntervalSec: Int = 8,
    /** Minutes until everything fades out; 0 = no timer. */
    val timerMinutes: Int = 45,
    /** Bumped every time the timer should restart. */
    val timerToken: Long = 0,
) {
    val isActive: Boolean get() = voice != Voice.NONE || volumes.values.any { it > 0.001f }
}

/** Shared state between UI and [SleepService]. */
object Session {
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun setVolume(sound: Sound, v: Float) = _state.update {
        it.copy(volumes = it.volumes + (sound to v))
    }

    fun setVoice(v: Voice) = _state.update { it.copy(voice = v, timerToken = it.timerToken + 1) }

    fun setShuffleInterval(sec: Int) = _state.update { it.copy(shuffleIntervalSec = sec) }

    fun setTimer(min: Int) = _state.update { it.copy(timerMinutes = min, timerToken = it.timerToken + 1) }

    /** One tap: play the saved mix with the saved timer. */
    fun startSleep(mix: Map<Sound, Float>, timerMin: Int) = _state.update {
        it.copy(volumes = mix, timerMinutes = timerMin, timerToken = it.timerToken + 1)
    }

    fun stopAll() = _state.update { it.copy(volumes = emptyMap(), voice = Voice.NONE) }
}
