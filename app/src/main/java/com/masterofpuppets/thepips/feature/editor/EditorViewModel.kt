package com.masterofpuppets.thepips.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.thepips.core.navigation.EditorRoutes
import com.masterofpuppets.thepips.domain.audio.PipAudioPlayer
import com.masterofpuppets.thepips.domain.model.DefaultPipPresets
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipPreset
import com.masterofpuppets.thepips.domain.model.PipSlot
import com.masterofpuppets.thepips.domain.repository.PipRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val pipRepository: PipRepository,
    private val pipAudioPlayer: PipAudioPlayer,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var originalState = EditorUiState()

    val availablePresets: List<PipPreset> = DefaultPipPresets.presets

    init {
        val pipId = savedStateHandle.get<Long>(EditorRoutes.ARG_PIP_ID)?.takeIf { it > 0L }
        loadPip(pipId)
    }

    private fun loadPip(id: Long?) {
        if (id == null) {
            val defaultState = EditorUiState()
            _uiState.value = defaultState
            originalState = defaultState
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val pip = pipRepository.getPipById(id)
            if (pip != null) {
                val loadedState = EditorUiState(
                    isLoading = false,
                    pipId = pip.id,
                    name = pip.name,
                    isActive = pip.isActive,
                    globalVolume = pip.globalVolume,
                    fadeMs = pip.fadeMs,
                    slots = pip.slots
                )
                _uiState.value = loadedState
                originalState = loadedState
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun checkForUnsavedChanges(currentState: EditorUiState): Boolean =
        currentState.name != originalState.name ||
            currentState.isActive != originalState.isActive ||
            currentState.globalVolume != originalState.globalVolume ||
            currentState.fadeMs != originalState.fadeMs ||
            currentState.slots != originalState.slots

    private fun updateFormState(transform: (EditorUiState) -> EditorUiState) {
        _uiState.update { state ->
            val newState = transform(state)
            newState.copy(hasUnsavedChanges = checkForUnsavedChanges(newState))
        }
    }

    fun onNameChange(newName: String) {
        updateFormState { it.copy(name = newName) }
    }

    fun onActiveChange(isActive: Boolean) {
        updateFormState { it.copy(isActive = isActive) }
    }

    fun onVolumeChange(newVolume: Float) {
        updateFormState { it.copy(globalVolume = newVolume.coerceIn(0f, 1f)) }
    }

    /** Null selects the automatic fade. */
    fun onFadeChange(fadeMs: Int?) {
        updateFormState { it.copy(fadeMs = fadeMs?.coerceIn(0, Pip.MAX_FADE_MS)) }
    }

    fun onSlotChange(index: Int, frequencyHz: Int, durationMs: Int) {
        if (index !in 0 until Pip.SLOT_COUNT) return
        updateFormState { state ->
            val updatedSlots = state.slots.toMutableList()
            updatedSlots[index] = PipSlot(
                frequencyHz = frequencyHz.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0)
            )
            state.copy(slots = updatedSlots)
        }
    }

    fun applyPreset(preset: PipPreset) {
        updateFormState { it.copy(slots = preset.slots) }
    }

    fun resetToDefaults() {
        updateFormState {
            it.copy(
                slots = List(Pip.SLOT_COUNT) { PipSlot() },
                globalVolume = 1.0f,
                fadeMs = null
            )
        }
    }

    fun playTest() {
        val currentState = _uiState.value
        val tempPip = Pip(
            id = currentState.pipId ?: 0L,
            name = currentState.name.ifBlank { "Test" },
            isActive = currentState.isActive,
            globalVolume = currentState.globalVolume,
            fadeMs = currentState.fadeMs,
            slots = currentState.slots
        )
        pipAudioPlayer.playPreview(tempPip)
    }

    fun savePip() {
        val currentState = _uiState.value
        if (!currentState.canSave) return

        val pip = Pip(
            id = currentState.pipId ?: 0L,
            name = currentState.name.trim(),
            isActive = currentState.isActive,
            globalVolume = currentState.globalVolume,
            fadeMs = currentState.fadeMs,
            slots = currentState.slots
        )

        viewModelScope.launch {
            if (pip.id == 0L) {
                pipRepository.insertPip(pip)
            } else {
                pipRepository.updatePip(pip)
            }
            originalState = _uiState.value.copy(
                pipId = if (pip.id == 0L) null else pip.id,
                hasUnsavedChanges = false
            )
            _uiState.update { it.copy(isSaveSuccessful = true, hasUnsavedChanges = false) }
        }
    }

    fun resetSaveState() {
        _uiState.update { it.copy(isSaveSuccessful = false) }
    }

    override fun onCleared() {
        super.onCleared()
        pipAudioPlayer.stopPreview()
    }
}