package com.masterofpuppets.thepips.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.thepips.domain.audio.PipAudioPlayer
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.domain.repository.AppPreferencesRepository
import com.masterofpuppets.thepips.domain.repository.PipRepository
import com.masterofpuppets.thepips.feature.background.PipAlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val pipRepository: PipRepository,
    private val pipAudioPlayer: PipAudioPlayer,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val pipAlarmScheduler: PipAlarmScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    val isMasterSwitchOn: StateFlow<Boolean> = appPreferencesRepository.isGlobalPipsEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val nextPipAtMs: StateFlow<Long?> = appPreferencesRepository.nextPipAtMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastPipAtMs: StateFlow<Long?> = appPreferencesRepository.lastPipAtMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        observeSchedules()
        observePips()
    }

    private fun observeSchedules() {
        pipRepository.getAllSchedules()
            .onEach { schedulesList ->
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        schedules = schedulesList
                    )
                }
            }
            .catch {
                _uiState.update { currentState ->
                    currentState.copy(isLoading = false)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observePips() {
        pipRepository.getAllPips()
            .onEach { pipsList ->
                _uiState.update { currentState ->
                    currentState.copy(
                        hasPips = pipsList.isNotEmpty()
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun toggleMasterSwitch(isOn: Boolean) {
        viewModelScope.launch {
            // ThePipsApplication.keepAlarmInSync observes isGlobalPipsEnabled and reschedules once.
            appPreferencesRepository.setGlobalPipsEnabled(isOn)
        }
    }

    fun onExactAlarmPermissionGranted() {
        viewModelScope.launch {
            if (appPreferencesRepository.isGlobalPipsEnabled.first()) {
                pipAlarmScheduler.reschedule()
            } else {
                appPreferencesRepository.setGlobalPipsEnabled(true)
            }
        }
    }

    fun toggleScheduleEnabled(pipSchedule: PipSchedule, isEnabled: Boolean) {
        viewModelScope.launch {
            pipRepository.updateSchedule(pipSchedule.schedule.copy(isEnabled = isEnabled))
        }
    }

    fun deleteSchedule(schedule: PipSchedule) {
        viewModelScope.launch {
            pipRepository.deleteSchedule(schedule.schedule)
        }
    }

    fun playPip(pip: Pip) {
        pipAudioPlayer.playPreview(pip)
    }

    override fun onCleared() {
        super.onCleared()
        pipAudioPlayer.stopPreview()
    }
}