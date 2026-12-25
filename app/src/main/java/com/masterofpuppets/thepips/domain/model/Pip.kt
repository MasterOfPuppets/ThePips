package com.masterofpuppets.thepips.domain.model

data class PipSlot(
    val frequencyHz: Int = 0,
    val durationMs: Int = 0
)

data class Pip(
    val id: Long = 0,
    val name: String,
    val isActive: Boolean = true,
    val globalVolume: Float = 1.0f,
    /** Fade-in/out length of each tone in ms; null picks one from the tone frequency. */
    val fadeMs: Int? = null,
    val slots: List<PipSlot> = List(SLOT_COUNT) { PipSlot() }
) {
    init {
        require(slots.size == SLOT_COUNT) {
            "Pip must contain exactly $SLOT_COUNT slots (got ${slots.size})"
        }
    }

    val hasValidDuration: Boolean
        get() = slots.any { it.durationMs > 0 }

    companion object {
        const val SLOT_COUNT = 8
        const val MAX_FADE_MS = 100
    }
}