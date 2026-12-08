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

    val buttonLabel = when (selectedTypes.size) {
        0 -> "Aktywność: Wszystkie"
        1 -> "Aktywność: ${stringResource(selectedTypes.first().labelRes)}"
        else -> "Aktywność: Wybrane (${selectedTypes.size})"
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { showSheet = true },
        shape = RoundedCornerShape(12.dp),
        color = if (selectedTypes.isNotEmpty()) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selectedTypes.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Rounded.FilterList,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftSelection by remember(selectedTypes) { mutableStateOf(selectedTypes) }

        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Filtruj dyscypliny",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Zaznacz jedną lub kilka aktywności, albo wybierz „Wszystkie”.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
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
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = type.icon(),
                                    contentDescription = null,
                                    tint = type.accentColor(),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(type.labelRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    draftSelection = if (isChecked) draftSelection + type else draftSelection - type
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                // Stały, zawsze widoczny pasek akcji na dole
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onApplyFilter(emptySet())
                            showSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Wszystkie", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onApplyFilter(draftSelection)
                            showSheet = false
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        val applyLabel = if (draftSelection.isEmpty()) "Zastosuj" else "Zastosuj (${draftSelection.size})"
                        Text(applyLabel, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}