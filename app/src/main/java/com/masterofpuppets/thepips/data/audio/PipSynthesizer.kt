package com.masterofpuppets.thepips.data.audio

import com.masterofpuppets.thepips.domain.model.Pip
import kotlin.math.sin

object PipSynthesizer {

    const val DEFAULT_SAMPLE_RATE = 44_100
    const val PADDING_MS = 50
    private const val FADE_DURATION_MS = 3

    /**
     * Generates a 16-bit mono PCM buffer for [pip], or null when all slot durations are 0 ms.
     */
    fun synthesize(pip: Pip, sampleRate: Int = DEFAULT_SAMPLE_RATE): ShortArray? {
        require(sampleRate > 0) { "sampleRate must be positive" }

        val totalSamples = pip.slots.sumOf { slot ->
            (sampleRate * slot.durationMs.coerceAtLeast(0)) / 1000
        }
        if (totalSamples == 0) return null

        // 50ms of trailing silence flushes the hardware audio buffer cleanly.
        val paddingSamples = (sampleRate * PADDING_MS) / 1000
        val audioBuffer = ShortArray(totalSamples + paddingSamples)
        val volume = pip.globalVolume.coerceIn(0f, 1f).toDouble()
        val maxFadeSamples = (sampleRate * FADE_DURATION_MS) / 1000
        var currentIndex = 0

        for (slot in pip.slots) {
            val durationMs = slot.durationMs.coerceAtLeast(0)
            val freq = slot.frequencyHz.coerceAtLeast(0)
            val samplesForSlot = (sampleRate * durationMs) / 1000
            if (samplesForSlot == 0) continue

            val fadeSamples = minOf(maxFadeSamples, samplesForSlot / 2)

            for (i in 0 until samplesForSlot) {
                var sample = if (freq > 0) {
                    sin(2.0 * Math.PI * freq * (i.toDouble() / sampleRate)) * Short.MAX_VALUE * volume
                } else {
                    0.0
                }

                // Smooth envelope ends to avoid audible clicks/pops.
                if (freq > 0 && fadeSamples > 0) {
                    if (i < fadeSamples) {
                        sample *= i.toDouble() / fadeSamples
                    } else if (i >= samplesForSlot - fadeSamples) {
                        sample *= (samplesForSlot - i).toDouble() / fadeSamples
                    }
                }

                val clamped = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                audioBuffer[currentIndex++] = clamped.toShort()
            }
        }

        return audioBuffer
    }
}
