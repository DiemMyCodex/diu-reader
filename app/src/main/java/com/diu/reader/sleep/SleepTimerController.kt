package com.diu.reader.sleep

import android.os.SystemClock
import com.diu.reader.model.SleepTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SleepTimerController(
    private val onFadeFactorChanged: (Float) -> Unit,
    private val onCompleted: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private var tickJob: Job? = null
    private var endElapsedMillis: Long = 0L
    private var totalSeconds: Int = 0
    private var fadeOutEnabled: Boolean = true

    fun setFadeOutEnabled(enabled: Boolean) {
        fadeOutEnabled = enabled
        val current = _state.value
        if (current.isActive) {
            emitCurrentRemaining()
        }
    }

    fun start(minutes: Int, fadeEnabled: Boolean) {
        if (minutes <= 0) {
            cancel()
            return
        }
        fadeOutEnabled = fadeEnabled
        totalSeconds = minutes * 60
        endElapsedMillis = SystemClock.elapsedRealtime() + totalSeconds * 1000L
        startTicker()
    }

    fun addMinutes(extraMinutes: Int) {
        if (extraMinutes <= 0) return
        val current = _state.value
        if (!current.isActive && !current.isCompleted) {
            start(extraMinutes, fadeOutEnabled)
            return
        }
        val extraMillis = extraMinutes * 60_000L
        val now = SystemClock.elapsedRealtime()
        endElapsedMillis = maxOf(endElapsedMillis, now) + extraMillis
        totalSeconds = maxOf(totalSeconds, ((endElapsedMillis - now) / 1000L).toInt())
        startTicker()
    }

    fun cancel() {
        tickJob?.cancel()
        tickJob = null
        totalSeconds = 0
        endElapsedMillis = 0L
        _state.value = SleepTimerState()
        onFadeFactorChanged(1f)
    }

    fun dismissSleepCurtain() {
        val current = _state.value
        if (current.isCompleted) {
            _state.value = SleepTimerState()
            onFadeFactorChanged(1f)
        }
    }

    private fun startTicker() {
        tickJob?.cancel()
        emitCurrentRemaining()
        tickJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val done = emitCurrentRemaining()
                if (done) break
            }
        }
    }

    private fun emitCurrentRemaining(): Boolean {
        val remainingMillis = endElapsedMillis - SystemClock.elapsedRealtime()
        if (remainingMillis <= 0L) {
            _state.value = SleepTimerState(
                isActive = false,
                isFading = false,
                isCompleted = true,
                totalSeconds = totalSeconds,
                remainingSeconds = 0,
                fadeFactor = 0f
            )
            onFadeFactorChanged(0f)
            onCompleted()
            return true
        }
        val remainingSec = ((remainingMillis + 999L) / 1000L).toInt()
        val fade = SleepTimerMath.computeFadeFactor(
            remainingSeconds = remainingSec,
            totalSeconds = totalSeconds,
            fadeEnabled = fadeOutEnabled
        )
        _state.value = SleepTimerState(
            isActive = true,
            isFading = fade < 0.999f,
            isCompleted = false,
            totalSeconds = totalSeconds,
            remainingSeconds = remainingSec,
            fadeFactor = fade
        )
        onFadeFactorChanged(fade)
        return false
    }
}
