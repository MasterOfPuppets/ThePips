package com.masterofpuppets.thepips.domain.model

enum class PipPresetId {
    GTS,
    SOFT_PIP,
    REVERSE,
    BUSY,
    DOUBLE,
    WARNING
}

data class PipPreset(
    val id: PipPresetId,
    val slots: List<PipSlot>
) {
    init {
        require(slots.size == Pip.SLOT_COUNT) {
            "PipPreset must contain exactly ${Pip.SLOT_COUNT} slots (got ${slots.size})"
        }
    }
}

object DefaultPipPresets {
    val presets: List<PipPreset> = listOf(
        PipPreset(
            id = PipPresetId.GTS,
            slots = slotsOf(
                1000 to 100, 0 to 900, 1000 to 100, 0 to 900,
                1000 to 100, 0 to 900, 1000 to 900, 0 to 0
            )
        ),
        PipPreset(
            id = PipPresetId.SOFT_PIP,
            slots = slotsOf(
                300 to 100, 0 to 0, 0 to 0, 0 to 0,
                0 to 0, 0 to 0, 0 to 0, 0 to 0
            )
        ),
        PipPreset(
            id = PipPresetId.REVERSE,
            slots = slotsOf(
                1000 to 500, 0 to 500, 1000 to 500, 0 to 500,
                1000 to 500, 0 to 500, 1000 to 500, 0 to 0
            )
        ),
        PipPreset(
            id = PipPresetId.BUSY,
            slots = slotsOf(
                425 to 500, 0 to 500, 425 to 500, 0 to 500,
                425 to 500, 0 to 500, 425 to 500, 0 to 0
            )
        ),
        PipPreset(
            id = PipPresetId.DOUBLE,
            slots = slotsOf(
                440 to 100, 0 to 50, 440 to 100, 0 to 0,
                0 to 0, 0 to 0, 0 to 0, 0 to 0
            )
        ),
        PipPreset(
            id = PipPresetId.WARNING,
            slots = slotsOf(
                500 to 500, 600 to 500, 500 to 500, 600 to 500,
                500 to 500, 600 to 500, 500 to 500, 600 to 500
            )
        )
    )

    private fun slotsOf(vararg pairs: Pair<Int, Int>): List<PipSlot> =
        pairs.map { (freq, dur) -> PipSlot(frequencyHz = freq, durationMs = dur) }
}
