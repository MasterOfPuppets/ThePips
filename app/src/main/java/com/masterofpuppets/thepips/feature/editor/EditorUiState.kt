package com.masterofpuppets.thepips.feature.editor

import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSlot

data class EditorUiState(
    val isLoading: Boolean = false,
    val pipId: Long? = null,
    val name: String = "",
    val isActive: Boolean = true,
    val globalVolume: Float = 1.0f,
    val fadeMs: Int? = null,
    val slots: List<PipSlot> = List(Pip.SLOT_COUNT) { PipSlot() },
    val isSaveSuccessful: Boolean = false,
    val hasUnsavedChanges: Boolean = false
) {
    val hasValidDuration: Boolean
        get() = slots.any { it.durationMs > 0 }

    val canSave: Boolean
        get() = name.isNotBlank() && hasValidDuration
}