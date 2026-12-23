package com.masterofpuppets.thepips.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.masterofpuppets.thepips.domain.model.Pip

private const val MAX_FREQUENCY = 3000f

@Composable
fun PipVisualizer(
    frequencies: List<Int>,
    durations: List<Int>,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val silenceColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textStyle = MaterialTheme.typography.labelSmall

    val textMeasurer = rememberTextMeasurer()
    val slotCount = minOf(frequencies.size, durations.size, Pip.SLOT_COUNT)

    // Pre-measure slot number labels once per typography change rather than on every Canvas draw.
    val measuredLabels = remember(textMeasurer, textStyle, slotCount, showLabels) {
        if (!showLabels) {
            emptyList()
        } else {
            (1..slotCount).map { slotNumber ->
                textMeasurer.measure(slotNumber.toString(), textStyle)
            }
        }
    }

    Canvas(modifier = modifier) {
        val minWidthPx = 4.dp.toPx()
        val minHeightPx = 8.dp.toPx()
        val gapPx = 2.dp.toPx()
        val silenceLineHeightPx = 2.dp.toPx()

        val labelSpacePx = if (showLabels) 20.dp.toPx() else 0f
        val drawingHeight = (size.height - labelSpacePx).coerceAtLeast(silenceLineHeightPx)

        val activeDurations = durations.take(slotCount)
        val activeSlotsCount = activeDurations.count { it > 0 }

        if (activeSlotsCount == 0) {
            drawRect(
                color = silenceColor,
                topLeft = Offset(0f, drawingHeight - silenceLineHeightPx),
                size = Size(size.width, silenceLineHeightPx)
            )
            return@Canvas
        }

        val totalGapSpace = gapPx * (activeSlotsCount - 1).coerceAtLeast(0)
        val availableWidth = (size.width - totalGapSpace).coerceAtLeast(0f)
        val slotWidths = computeSlotWidths(
            durations = activeDurations,
            availableWidth = availableWidth,
            minWidthPx = minWidthPx
        )

        var currentX = 0f

        for (i in 0 until slotCount) {
            val dur = activeDurations[i]
            if (dur <= 0) continue

            val drawWidth = slotWidths[i]
            val freq = frequencies[i]

            if (freq > 0) {
                val calculatedHeight = (freq.toFloat() / MAX_FREQUENCY) * drawingHeight
                val effectiveMinHeight = minOf(minHeightPx, drawingHeight)
                val drawHeight = calculatedHeight.coerceIn(effectiveMinHeight, drawingHeight)
                val topY = drawingHeight - drawHeight

                drawRect(
                    color = primaryColor,
                    topLeft = Offset(currentX, topY),
                    size = Size(drawWidth, drawHeight)
                )
            } else {
                val topY = drawingHeight - silenceLineHeightPx
                drawRect(
                    color = silenceColor,
                    topLeft = Offset(currentX, topY),
                    size = Size(drawWidth, silenceLineHeightPx)
                )
            }

            if (showLabels) {
                val textLayoutResult = measuredLabels[i]
                if (drawWidth >= textLayoutResult.size.width) {
                    val textX = currentX + (drawWidth - textLayoutResult.size.width) / 2f
                    val textY = drawingHeight + 4.dp.toPx()

                    drawText(
                        textMeasurer = textMeasurer,
                        text = (i + 1).toString(),
                        topLeft = Offset(textX, textY),
                        style = textStyle.copy(color = textColor)
                    )
                }
            }

            currentX += drawWidth + gapPx
        }
    }
}

/**
 * Computes pixel widths for each slot so that every active slot has at least [minWidthPx]
 * (or an equal share when [availableWidth] is smaller) while the total sum never exceeds
 * [availableWidth].
 */
internal fun computeSlotWidths(
    durations: List<Int>,
    availableWidth: Float,
    minWidthPx: Float
): FloatArray {
    val result = FloatArray(durations.size)
    val activeIndices = durations.indices.filter { durations[it] > 0 }
    if (activeIndices.isEmpty() || availableWidth <= 0f) return result

    val effectiveMinWidth = minOf(minWidthPx.coerceAtLeast(0f), availableWidth / activeIndices.size)
    val locked = BooleanArray(durations.size)
    var remainingWidth = availableWidth
    var remainingDuration = activeIndices.sumOf { durations[it].toLong() }

    while (true) {
        var lockedAnyThisPass = false
        if (remainingDuration <= 0L) break

        for (idx in activeIndices) {
            if (locked[idx]) continue
            val proportional = (durations[idx].toDouble() / remainingDuration.toDouble()) * remainingWidth
            if (proportional < effectiveMinWidth) {
                result[idx] = effectiveMinWidth
                locked[idx] = true
                remainingWidth = (remainingWidth - effectiveMinWidth).coerceAtLeast(0f)
                remainingDuration -= durations[idx].toLong()
                lockedAnyThisPass = true
            }
        }
        if (!lockedAnyThisPass) break
    }

    if (remainingDuration > 0L) {
        for (idx in activeIndices) {
            if (!locked[idx]) {
                result[idx] =
                    ((durations[idx].toDouble() / remainingDuration.toDouble()) * remainingWidth).toFloat()
            }
        }
    }

    return result
}