package com.masterofpuppets.thepips.domain.scheduling

import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.domain.model.Schedule
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Pure scheduling logic: finds the next wall-clock minute at which an active pip must play.
 */
object NextPipCalculator {

    // One full week (+1 minute) covers every possible combination of minute/hour/day masks.
    private const val MAX_LOOKAHEAD_MINUTES = 7 * 24 * 60 + 1

    /**
     * Returns the first minute strictly after [after] (truncated to the minute) that matches
     * any schedule whose pip is active, or null if no schedule can ever match.
     */
    fun nextOccurrence(after: LocalDateTime, schedules: List<PipSchedule>): LocalDateTime? {
        val active = schedules.filter { it.pip.isActive }.map { it.schedule }
        if (active.isEmpty()) return null

        var candidate = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        repeat(MAX_LOOKAHEAD_MINUTES) {
            if (active.any { it.isMatch(candidate) }) return candidate
            candidate = candidate.plusMinutes(1)
        }
        return null
    }

    /**
     * Returns the first active schedule matching the given minute, if any.
     */
    fun findMatch(at: LocalDateTime, schedules: List<PipSchedule>): PipSchedule? =
        schedules.firstOrNull { it.pip.isActive && it.schedule.isMatch(at) }

    private fun Schedule.isMatch(at: LocalDateTime): Boolean =
        isMatch(minute = at.minute, dayOfWeek = at.dayOfWeek.value - 1, hour = at.hour)
}
