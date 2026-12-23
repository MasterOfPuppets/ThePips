package com.masterofpuppets.thepips.feature.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masterofpuppets.thepips.R
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: ScheduleEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val availablePips by viewModel.availablePips.collectAsStateWithLifecycle()
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isSaveSuccessful) {
        if (uiState.isSaveSuccessful) {
            viewModel.resetSaveState()
            onNavigateBack()
        }
    }

    BackHandler(enabled = uiState.hasUnsavedChanges) {
        showExitDialog = true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = if (uiState.scheduleId != null) {
                            stringResource(id = R.string.title_edit_schedule)
                        } else {
                            stringResource(id = R.string.title_new_schedule)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.hasUnsavedChanges) {
                            showExitDialog = true
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(id = R.string.action_cancel)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Command Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val validationMessage = when {
                    uiState.daysOfWeekMask == 0 -> stringResource(id = R.string.error_no_days_selected)
                    uiState.minutesMask == 0L -> stringResource(id = R.string.error_no_minutes_selected)
                    else -> null
                }
                if (validationMessage != null) {
                    Text(
                        text = validationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
                Button(
                    onClick = viewModel::saveSchedule,
                    enabled = uiState.canSave
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            }

            // Pip Selection Dropdown
            var expanded by remember { mutableStateOf(false) }
            val selectedPip = availablePips.find { it.id == uiState.selectedPipId }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selectedPip?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(id = R.string.label_select_pip)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    isError = uiState.selectedPipId == null,
                    supportingText = {
                        if (uiState.selectedPipId == null) {
                            Text(text = stringResource(id = R.string.error_no_pip_selected))
                        } else if (selectedPip?.isActive == false) {
                            Text(
                                text = stringResource(id = R.string.schedule_pip_inactive),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availablePips.forEach { pip ->
                        DropdownMenuItem(
                            text = { Text(text = pip.name) },
                            onClick = {
                                viewModel.onPipSelected(pip.id)
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Active Days Configuration
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.label_days_of_week),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    val daysRes = listOf(
                        R.string.day_mon, R.string.day_tue, R.string.day_wed,
                        R.string.day_thu, R.string.day_fri, R.string.day_sat, R.string.day_sun
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        daysRes.forEachIndexed { index, dayResId ->
                            val isSelected = (uiState.daysOfWeekMask and (1 shl index)) != 0
                            val dayLabel = stringResource(id = dayResId)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .semantics { contentDescription = dayLabel }
                                    .toggleable(
                                        value = isSelected,
                                        role = Role.Checkbox,
                                        onValueChange = { viewModel.toggleDay(index) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLabel.take(3),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (uiState.daysOfWeekMask == 0) {
                        Text(
                            text = stringResource(id = R.string.error_no_days_selected),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            // Active Hours Configuration
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.label_active_hours),
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = {
                                viewModel.onStartHourChanged(0)
                                viewModel.onEndHourChanged(23)
                            }
                        ) {
                            Text(text = stringResource(id = R.string.action_all_day))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Start Hour Dropdown (00:00 .. 23:00)
                        var startExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = startExpanded,
                            onExpandedChange = { startExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = String.format(
                                    Locale.getDefault(),
                                    "%02d:00",
                                    uiState.startHour
                                ),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(id = R.string.label_start)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = startExpanded,
                                onDismissRequest = { startExpanded = false }
                            ) {
                                for (hour in 0..23) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                String.format(
                                                    Locale.getDefault(),
                                                    "%02d:00",
                                                    hour
                                                )
                                            )
                                        },
                                        onClick = {
                                            viewModel.onStartHourChanged(hour)
                                            startExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // End Hour Dropdown (inclusive through XX:59)
                        var endExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = endExpanded,
                            onExpandedChange = { endExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = String.format(
                                    Locale.getDefault(),
                                    "%02d:59",
                                    uiState.endHour
                                ),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(id = R.string.label_end)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = endExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = endExpanded,
                                onDismissRequest = { endExpanded = false }
                            ) {
                                for (hour in 0..23) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                String.format(
                                                    Locale.getDefault(),
                                                    "%02d:59",
                                                    hour
                                                )
                                            )
                                        },
                                        onClick = {
                                            viewModel.onEndHourChanged(hour)
                                            endExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Minutes Configuration
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.label_minutes),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = viewModel::applyMinutePresetTopHour) {
                            Text(text = stringResource(id = R.string.preset_top_hour))
                        }
                        TextButton(onClick = viewModel::applyMinutePresetHalfHours) {
                            Text(text = stringResource(id = R.string.preset_half_hours))
                        }
                        TextButton(onClick = viewModel::applyMinutePresetQuarters) {
                            Text(text = stringResource(id = R.string.preset_quarters))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val selectedMinutes =
                            (0..59).filter { (uiState.minutesMask and (1L shl it)) != 0L }
                        val unselectedMinutes =
                            (0..59).filter { (uiState.minutesMask and (1L shl it)) == 0L }

                        selectedMinutes.forEach { minute ->
                            InputChip(
                                selected = true,
                                onClick = { viewModel.toggleMinute(minute) },
                                label = { Text(text = minute.toString().padStart(2, '0')) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(
                                            id = R.string.action_remove_minute_content_description,
                                            minute
                                        ),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        if (unselectedMinutes.isNotEmpty()) {
                            Box {
                                var addExpanded by remember { mutableStateOf(false) }

                                InputChip(
                                    selected = false,
                                    onClick = { addExpanded = true },
                                    label = { Text(text = stringResource(id = R.string.action_add_minute)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )

                                DropdownMenu(
                                    expanded = addExpanded,
                                    onDismissRequest = { addExpanded = false },
                                    modifier = Modifier.heightIn(max = 250.dp)
                                ) {
                                    unselectedMinutes.forEach { minute ->
                                        DropdownMenuItem(
                                            text = { Text(text = minute.toString().padStart(2, '0')) },
                                            onClick = {
                                                viewModel.toggleMinute(minute)
                                                addExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(text = stringResource(id = R.string.dialog_title_unsaved_changes)) },
            text = { Text(text = stringResource(id = R.string.dialog_msg_exit)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onNavigateBack()
                }) {
                    Text(text = stringResource(id = R.string.action_confirm_exit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }
}