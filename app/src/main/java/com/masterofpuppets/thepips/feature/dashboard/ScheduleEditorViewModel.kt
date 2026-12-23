package com.masterofpuppets.thepips.feature.dashboard

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.thepips.core.navigation.EditorRoutes
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.Schedule
import com.masterofpuppets.thepips.domain.repository.PipRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScheduleEditorViewModel @Inject constructor(
    private val pipRepository: PipRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleEditorUiState())
    val uiState: StateFlow<ScheduleEditorUiState> = _uiState.asStateFlow()

    private var originalState = ScheduleEditorUiState()

    val availablePips: StateFlow<List<Pip>> = pipRepository.getAllPips()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        val scheduleId = savedStateHandle.get<Long>(EditorRoutes.ARG_SCHEDULE_ID)?.takeIf { it > 0L }
        loadSchedule(scheduleId)
    }

    private fun loadSchedule(scheduleId: Long?) {
        if (scheduleId == null) {
            val defaultState = ScheduleEditorUiState()
            _uiState.value = defaultState
            originalState = defaultState
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val schedule = pipRepository.getScheduleById(scheduleId)
            if (schedule != null) {
                val loadedState = ScheduleEditorUiState(
                    isLoading = false,
                    scheduleId = schedule.id,
                    selectedPipId = schedule.pipId,
                    isEnabled = schedule.isEnabled,
                    minutesMask = schedule.minuteMask,
                    daysOfWeekMask = schedule.daysOfWeekMask,
                    startHour = schedule.startHour,
                    endHour = schedule.endHour
                )
                _uiState.value = loadedState
                originalState = loadedState
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun checkForUnsavedChanges(current: ScheduleEditorUiState): Boolean =
        current.selectedPipId != originalState.selectedPipId ||
            current.daysOfWeekMask != originalState.daysOfWeekMask ||
            current.minutesMask != originalState.minutesMask ||
            current.startHour != originalState.startHour ||
            current.endHour != originalState.endHour

    private fun updateFormState(transform: (ScheduleEditorUiState) -> ScheduleEditorUiState) {
        _uiState.update { state ->
            val updated = transform(state)
            updated.copy(hasUnsavedChanges = checkForUnsavedChanges(updated))
        }
    }

    fun onPipSelected(pipId: Long) {
        updateFormState { it.copy(selectedPipId = pipId) }
    }

    fun toggleDay(dayIndex: Int) {
        if (dayIndex !in 0..6) return
        updateFormState { state ->
            state.copy(daysOfWeekMask = state.daysOfWeekMask xor (1 shl dayIndex))
        }
    }

    fun toggleMinute(minute: Int) {
        if (minute !in 0..59) return
        updateFormState { state ->
            state.copy(minutesMask = state.minutesMask xor (1L shl minute))
        }
    }

    fun applyMinutePresetTopHour() {
        updateFormState { it.copy(minutesMask = 1L) }
    }

    fun applyMinutePresetHalfHours() {
        updateFormState { it.copy(minutesMask = 1L or (1L shl 30)) }
    }

    fun applyMinutePresetQuarters() {
        updateFormState {
            it.copy(minutesMask = 1L or (1L shl 15) or (1L shl 30) or (1L shl 45))
        }
    }

    fun onStartHourChanged(hour: Int) {
        if (hour !in 0..23) return
        updateFormState { it.copy(startHour = hour) }
    }

    fun onEndHourChanged(hour: Int) {
        if (hour !in 0..23) return
        updateFormState { it.copy(endHour = hour) }
    }

    fun saveSchedule() {
        val currentState = _uiState.value
        if (!currentState.canSave) return
        val pipId = currentState.selectedPipId ?: return

        val schedule = Schedule(
            id = currentState.scheduleId ?: 0L,
            pipId = pipId,
            isEnabled = currentState.isEnabled,
            minuteMask = currentState.minutesMask,
            daysOfWeekMask = currentState.daysOfWeekMask,
            startHour = currentState.startHour,
            endHour = currentState.endHour
        )

        viewModelScope.launch {
            if (schedule.id == 0L) {
                pipRepository.insertSchedule(schedule)
            } else {
                pipRepository.updateSchedule(schedule)
            }
            originalState = _uiState.value.copy(hasUnsavedChanges = false)
            _uiState.update { it.copy(isSaveSuccessful = true, hasUnsavedChanges = false) }
        }
    }

    fun resetSaveState() {
        _uiState.update { it.copy(isSaveSuccessful = false) }
    }
}