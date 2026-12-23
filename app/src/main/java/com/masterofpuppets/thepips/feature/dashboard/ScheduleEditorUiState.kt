package com.masterofpuppets.thepips.feature.dashboard

import com.masterofpuppets.thepips.domain.model.Schedule

data class ScheduleEditorUiState(
    val scheduleId: Long? = null,
    val selectedPipId: Long? = null,
    val isEnabled: Boolean = true,
    val daysOfWeekMask: Int = Schedule.ALL_DAYS_MASK,
    val minutesMask: Long = 1L,
    val startHour: Int = 0,
    val endHour: Int = 23,
    val isLoading: Boolean = false,
    val isSaveSuccessful: Boolean = false,
    val hasUnsavedChanges: Boolean = false
) {
    val canSave: Boolean
        get() = selectedPipId != null && daysOfWeekMask != 0 && minutesMask != 0L
}