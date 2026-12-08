package com.example.fitlog.ui.screens.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.R
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.SupplementItem
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToDiet: () -> Unit,
    onNavigateToWorkout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExport: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()

    var showAddSupplementDialog by remember { mutableStateOf(false) }
    var showHydrationSheet by remember { mutableStateOf(false) }
    var hydrationSheetInitialTab by remember { mutableIntStateOf(0) } // 0 = Dodaj, 1 = Korekta
    var showEditStepsSheet by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshHealthConnect() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Spójny nagłówek ekranu z przywróconym Eksportem .md i Ustawieniami
            item {
                ScreenTopHeader(
                    title = "Dziś",
                    badge = if (state.dailyStreak > 0) {
                        {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MacroCarbsColor.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MacroCarbsColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${state.dailyStreak}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MacroCarbsColor
                                    )
                                }
                            }
                        }
                    } else null,
                    actions = {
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
                )
            }

            item {
                DateSwitcherBar(
                    selectedDate = state.selectedDate,
                    onPreviousDay = { viewModel.shiftDay(-1) },
                    onNextDay = { viewModel.shiftDay(1) },
                    onDateSelected = { viewModel.selectDate(it) }
                )
            }

            // 1. HERO CARD: BILANS DNIA (gładki pasek postępu bez przerwy i kropki)
            item {
                CaloriesSummaryCard(
                    state = state,
                    onClick = onNavigateToDiet
                )
            }

            // 2. BENTO GRID (50% / 50%): PŁYNY i KROKI z pierścieniami kołowymi
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HydrationBentoCard(
                        waterMl = state.waterMl,
                        goalMl = state.waterGoalMl,
                        onQuickAdd250 = { viewModel.addWater(250) },
                        onOpenAddDrink = {
                            hydrationSheetInitialTab = 0
                            showHydrationSheet = true
                        },
                        onOpenEditWater = {
                            hydrationSheetInitialTab = 1
                            showHydrationSheet = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StepsBentoCard(
                        steps = state.stepsCount,
                        goal = state.stepsGoal,
                        onQuickAdd1k = { viewModel.addSteps(1000) },
                        onEditClick = { showEditStepsSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. KOMPAKTOWA KARTA: DZISIEJSZY TRENING
            item {
                TodayWorkoutCompactCard(
                    workouts = state.todayWorkouts,
                    onClick = onNavigateToWorkout
                )
            }

            // 4. KARTA SUPLEMENTÓW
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
    }

    if (showHydrationSheet) {
        HydrationManagementSheet(
            currentWaterMl = state.waterMl,
            initialTab = hydrationSheetInitialTab,
            onDismiss = { showHydrationSheet = false },
            onAddDrink = { preset, volumeMl, includeInDiet, block ->
                viewModel.logDrink(preset, volumeMl, includeInDiet, block)
                showHydrationSheet = false
            },
            onAdjustWater = { newTotalMl ->
                viewModel.setWaterMl(newTotalMl)
                showHydrationSheet = false
            }
        )
    }

    if (showEditStepsSheet) {
        EditStepsBottomSheet(
            currentSteps = state.stepsCount,
            onDismiss = { showEditStepsSheet = false },
            onSave = { newSteps ->
                viewModel.setSteps(newSteps)
                showEditStepsSheet = false
            }
        )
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
private fun CaloriesSummaryCard(
    state: DashboardUiState,
    onClick: () -> Unit
) {
    val progress = (state.kcalTotal.toFloat() / state.kcalGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val remaining = (state.kcalGoal - state.kcalTotal).coerceAtLeast(0)
    val mealsLabel = "${state.mealsCount} ${pluralizePl(state.mealsCount, "posiłek", "posiłki", "posiłków")} →"

    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        SectionHeader(
            title = "Bilans dnia",
            action = {
                Text(
                    text = mealsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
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
                    fontSize = 32.sp,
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
                text = "Pozostało $remaining",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        SmoothProgressBar(
            progress = progress,
            color = MaterialTheme.colorScheme.primary,
            height = 8.dp
        )

        Spacer(Modifier.height(16.dp))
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
private fun HydrationBentoCard(
    waterMl: Int,
    goalMl: Int,
    onQuickAdd250: () -> Unit,
    onOpenAddDrink: () -> Unit,
    onOpenEditWater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (waterMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val litersText = "%.2f L".format(waterMl / 1000f)
    val goalText = "/ %.1f L".format(goalMl / 1000f)

    FitCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenEditWater),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PŁYNY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                Icons.Rounded.WaterDrop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressRing(
                progress = progress,
                color = MaterialTheme.colorScheme.secondary,
                size = 86.dp,
                strokeWidth = 7.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = litersText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = goalText,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = onQuickAdd250,
                contentPadding = PaddingValues(horizontal = 6.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(34.dp)
            ) {
                Text("+250", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            FilledTonalIconButton(
                onClick = onOpenAddDrink,
                modifier = Modifier.size(34.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.hydration_add_drink), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StepsBentoCard(
    steps: Int,
    goal: Int,
    onQuickAdd1k: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (steps.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val stepsFormatted = if (steps >= 10000) "%.1fk".format(steps / 1000f) else "$steps"
    val goalFormatted = "/ ${goal / 1000}k"

    FitCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEditClick),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KROKI",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                Icons.Rounded.Watch,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressRing(
                progress = progress,
                color = MaterialTheme.colorScheme.primary,
                size = 86.dp,
                strokeWidth = 7.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stepsFormatted,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = goalFormatted,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = onQuickAdd1k,
                contentPadding = PaddingValues(horizontal = 6.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(34.dp)
            ) {
                Text("+1000", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            FilledTonalIconButton(
                onClick = onEditClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.common_edit), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TodayWorkoutCompactCard(
    workouts: List<WorkoutSessionWithDetails>,
    onClick: () -> Unit
) {
    val totalMin = workouts.sumOf { it.session.durationMinutes }
    val totalKcal = workouts.sumOf { it.session.caloriesBurned }

    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                val firstSport = workouts.firstOrNull()?.session?.type
                val accent = firstSport?.accentColor() ?: MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = firstSport?.icon() ?: Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (workouts.isEmpty()) {
                            "Trening dnia"
                        } else if (workouts.size == 1) {
                            workouts.first().session.title
                        } else {
                            "${workouts.size} ${pluralizePl(workouts.size, "trening", "treningi", "treningów")}"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (workouts.isEmpty()) {
                            "Brak zapisanej aktywności"
                        } else {
                            "$totalMin min" + if (totalKcal > 0) " · $totalKcal kcal" else ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (workouts.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else accent
                    )
                }
            }
            Text(
                text = if (workouts.isEmpty()) "Dodaj →" else "Zobacz →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HydrationManagementSheet(
    currentWaterMl: Int,
    initialTab: Int,
    onDismiss: () -> Unit,
    onAddDrink: (DrinkPreset, Int, Boolean, MealBlock) -> Unit,
    onAdjustWater: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(initialTab) }

    // Stan zakładki 0 (Dodaj napój)
    var selectedPreset by remember { mutableStateOf(DefaultDrinkPresets.first()) }
    var volumeText by remember { mutableStateOf(selectedPreset.defaultVolumeMl.toString()) }
    var includeInDiet by remember { mutableStateOf(true) }
    var targetBlock by remember { mutableStateOf(MealBlock.SNACK) }
    val volumeMl = (volumeText.toIntOrNull() ?: 0).coerceAtLeast(0)

    // Stan zakładki 1 (Korekta / Odejmij)
    var editedTotalText by remember(currentWaterMl) { mutableStateOf(currentWaterMl.toString()) }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Dodaj napój", "Korekta / Odejmij")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        label = { Text(label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            if (activeTab == 0) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DefaultDrinkPresets) { preset ->
                        FilterChip(
                            selected = selectedPreset.id == preset.id,
                            onClick = {
                                selectedPreset = preset
                                volumeText = preset.defaultVolumeMl.toString()
                            },
                            label = { Text(preset.name) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(150, 200, 250, 330, 500, 750)) { ml ->
                        AssistChip(
                            onClick = { volumeText = ml.toString() },
                            label = { Text("$ml ml") }
                        )
                    }
                }

                OutlinedTextField(
                    value = volumeText,
                    onValueChange = { volumeText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.drink_volume_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedPreset.isCaloric && volumeMl > 0) {
                    FitCard(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            text = "${selectedPreset.kcalFor(volumeMl)} kcal · B ${selectedPreset.proteinFor(volumeMl)}g · W ${selectedPreset.carbsFor(volumeMl)}g · T ${selectedPreset.fatFor(volumeMl)}g",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeInDiet, onCheckedChange = { includeInDiet = it })
                        Text(stringResource(R.string.drink_include_diet), style = MaterialTheme.typography.bodyMedium)
                    }

                    if (includeInDiet) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MealBlock.entries) { block ->
                                FilterChip(
                                    selected = targetBlock == block,
                                    onClick = { targetBlock = block },
                                    label = { Text(block.label) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onAddDrink(selectedPreset, volumeMl, includeInDiet, targetBlock) },
                    enabled = volumeMl > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.drink_save_btn, volumeMl), fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    text = "Wpisz dokładną sumę płynów na dziś lub odejmij pomyłkowy wpis.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = editedTotalText,
                    onValueChange = { editedTotalText = it.filter(Char::isDigit) },
                    label = { Text("Łącznie dzisiaj (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(-500, -250, -100, 250)) { delta ->
                        AssistChip(
                            onClick = {
                                val cur = editedTotalText.toIntOrNull() ?: 0
                                editedTotalText = (cur + delta).coerceAtLeast(0).toString()
                            },
                            label = { Text(if (delta > 0) "+$delta ml" else "$delta ml") }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { editedTotalText = "0" },
                            label = { Text("Wyzeruj") }
                        )
                    }
                }

                Button(
                    onClick = { onAdjustWater(editedTotalText.toIntOrNull() ?: 0) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.common_save), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStepsBottomSheet(
    currentSteps: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var stepsText by remember(currentSteps) { mutableStateOf(currentSteps.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.steps_edit_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            OutlinedTextField(
                value = stepsText,
                onValueChange = { stepsText = it.filter(Char::isDigit) },
                label = { Text(stringResource(R.string.steps_input_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.steps_quick_add).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(500, 1000, 2500, 5000).forEach { delta ->
                    AssistChip(
                        onClick = {
                            val base = stepsText.toIntOrNull() ?: 0
                            stepsText = (base + delta).toString()
                        },
                        label = { Text("+$delta") }
                    )
                }
            }

            Button(
                onClick = { onSave(stepsText.toIntOrNull() ?: 0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.common_save), fontWeight = FontWeight.SemiBold)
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
                IconButton(onClick = onAddClick, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Dodaj suplement", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        Spacer(Modifier.height(8.dp))

        if (supplements.isEmpty()) {
            Text(
                text = "Brak suplementów na liście. Kliknij +, aby dodać.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            supplements.forEachIndexed { idx, item ->
                val taken = takenIds.contains(item.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggle(item.id) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(checked = taken, onCheckedChange = { onToggle(item.id) })
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (taken) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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
                    IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.common_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < supplements.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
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
                    label = { Text("Nazwa (np. Kreatyna)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dawka (np. 5g)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, dosage) },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}