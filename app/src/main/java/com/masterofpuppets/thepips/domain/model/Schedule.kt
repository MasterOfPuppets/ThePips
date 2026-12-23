package com.masterofpuppets.thepips.domain.model

data class Schedule(
    val id: Long = 0,
    val pipId: Long,
    val isEnabled: Boolean = true,
    // Bit 0 to 59 represents each minute of the hour. Default 1L means bit 0 (Top of the hour).
    val minuteMask: Long = 1L,
    // Bits 0 to 6 represent Mon to Sun. Default 127 (binary 01111111) means all 7 days.
    val daysOfWeekMask: Int = 127,
    // 0 to 23 (inclusive, from startHour:00)
    val startHour: Int = 0,
    // 0 to 23 (inclusive, through endHour:59)
    val endHour: Int = 23
) {
    /**
     * Number of minutes per week matched by this schedule. Smaller values mean a narrower,
     * higher-priority rule when two schedules match the exact same minute.
     */
    val weeklyMatchingMinutes: Int
        get() {
            val activeMinutes = (minuteMask and VALID_MINUTES_MASK).countOneBits()
            val activeDays = (daysOfWeekMask and ALL_DAYS_MASK).countOneBits()
            val activeHours = if (startHour <= endHour) {
                (endHour - startHour + 1).coerceAtLeast(0)
            } else {
                (24 - startHour + endHour + 1).coerceAtLeast(0)
            }
            return activeMinutes * activeDays * activeHours
        }

    /**
     * Evaluates if the given time matches this schedule's rules.
     *
     * For overnight windows ([startHour] > [endHour], e.g. 22:00 to 02:59), hours after midnight
     * (`0..endHour`) belong to the overnight window started on the previous day of the week.
     *
     * @param minute Current minute (0-59)
     * @param dayOfWeek Current day of the week (0=Mon, 1=Tue, ..., 6=Sun)
     * @param hour Current hour (0-23)
     */
    fun isMatch(minute: Int, dayOfWeek: Int, hour: Int): Boolean {
        if (!isEnabled) return false
        if (minute !in 0..59 || dayOfWeek !in 0..6 || hour !in 0..23) return false

        val isMinuteMatch = (minuteMask and (1L shl minute)) != 0L
        if (!isMinuteMatch) return false

        return if (startHour <= endHour) {
            val isDayMatch = (daysOfWeekMask and (1 shl dayOfWeek)) != 0
            isDayMatch && hour in startHour..endHour
        } else {
            when {
                hour >= startHour -> (daysOfWeekMask and (1 shl dayOfWeek)) != 0
                hour <= endHour -> {
                    val previousDay = (dayOfWeek + 6) % 7
                    (daysOfWeekMask and (1 shl previousDay)) != 0
                }
                else -> false
            }
        }
    }

    companion object {
        const val ALL_DAYS_MASK = 0x7F
        private const val VALID_MINUTES_MASK = (1L shl 60) - 1L
    }
}