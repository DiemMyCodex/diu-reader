package com.diu.reader.audio

import com.diu.reader.model.AmbientTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AmbientSynthesizerTest {

    @Test
    fun allActiveTracks_generateBoundedNonSilentPcm() {
        val tracks = listOf(
            AmbientTrack.NIGHT_RAIN,
            AmbientTrack.BROWN_NOISE,
            AmbientTrack.PINK_NOISE,
            AmbientTrack.NIGHT_WIND
        )
        for (track in tracks) {
            val synth = AmbientSynthesizer(seed = 42L)
            val buffer = ShortArray(4096)
            synth.fillBuffer(track = track, output = buffer, startGain = 0.6f, endGain = 0.6f)

            val peak = buffer.maxOf { abs(it.toInt()) }
            val energy = buffer.sumOf { abs(it.toLong()) }
            assertTrue("Expected audible energy for $track", energy > 10_000L)
            assertTrue("Expected non-clipping peak for $track, was $peak", peak <= 30_000)
        }
    }

    @Test
    fun offTrack_producesSilence() {
        val synth = AmbientSynthesizer(seed = 7L)
        val buffer = ShortArray(512) { 1234 }
        synth.fillBuffer(track = AmbientTrack.OFF, output = buffer, startGain = 1f, endGain = 1f)
        assertEquals(0, buffer.maxOf { abs(it.toInt()) })
    }
}
