package com.masterofpuppets.thepips.domain.scheduling

import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.domain.model.PipSlot
import com.masterofpuppets.thepips.domain.model.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class NextPipCalculatorTest {

    private fun testSlots(durationMs: Int = 100): List<PipSlot> =
        listOf(PipSlot(frequencyHz = 1000, durationMs = durationMs)) +
            List(Pip.SLOT_COUNT - 1) { PipSlot() }

    private fun pipSchedule(
        scheduleId: Long = 1L,
        pipId: Long = 1L,
        isEnabled: Boolean = true,
        minuteMask: Long = 1L,
        daysOfWeekMask: Int = Schedule.ALL_DAYS_MASK,
        startHour: Int = 0,
        endHour: Int = 23,
        active: Boolean = true,
        slotDurationMs: Int = 100
    ) = PipSchedule(
        schedule = Schedule(
            id = scheduleId,
            pipId = pipId,
            isEnabled = isEnabled,
            minuteMask = minuteMask,
            daysOfWeekMask = daysOfWeekMask,
            startHour = startHour,
            endHour = endHour
        ),
        pip = Pip(
            id = pipId,
            name = "pip-$pipId",
            isActive = active,
            slots = testSlots(slotDurationMs)
        )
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
    fun `respects inclusive hour window`() {
        val schedule = pipSchedule(startHour = 8, endHour = 10)
        // At 10:30, 10:00 has passed; next match is tomorrow at 08:00.
        assertEquals(
            LocalDateTime.of(2026, 12, 8, 8, 0),
            NextPipCalculator.nextOccurrence(monday1030, listOf(schedule))
        )
        // With half-hours enabled, 10:30 still matches because endHour=10 covers 10:00..10:59.
        val halfHourSchedule = pipSchedule(
            minuteMask = 1L or (1L shl 30),
            startHour = 8,
            endHour = 10
        )
        assertEquals(
            LocalDateTime.of(2026, 12, 7, 10, 30),
            NextPipCalculator.nextOccurrence(
                LocalDateTime.of(2026, 12, 7, 10, 15),
                listOf(halfHourSchedule)
            )
        )
    }

    @Test
    fun `overnight window ties post-midnight hours to previous day of week`() {
        // Bit 4 = Friday only, 22:00 through 02:59 overnight shift.
        val fridayOvernight = pipSchedule(
            daysOfWeekMask = 1 shl 4,
            startHour = 22,
            endHour = 2
        )

        // Friday 00:30 (2026-12-11) belongs to Thursday night -> must NOT fire at Friday 01:00,
        // must wait until Friday 22:00.
        val friday0030 = LocalDateTime.of(2026, 12, 11, 0, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 11, 22, 0),
            NextPipCalculator.nextOccurrence(friday0030, listOf(fridayOvernight))
        )

        // Friday 23:30 continues into Saturday 00:00..02:00.
        val friday2330 = LocalDateTime.of(2026, 12, 11, 23, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 12, 0, 0),
            NextPipCalculator.nextOccurrence(friday2330, listOf(fridayOvernight))
        )

        // Saturday 02:30 has passed 02:00; next match is next Friday 22:00 (2026-12-18).
        val saturday0230 = LocalDateTime.of(2026, 12, 12, 2, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 18, 22, 0),
            NextPipCalculator.nextOccurrence(saturday0230, listOf(fridayOvernight))
        )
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
            listOf(pipSchedule(), pipSchedule(scheduleId = 2L, minuteMask = 1L shl 45))
        )
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 45), next)
    }

    @Test
    fun `ignores inactive pips, disabled schedules, zero-duration pips, and impossible masks`() {
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(active = false))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(isEnabled = false))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(slotDurationMs = 0))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(daysOfWeekMask = 0))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, listOf(pipSchedule(minuteMask = 0L))))
        assertNull(NextPipCalculator.nextOccurrence(monday1030, emptyList()))
    }

    @Test
    fun `findMatch prefers narrower schedule over broader schedule and tie-breaks by id`() {
        val broadHourly = pipSchedule(scheduleId = 1L, pipId = 1L) // 168 matches/week
        val weekdayNoon = pipSchedule(
            scheduleId = 2L,
            pipId = 2L,
            daysOfWeekMask = 0b0011111, // Mon..Fri
            startHour = 12,
            endHour = 12
        ) // 5 matches/week

        val mondayNoon = LocalDateTime.of(2026, 12, 7, 12, 0)
        assertEquals(
            weekdayNoon,
            NextPipCalculator.findMatch(mondayNoon, listOf(broadHourly, weekdayNoon))
        )

        // Equal specificity falls back to lowest scheduleId regardless of list order.
        val tieLate = pipSchedule(scheduleId = 10L, pipId = 10L, startHour = 12, endHour = 12)
        val tieEarly = pipSchedule(scheduleId = 3L, pipId = 3L, startHour = 12, endHour = 12)
        assertEquals(
            tieEarly,
            NextPipCalculator.findMatch(mondayNoon, listOf(tieLate, tieEarly))
        )
    }
}
