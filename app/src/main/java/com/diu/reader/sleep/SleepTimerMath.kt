package com.diu.reader.sleep

import java.util.Locale
import kotlin.math.min

object SleepTimerMath {
    private const val MAX_FADE_WINDOW_SECONDS = 120

    fun fadeWindowSeconds(totalSeconds: Int): Int {
        if (totalSeconds <= 0) return 0
        val quarter = (totalSeconds / 4).coerceAtLeast(10)
        return min(MAX_FADE_WINDOW_SECONDS, min(totalSeconds, quarter))
    }

    fun computeFadeFactor(
        remainingSeconds: Int,
        totalSeconds: Int,
        fadeEnabled: Boolean
    ): Float {
        if (remainingSeconds <= 0) return 0f
        if (!fadeEnabled || totalSeconds <= 0) return 1f
        val window = fadeWindowSeconds(totalSeconds)
        if (window <= 0 || remainingSeconds >= window) return 1f
        val linear = (remainingSeconds.toFloat() / window.toFloat()).coerceIn(0f, 1f)
        return linear * linear * (3f - 2f * linear)
    }

    fun computeEffectiveBrightness(baseBrightness: Float, fadeFactor: Float): Float {
        val clampedFade = fadeFactor.coerceIn(0f, 1f)
        if (baseBrightness < 0f) {
            return if (clampedFade >= 0.999f) -1f else (0.01f + 0.14f * clampedFade).coerceIn(0.01f, 0.25f)
        }
        return (0.01f + (baseBrightness.coerceIn(0.01f, 1f) - 0.01f) * clampedFade)
            .coerceIn(0.01f, 1f)
    }

    fun computeSleepDimOverlay(baseExtraDim: Float, fadeFactor: Float, isCompleted: Boolean): Float {
        if (isCompleted) return 0.92f
        val clampedBase = baseExtraDim.coerceIn(0f, 0.85f)
        val clampedFade = fadeFactor.coerceIn(0f, 1f)
        val sleepExtra = (1f - clampedFade) * (0.90f - clampedBase)
        return (clampedBase + sleepExtra).coerceIn(0f, 0.92f)
    }

    fun formatRemaining(remainingSeconds: Int): String {
        val safe = remainingSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
