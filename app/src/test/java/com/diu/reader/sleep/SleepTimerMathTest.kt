package com.diu.reader.sleep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerMathTest {

    @Test
    fun computeFadeFactor_followsSmoothstepInsideFadeWindow() {
        val total = 15 * 60
        assertEquals(1f, SleepTimerMath.computeFadeFactor(remainingSeconds = 300, totalSeconds = total, fadeEnabled = true), 0.0001f)
        assertEquals(1f, SleepTimerMath.computeFadeFactor(remainingSeconds = 120, totalSeconds = total, fadeEnabled = true), 0.0001f)
        assertEquals(0.5f, SleepTimerMath.computeFadeFactor(remainingSeconds = 60, totalSeconds = total, fadeEnabled = true), 0.001f)
        assertEquals(0f, SleepTimerMath.computeFadeFactor(remainingSeconds = 0, totalSeconds = total, fadeEnabled = true), 0.0001f)
    }

    @Test
    fun computeFadeFactor_disabledStaysFullUntilZero() {
        assertEquals(1f, SleepTimerMath.computeFadeFactor(remainingSeconds = 10, totalSeconds = 600, fadeEnabled = false), 0.0001f)
        assertEquals(0f, SleepTimerMath.computeFadeFactor(remainingSeconds = 0, totalSeconds = 600, fadeEnabled = false), 0.0001f)
    }

    @Test
    fun computeEffectiveBrightness_dimsDownToMinimum() {
        val full = SleepTimerMath.computeEffectiveBrightness(baseBrightness = 0.25f, fadeFactor = 1f)
        val half = SleepTimerMath.computeEffectiveBrightness(baseBrightness = 0.25f, fadeFactor = 0.5f)
        val zero = SleepTimerMath.computeEffectiveBrightness(baseBrightness = 0.25f, fadeFactor = 0f)
        assertEquals(0.25f, full, 0.001f)
        assertTrue(half in 0.05f..0.20f)
        assertEquals(0.01f, zero, 0.001f)
    }

    @Test
    fun formatRemaining_formatsMinutesAndSeconds() {
        assertEquals("00:00", SleepTimerMath.formatRemaining(0))
        assertEquals("01:05", SleepTimerMath.formatRemaining(65))
        assertEquals("30:00", SleepTimerMath.formatRemaining(1800))
    }
}
