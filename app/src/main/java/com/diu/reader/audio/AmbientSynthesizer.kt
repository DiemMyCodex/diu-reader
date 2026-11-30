package com.diu.reader.audio

import com.diu.reader.model.AmbientTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

class AmbientSynthesizer(
    val sampleRate: Int = DEFAULT_SAMPLE_RATE,
    seed: Long = 20261130L
) {
    private val random = Random(seed)

    private var brownState = 0.0
    private var brownSmooth = 0.0

    private var b0 = 0.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var b3 = 0.0
    private var b4 = 0.0
    private var b5 = 0.0
    private var b6 = 0.0

    private var rainBedLp = 0.0
    private var rainBedLp2 = 0.0
    private var drop1Env = 0.0
    private var drop1Phase = 0.0
    private var drop1Freq = 820.0
    private var drop2Env = 0.0
    private var drop2Phase = 0.0
    private var drop2Freq = 1120.0

    private var windLp1 = 0.0
    private var windLp2 = 0.0
    private var sampleCursor = 0L

    fun reset() {
        brownState = 0.0
        brownSmooth = 0.0
        b0 = 0.0
        b1 = 0.0
        b2 = 0.0
        b3 = 0.0
        b4 = 0.0
        b5 = 0.0
        b6 = 0.0
        rainBedLp = 0.0
        rainBedLp2 = 0.0
        drop1Env = 0.0
        drop2Env = 0.0
        windLp1 = 0.0
        windLp2 = 0.0
        sampleCursor = 0L
    }

    fun fillBuffer(
        track: AmbientTrack,
        output: ShortArray,
        startGain: Float,
        endGain: Float
    ) {
        if (track == AmbientTrack.OFF) {
            output.fill(0)
            return
        }
        val count = output.size
        if (count == 0) return

        val invCount = 1.0 / count.toDouble()
        for (i in 0 until count) {
            val t = i * invCount
            val gain = (startGain + (endGain - startGain) * t).coerceIn(0.0, 1.0)
            val raw = when (track) {
                AmbientTrack.BROWN_NOISE -> nextBrownSample()
                AmbientTrack.PINK_NOISE -> nextPinkWarmSample()
                AmbientTrack.NIGHT_RAIN -> nextNightRainSample()
                AmbientTrack.NIGHT_WIND -> nextNightWindSample()
                AmbientTrack.OFF -> 0.0
            }
            val safe = if (raw.isFinite()) tanh(raw * gain) else 0.0
            val pcm = (safe * 29_500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            output[i] = pcm.toShort()
            sampleCursor++
        }
    }

    private fun nextWhite(): Double = random.nextDouble() * 2.0 - 1.0

    private fun nextPinkCore(): Double {
        val white = nextWhite()
        b0 = 0.99886 * b0 + white * 0.0555179
        b1 = 0.99332 * b1 + white * 0.0750759
        b2 = 0.96900 * b2 + white * 0.1538520
        b3 = 0.86650 * b3 + white * 0.3104856
        b4 = 0.55000 * b4 + white * 0.5329522
        b5 = -0.7616 * b5 - white * 0.0168980
        val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
        b6 = white * 0.115926
        return pink * 0.11
    }

    private fun nextBrownSample(): Double {
        val white = nextWhite()
        brownState = (brownState + 0.022 * white) / 1.022
        brownSmooth += 0.18 * (brownState - brownSmooth)
        return brownSmooth * 3.4
    }

    private fun nextPinkWarmSample(): Double {
        val pink = nextPinkCore()
        rainBedLp += 0.34 * (pink - rainBedLp)
        return rainBedLp * 1.15
    }

    private fun nextNightRainSample(): Double {
        val pink = nextPinkCore()
        val brown = nextBrownSample() * 0.45

        rainBedLp += 0.24 * (pink - rainBedLp)
        rainBedLp2 += 0.42 * (rainBedLp - rainBedLp2)

        val timeSec = sampleCursor.toDouble() / sampleRate.toDouble()
        val swell = 0.88 + 0.12 * sin(2.0 * PI * 0.055 * timeSec)

        if (drop1Env < 0.002 && random.nextDouble() < 0.00055) {
            drop1Env = 0.12 + random.nextDouble() * 0.14
            drop1Freq = 620.0 + random.nextDouble() * 520.0
            drop1Phase = 0.0
        }
        if (drop2Env < 0.002 && random.nextDouble() < 0.00038) {
            drop2Env = 0.09 + random.nextDouble() * 0.12
            drop2Freq = 900.0 + random.nextDouble() * 640.0
            drop2Phase = 0.0
        }

        var drops = 0.0
        if (drop1Env > 0.001) {
            drop1Phase += 2.0 * PI * drop1Freq / sampleRate.toDouble()
            drops += sin(drop1Phase) * drop1Env
            drop1Env *= 0.9915
        }
        if (drop2Env > 0.001) {
            drop2Phase += 2.0 * PI * drop2Freq / sampleRate.toDouble()
            drops += sin(drop2Phase) * drop2Env
            drop2Env *= 0.9930
        }

        return (rainBedLp2 * 0.95 + brown * 0.48) * swell + drops * 0.45
    }

    private fun nextNightWindSample(): Double {
        val pink = nextPinkCore()
        val timeSec = sampleCursor.toDouble() / sampleRate.toDouble()
        val lfo = 0.5 + 0.5 * sin(2.0 * PI * 0.065 * timeSec)
        val lfo2 = 0.5 + 0.5 * sin(2.0 * PI * 0.115 * timeSec + 1.4)
        val gust = 0.35 + 0.65 * (0.65 * lfo + 0.35 * lfo2)
        val cutoffAlpha = 0.045 + 0.115 * gust

        windLp1 += cutoffAlpha * (pink - windLp1)
        windLp2 += cutoffAlpha * (windLp1 - windLp2)
        return windLp2 * (1.2 + 0.9 * gust)
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 22_050
    }
}
