package com.masterofpuppets.thepips.data.audio

import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PipSynthesizerTest {

    @Test
    fun `returns null when all slot durations are zero`() {
        val silentPip = Pip(name = "Empty")
        assertNull(PipSynthesizer.synthesize(silentPip))
    }

    @Test
    fun `synthesizes exact sample count including trailing padding and scales by volume`() {
        val sampleRate = 10_000
        val slots = listOf(
            PipSlot(frequencyHz = 1000, durationMs = 100),
            PipSlot(frequencyHz = 0, durationMs = 50)
        ) + List(Pip.SLOT_COUNT - 2) { PipSlot() }

        val fullVolume = PipSynthesizer.synthesize(
            Pip(name = "Full", globalVolume = 1.0f, slots = slots),
            sampleRate = sampleRate
        )
        val halfVolume = PipSynthesizer.synthesize(
            Pip(name = "Half", globalVolume = 0.5f, slots = slots),
            sampleRate = sampleRate
        )

        assertNotNull(fullVolume)
        assertNotNull(halfVolume)

        // (100ms + 50ms + 50ms padding) at 10kHz = 2000 samples
        assertEquals(2000, fullVolume!!.size)
        assertEquals(0, fullVolume[0].toInt()) // Fade-in starts at 0 to prevent clicks

        val fullPeak = fullVolume.take(1000).maxOf { abs(it.toInt()) }
        val halfPeak = halfVolume!!.take(1000).maxOf { abs(it.toInt()) }
        assertTrue(fullPeak > 30_000)
        assertTrue(halfPeak in 15_000..17_000)

        // Silence slot + trailing padding must be strictly zero
        assertTrue(fullVolume.drop(1000).all { it.toInt() == 0 })
    }

    @Test
    fun `low tones ramp gradually at both ends`() {
        val slots = listOf(PipSlot(frequencyHz = 300, durationMs = 100)) +
            List(Pip.SLOT_COUNT - 1) { PipSlot() }
        val buffer = PipSynthesizer.synthesize(Pip(name = "Low", slots = slots))!!

        val toneSamples = 4410
        val edge = 88 // 2ms, where the fade should still be nearly silent
        val limit = Short.MAX_VALUE / 5
        val start = buffer.take(edge)
        val end = buffer.slice(toneSamples - edge until toneSamples)

        assertTrue(start.all { abs(it.toInt()) < limit })
        assertTrue(end.all { abs(it.toInt()) < limit })
        assertTrue(buffer.maxOf { abs(it.toInt()) } > 32_000)
    }

    @Test
    fun `manual fade changes the ramp and is limited to half the slot`() {
        val slots = listOf(PipSlot(frequencyHz = 1000, durationMs = 100)) +
            List(Pip.SLOT_COUNT - 1) { PipSlot() }
        fun synth(fadeMs: Int?) =
            PipSynthesizer.synthesize(Pip(name = "Fade", fadeMs = fadeMs, slots = slots))!!
        fun ShortArray.peakOfFirst(samples: Int) = take(samples).maxOf { abs(it.toInt()) }

        val twoMs = 88
        assertTrue(synth(0).peakOfFirst(twoMs) > 32_000)
        assertTrue(synth(40).peakOfFirst(twoMs) < 1_000)
        assertTrue(synth(100).contentEquals(synth(50)))
    }
}
