package com.example.fitlog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.WorkoutType

fun WorkoutType.icon(): ImageVector = when (this) {
    WorkoutType.STRENGTH -> Icons.Rounded.FitnessCenter
    WorkoutType.SWIMMING -> Icons.Rounded.Pool
    WorkoutType.CLIMBING -> Icons.Rounded.Terrain
    WorkoutType.RUNNING -> Icons.Rounded.DirectionsRun
    WorkoutType.SKATING -> Icons.Rounded.IceSkating
    WorkoutType.SKIING -> Icons.Rounded.DownhillSkiing
    WorkoutType.CYCLING -> Icons.Rounded.DirectionsBike
    WorkoutType.HIKING -> Icons.Rounded.Hiking
    WorkoutType.CARDIO -> Icons.Rounded.MonitorHeart
    WorkoutType.OTHER -> Icons.Rounded.Sports
}

@Composable
fun WorkoutType.accentColor(): Color = when (this) {
    WorkoutType.STRENGTH -> MaterialTheme.colorScheme.primary
    WorkoutType.SWIMMING -> MaterialTheme.colorScheme.secondary
    WorkoutType.CLIMBING -> MacroCarbsColor
    WorkoutType.RUNNING -> Color(0xFFFF7B72)
    WorkoutType.SKATING, WorkoutType.SKIING -> Color(0xFF79C0FF)
    WorkoutType.CYCLING -> MacroFatColor
    WorkoutType.HIKING -> Color(0xFF3FB950)
    else -> MaterialTheme.colorScheme.primary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityFilterButton(
    selectedTypes: Set<WorkoutType>,
    onApplyFilter: (Set<WorkoutType>) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    val labelText = when (selectedTypes.size) {
        0 -> stringResource(R.string.workout_filter_all)
        1 -> stringResource(R.string.workout_filter_single, stringResource(selectedTypes.first().labelRes))
        else -> stringResource(R.string.workout_filter_multi, selectedTypes.size)
    }

    val isActive = selectedTypes.isNotEmpty()

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { showSheet = true },
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.FilterList,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    if (showSheet) {
        var draftSelection by remember(selectedTypes) { mutableStateOf(selectedTypes) }

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.workout_filter_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = { draftSelection = emptySet() }) {
                        Text(stringResource(R.string.workout_filter_reset))
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(WorkoutType.entries) { type ->
                        val checked = draftSelection.contains(type)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    draftSelection = if (checked) draftSelection - type else draftSelection + type
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = type.icon(),
                                    contentDescription = null,
                                    tint = type.accentColor(),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(type.labelRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    draftSelection = if (checked) draftSelection - type else draftSelection + type
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onApplyFilter(draftSelection)
                        showSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.workout_filter_apply), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}