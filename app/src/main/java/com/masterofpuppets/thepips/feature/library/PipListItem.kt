package com.masterofpuppets.thepips.feature.library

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.masterofpuppets.thepips.R
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.ui.components.PipVisualizer

@Composable
fun PipListItem(
    pip: Pip,
    onPipClick: (Pip) -> Unit,
    onPlayClick: (Pip) -> Unit,
    onDeleteClick: (Pip) -> Unit,
    onToggleActive: (Pip, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val frequencies = remember(pip.slots) { pip.slots.map { it.frequencyHz } }
    val durations = remember(pip.slots) { pip.slots.map { it.durationMs } }
    val playDescription = stringResource(id = R.string.action_play_pip_content_description, pip.name)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPipClick(pip) }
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
                    .alpha(if (pip.isActive) 1f else 0.55f)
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
                    .alpha(if (pip.isActive) 1f else 0.65f)
            ) {
                Text(
                    text = pip.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(
                        id = R.string.pip_item_volume_label,
                        (pip.globalVolume * 100).toInt()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconToggleButton(
                checked = pip.isActive,
                onCheckedChange = { isChecked -> onToggleActive(pip, isChecked) }
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = stringResource(
                        id = if (pip.isActive) {
                            R.string.action_disable_pip_content_description
                        } else {
                            R.string.action_enable_pip_content_description
                        },
                        pip.name
                    ),
                    tint = if (pip.isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }

            IconButton(onClick = { onDeleteClick(pip) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(id = R.string.action_delete_pip_content_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}