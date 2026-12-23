package com.masterofpuppets.thepips.feature.dashboard

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.masterofpuppets.thepips.R
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.ui.components.PipVisualizer

@Composable
fun ScheduleListItem(
    pipSchedule: PipSchedule,
    onItemClick: (PipSchedule) -> Unit,
    onPlayClick: (Pip) -> Unit,
    onToggleEnabled: (PipSchedule, Boolean) -> Unit,
    onDeleteClick: (PipSchedule) -> Unit,
    modifier: Modifier = Modifier
) {
    val schedule = pipSchedule.schedule
    val pip = pipSchedule.pip
    val context = LocalContext.current
    val isEffective = pip.isActive && schedule.isEnabled

    val daysString = remember(schedule.daysOfWeekMask) {
        formatDaysOfWeek(context, schedule.daysOfWeekMask)
    }
    val minutesString = remember(schedule.minuteMask) {
        formatMinutes(schedule.minuteMask)
    }

    val frequencies = remember(pip.slots) { pip.slots.map { it.frequencyHz } }
    val durations = remember(pip.slots) { pip.slots.map { it.durationMs } }
    val playDescription = stringResource(id = R.string.action_play_pip_content_description, pip.name)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onItemClick(pipSchedule) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 60.dp, minHeight = 48.dp)
                    .alpha(if (isEffective) 1f else 0.55f)
                    .clip(MaterialTheme.shapes.small)
                    .semantics { contentDescription = playDescription }
                    .clickable(role = Role.Button) { onPlayClick(pip) },
                contentAlignment = Alignment.Center
            ) {
                PipVisualizer(
                    frequencies = frequencies,
                    durations = durations,
                    showLabels = false,
                    modifier = Modifier
                        .width(60.dp)
                        .height(36.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isEffective) 1f else 0.65f)
            ) {
                Text(
                    text = pip.name,
                    style = MaterialTheme.typography.titleMedium
                )

                if (!pip.isActive) {
                    Text(
                        text = stringResource(id = R.string.schedule_pip_inactive),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val hoursString = if (schedule.startHour == 0 && schedule.endHour == 23) {
                    stringResource(id = R.string.action_all_day)
                } else {
                    stringResource(
                        id = R.string.schedule_hours_format,
                        schedule.startHour,
                        schedule.endHour
                    )
                }

                Text(
                    text = hoursString,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = daysString,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(id = R.string.schedule_minutes_format, minutesString),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconToggleButton(
                checked = schedule.isEnabled,
                onCheckedChange = { isChecked -> onToggleEnabled(pipSchedule, isChecked) }
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = stringResource(
                        id = if (schedule.isEnabled) {
                            R.string.action_disable_schedule_content_description
                        } else {
                            R.string.action_enable_schedule_content_description
                        },
                        pip.name
                    ),
                    tint = if (schedule.isEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }

            IconButton(onClick = { onDeleteClick(pipSchedule) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(id = R.string.action_delete_schedule_content_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Helper function to translate the bitmask into a readable days string.
 */
private fun formatDaysOfWeek(context: Context, mask: Int): String {
    if (mask == 127) return context.getString(R.string.schedule_days_everyday)
    if (mask == 31) return context.getString(R.string.schedule_days_weekdays) // Mon to Fri
    if (mask == 96) return context.getString(R.string.schedule_days_weekends) // Sat and Sun

    val daysRes = listOf(
        R.string.day_mon, R.string.day_tue, R.string.day_wed,
        R.string.day_thu, R.string.day_fri, R.string.day_sat, R.string.day_sun
    )

    val activeDays = mutableListOf<String>()
    for (i in 0..6) {
        if ((mask and (1 shl i)) != 0) {
            // For a compact look, take just the first 3 letters of the localized day if desired,
            // or rely on the strings.xml already being short.
            activeDays.add(context.getString(daysRes[i]))
        }
    }
    return activeDays.joinToString(", ")
}

/**
 * Helper function to translate the 64-bit mask into a list of minutes.
 */
private fun formatMinutes(mask: Long): String {
    val activeMins = mutableListOf<String>()
    for (i in 0..59) {
        if ((mask and (1L shl i)) != 0L) {
            activeMins.add(i.toString().padStart(2, '0'))
        }
    }
    return activeMins.joinToString(", ")
}