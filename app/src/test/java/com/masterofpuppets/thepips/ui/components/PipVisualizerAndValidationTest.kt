package com.masterofpuppets.thepips.ui.components

import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSlot
import com.masterofpuppets.thepips.feature.dashboard.ScheduleEditorUiState
import com.masterofpuppets.thepips.feature.editor.EditorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PipVisualizerAndValidationTest {

    @Test
    fun `computeSlotWidths enforces minimum width without overflowing available width`() {
        // 1 long slot (900ms) + 5 tiny slots (10ms) inside a narrow 60px container with minWidth=8px
        val durations = listOf(900, 10, 10, 10, 10, 10, 0, 0)
        val widths = computeSlotWidths(durations = durations, availableWidth = 60f, minWidthPx = 8f)

        assertEquals(60f, widths.sum(), 0.01f)
        for (i in 0..5) {
            assertTrue("Active slot $i width=${widths[i]} must be >= 8", widths[i] >= 7.99f)
        }
        assertTrue(widths[0] > widths[1])
        assertEquals(0f, widths[6], 0f)
        assertEquals(0f, widths[7], 0f)
    }

    @Test
    fun `computeSlotWidths shrinks minimum evenly when container is narrower than minWidth times slots`() {
        val durations = List(8) { 100 }
        val widths = computeSlotWidths(durations = durations, availableWidth = 24f, minWidthPx = 8f)

        assertEquals(24f, widths.sum(), 0.01f)
        assertTrue(widths.all { abs(it - 3f) < 0.01f })
    }

    @Test
    fun `editor states reject empty durations or empty day masks`() {
        val emptySlotsState = EditorUiState(name = "Silent")
        assertFalse(emptySlotsState.canSave)

        val validPipState = EditorUiState(
            name = "Valid",
            slots = listOf(PipSlot(1000, 100)) + List(Pip.SLOT_COUNT - 1) { PipSlot() }
        )
        assertTrue(validPipState.canSave)

        assertFalse(ScheduleEditorUiState(selectedPipId = 1L, daysOfWeekMask = 0, minutesMask = 1L).canSave)
        assertFalse(ScheduleEditorUiState(selectedPipId = 1L, daysOfWeekMask = 1, minutesMask = 0L).canSave)
        assertFalse(ScheduleEditorUiState(selectedPipId = null, daysOfWeekMask = 1, minutesMask = 1L).canSave)
        assertTrue(ScheduleEditorUiState(selectedPipId = 1L, daysOfWeekMask = 1, minutesMask = 1L).canSave)
    }
}
