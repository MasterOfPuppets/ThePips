package com.masterofpuppets.thepips.domain.scheduling

import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.domain.model.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class NextPipCalculatorTest {

    private fun pipSchedule(
        minuteMask: Long = 1L,
        daysOfWeekMask: Int = 127,
        startHour: Int = 0,
        endHour: Int = 23,
        active: Boolean = true
    ) = PipSchedule(
        schedule = Schedule(
            pipId = 1,
            minuteMask = minuteMask,
            daysOfWeekMask = daysOfWeekMask,
            startHour = startHour,
            endHour = endHour
        ),
        pip = Pip(id = 1, name = "test", isActive = active)
    )

    // 2026-12-07 is a Monday.
    private val monday1030 = LocalDateTime.of(2026, 12, 7, 10, 30, 15)

    @Test
    fun `top of the hour schedule fires at next full hour`() {
        val next = NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule()))
        assertEquals(LocalDateTime.of(2026, 12, 7, 11, 0), next)
    }

    @Test
    fun `current minute is never returned again`() {
        val at1100 = LocalDateTime.of(2026, 12, 7, 11, 0, 0, 5_000_000)
        val next = NextPipCalculator.nextOccurrence(at1100, listOf(pipSchedule()))
        assertEquals(LocalDateTime.of(2026, 12, 7, 12, 0), next)
    }

    @Test
    fun `respects hour window`() {
        val next = NextPipCalculator.nextOccurrence(
            monday1030,
            listOf(pipSchedule(startHour = 8, endHour = 10))
        )
        assertEquals(LocalDateTime.of(2026, 12, 8, 8, 0), next)
    }

    @Test
    fun `respects days of week`() {
        // Bit 6 = Sunday only.
        val next = NextPipCalculator.nextOccurrence(
            monday1030,
            listOf(pipSchedule(daysOfWeekMask = 1 shl 6))
        )
        assertEquals(LocalDateTime.of(2026, 12, 13, 0, 0), next)
    }

    @Test
    fun `picks the earliest of several schedules`() {
        val next = NextPipCalculator.nextOccurrence(
            monday1030,
            listOf(pipSchedule(), pipSchedule(minuteMask = 1L shl 45))
        )
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 45), next)
    }

    @Test
    fun `ignores inactive pips and impossible schedules`() {
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(active = false))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(daysOfWeekMask = 0))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, emptyList()))
    }

    @Test
    fun `findMatch uses the given minute`() {
        val schedules = listOf(pipSchedule())
        assertEquals(schedules[0], NextPipCalculator.findMatch(LocalDateTime.of(2026, 12, 7, 11, 0), schedules))
        assertNull(NextPipCalculator.findMatch(LocalDateTime.of(2026, 12, 7, 11, 1), schedules))
    }
}
