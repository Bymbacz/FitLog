package com.example.fitlog.ui.screens.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.data.local.SupplementItem
import com.example.fitlog.ui.components.*

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToDiet: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExport: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showAddSupplementDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FitLog",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row {
                    IconButton(onClick = onOpenExport) {
                        Icon(
                            Icons.Rounded.Description,
                            contentDescription = "Eksport Markdown",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Ustawienia",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            DateSwitcherBar(
                selectedDate = state.selectedDate,
                onPreviousDay = { viewModel.shiftDay(-1) },
                onNextDay = { viewModel.shiftDay(1) },
                onDateSelected = { viewModel.selectDate(it) }
            )
        }

        // 1. KARTA KALORII I MAKRO
        item {
            CaloriesOverviewCard(
                state = state,
                onAddMealClick = onNavigateToDiet
            )
        }

        // 2. KARTA NAWODNIENIA
        item {
            WaterTrackerCard(
                waterMl = state.waterMl,
                goalMl = state.waterGoalMl,
                onAddWater = { viewModel.addWater(it) }
            )
        }

        // KARTA KROKÓW
        item {
            StepsTrackerCard(
                steps = state.stepsCount,
                goal = state.stepsGoal
            )
        }

        // 3. KARTA SUPLEMENTÓW
        item {
            SupplementsCard(
                supplements = state.supplements,
                takenIds = state.takenSupplementIds,
                onToggle = { viewModel.toggleSupplement(it) },
                onDelete = { viewModel.deleteSupplement(it) },
                onAddClick = { showAddSupplementDialog = true }
            )
        }
    }

    if (showAddSupplementDialog) {
        AddSupplementDialog(
            onDismiss = { showAddSupplementDialog = false },
            onConfirm = { name, dosage ->
                viewModel.addSupplement(name, dosage)
                showAddSupplementDialog = false
            }
        )
    }
}

@Composable
private fun CaloriesOverviewCard(
    state: DashboardUiState,
    onAddMealClick: () -> Unit
) {
    val kcalProgress = (state.kcalTotal.toFloat() / state.kcalGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val remaining = (state.kcalGoal - state.kcalTotal).coerceAtLeast(0)

    FitCard {
        SectionHeader(
            title = "Bilans dnia",
            action = {
                TextButton(
                    onClick = onAddMealClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("+ Posiłek", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${state.kcalTotal}",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "/ ${state.kcalGoal} kcal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
            Text(
                text = "Zostało $remaining kcal",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { kcalProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MacroProgressColumn("Białko", state.proteinG, state.proteinGoalG, MacroProteinColor, Modifier.weight(1f))
            MacroProgressColumn("Węgle", state.carbsG, state.carbsGoalG, MacroCarbsColor, Modifier.weight(1f))
            MacroProgressColumn("Tłuszcze", state.fatG, state.fatGoalG, MacroFatColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WaterTrackerCard(
    waterMl: Int,
    goalMl: Int,
    onAddWater: (Int) -> Unit
) {
    val progress = (waterMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    FitCard {
        SectionHeader(
            title = "Nawodnienie",
            action = {
                Icon(
                    Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "%.2f L".format(waterMl / 1000f),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Cel: %.1f L".format(goalMl / 1000f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onAddWater(-250) },
                modifier = Modifier.weight(0.8f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Text("-250", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = { onAddWater(250) },
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("+250 ml", fontWeight = FontWeight.SemiBold)
            }
            FilledTonalButton(
                onClick = { onAddWater(500) },
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("+500 ml", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SupplementsCard(
    supplements: List<SupplementItem>,
    takenIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onDelete: (SupplementItem) -> Unit,
    onAddClick: () -> Unit
) {
    FitCard {
        SectionHeader(
            title = "Suplementy (${takenIds.size}/${supplements.size})",
            action = {
                TextButton(
                    onClick = onAddClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("+ Dodaj", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        if (supplements.isEmpty()) {
            Text(
                text = "Brak zapisanych suplementów.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            supplements.forEachIndexed { index, item ->
                val isTaken = takenIds.contains(item.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggle(item.id) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isTaken) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isTaken) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (isTaken) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            if (item.dosage.isNotBlank()) {
                                Text(
                                    text = item.dosage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Usuń",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (index < supplements.lastIndex) {
                    HorizontalDivider(color = CardBorderColor, thickness = 0.7.dp)
                }
            }
        }
    }
}

@Composable
private fun AddSupplementDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Nowy suplement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nazwa (np. Magnez)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dawka (np. 400 mg)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, dosage) },
                enabled = name.isNotBlank()
            ) {
                Text("Zapisz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}

@Composable
private fun StepsTrackerCard(steps: Int, goal: Int) {
    val progress = (steps.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    FitCard {
        SectionHeader(
            title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.dashboard_steps_title),
            action = {
                Icon(
                    Icons.Rounded.DirectionsWalk,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "$steps",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.dashboard_steps_goal, goal),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}