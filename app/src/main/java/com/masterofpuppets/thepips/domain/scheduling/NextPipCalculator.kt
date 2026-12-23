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

    private val priorityComparator: Comparator<PipSchedule> =
        compareBy<PipSchedule> { it.schedule.weeklyMatchingMinutes }
            .thenBy { it.schedule.id }

    /**
     * Returns the first minute strictly after [after] (truncated to the minute) that matches
     * any enabled schedule whose pip is active and has non-zero duration, or null if none can match.
     */
    fun nextOccurrence(after: LocalDateTime, schedules: List<PipSchedule>): LocalDateTime? {
        val active = schedules
            .filter { it.isRunnable }
            .map { it.schedule }
        if (active.isEmpty()) return null

        var candidate = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        repeat(MAX_LOOKAHEAD_MINUTES) {
            if (active.any { it.isMatch(candidate) }) return candidate
            candidate = candidate.plusMinutes(1)
        }
        return null
    }

    /**
     * Returns the highest-priority active schedule matching the given minute, if any.
     * More specific schedules (fewer matching minutes per week) take precedence over broader
     * schedules, with lower schedule IDs breaking ties deterministically.
     */
    fun findMatch(at: LocalDateTime, schedules: List<PipSchedule>): PipSchedule? =
        schedules
            .asSequence()
            .filter { it.isRunnable && it.schedule.isMatch(at) }
            .minWithOrNull(priorityComparator)

    private val PipSchedule.isRunnable: Boolean
        get() = pip.isActive && pip.hasValidDuration && schedule.isEnabled

    private fun Schedule.isMatch(at: LocalDateTime): Boolean =
        isMatch(minute = at.minute, dayOfWeek = at.dayOfWeek.value - 1, hour = at.hour)
}
