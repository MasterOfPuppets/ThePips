package com.masterofpuppets.thepips.data.audio

import com.masterofpuppets.thepips.domain.model.Pip
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object PipSynthesizer {

    const val DEFAULT_SAMPLE_RATE = 44_100
    const val PADDING_MS = 50
    private const val FADE_CYCLES = 3
    private const val MIN_FADE_MS = 8
    private const val MAX_FADE_MS = 25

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
        var currentIndex = 0

        for (slot in pip.slots) {
            val durationMs = slot.durationMs.coerceAtLeast(0)
            val freq = slot.frequencyHz.coerceAtLeast(0)
            val samplesForSlot = (sampleRate * durationMs) / 1000
            if (samplesForSlot == 0) continue

            val fadeSamples = fadeSamplesFor(pip.fadeMs, freq, samplesForSlot, sampleRate)

            for (i in 0 until samplesForSlot) {
                var sample = if (freq > 0) {
                    sin(2.0 * Math.PI * freq * (i.toDouble() / sampleRate)) * Short.MAX_VALUE * volume
                } else {
                    0.0
                }

                // Smooth envelope ends to avoid audible clicks/pops.
                if (freq > 0 && fadeSamples > 0) {
                    if (i < fadeSamples) {
                        sample *= raisedCosine(i.toDouble() / fadeSamples)
                    } else if (i >= samplesForSlot - fadeSamples) {
                        sample *= raisedCosine((samplesForSlot - i).toDouble() / fadeSamples)
                    }
                }

                val clamped = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                audioBuffer[currentIndex++] = clamped.toShort()
            }
        }

        return audioBuffer
    }

    /**
     * An explicit [fadeMs] is limited only by half the slot. In automatic mode (null), low tones
     * get longer fades, as a ramp shorter than a few cycles is heard as a click, capped at a
     * quarter of the slot so short pips keep a steady section.
     */
    private fun fadeSamplesFor(fadeMs: Int?, freq: Int, samplesForSlot: Int, sampleRate: Int): Int {
        if (freq <= 0) return 0
        if (fadeMs != null) {
            return (sampleRate * fadeMs.coerceIn(0, Pip.MAX_FADE_MS) / 1000)
                .coerceAtMost(samplesForSlot / 2)
        }
        val minFade = sampleRate * MIN_FADE_MS / 1000
        val maxFade = sampleRate * MAX_FADE_MS / 1000
        return (FADE_CYCLES * sampleRate / freq)
            .coerceIn(minFade, maxFade)
            .coerceAtMost(samplesForSlot / 4)
    }

    /** Maps linear progress 0..1 to a gain curve with zero slope at both ends. */
    private fun raisedCosine(progress: Double): Double = 0.5 * (1.0 - cos(PI * progress))
}
