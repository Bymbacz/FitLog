package com.example.fitlog.ui.screens.workout

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.*
import com.example.fitlog.data.repository.PlanExerciseDraft
import com.example.fitlog.data.repository.StrengthSetDraft
import com.example.fitlog.data.workout.PolishExerciseCatalog
import com.example.fitlog.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class WorkoutMainTab(@StringRes val labelRes: Int) {
    HISTORY(R.string.workout_tab_history),
    PLANS(R.string.workout_tab_plans)
}

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    onStartActivePlan: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(WorkoutMainTab.HISTORY) }

    var showActivityPicker by remember { mutableStateOf(false) }
    var showStrengthSheet by remember { mutableStateOf(false) }
    var showSwimmingSheet by remember { mutableStateOf(false) }
    var activeGenericSport by remember { mutableStateOf<WorkoutType?>(null) }
    var showCreatePlanSheet by remember { mutableStateOf(false) }
    var workoutToEdit by remember { mutableStateOf<WorkoutSessionWithDetails?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenTopHeader(title = stringResource(R.string.workout_title))
            {
                Button(
                    onClick = { showActivityPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.workout_add_activity), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                WorkoutMainTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, WorkoutMainTab.entries.size),
                        label = { Text(stringResource(tab.labelRes), maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        if (activeTab == WorkoutMainTab.HISTORY) {
            item {
                FitCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Ostatnie 7 dni")
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WeeklyStatColumn("Sesje", "${state.weeklyCount}")
                        WeeklyStatColumn(state.weeklyPrimaryMetricLabel, state.weeklyPrimaryMetricValue)
                        WeeklyStatColumn("Spalone", "${state.weeklyKcal} kcal")
                    }
                }
            }

            item {
                ActivityFilterButton(
                    selectedTypes = state.selectedFilterTypes,
                    onApplyFilter = { viewModel.applyFilter(it) }
                )
            }

            if (state.workouts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.FitnessCenter,
                        title = stringResource(R.string.empty_workouts_title),
                        description = stringResource(R.string.empty_workouts_desc),
                        actionLabel = stringResource(R.string.empty_workouts_cta),
                        onAction = { showActivityPicker = true }
                    )
                }
            } else {
                items(state.workouts, key = { it.session.id }) { workout ->
                    WorkoutHistoryCard(
                        workout = workout,
                        onEdit = { workoutToEdit = workout },
                        onDelete = { viewModel.deleteWorkout(workout.session) }
                    )
                }
            }
        } else {
            item {
                FilledTonalButton(
                    onClick = { showCreatePlanSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.plan_new), fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.plans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.FactCheck,
                        title = stringResource(R.string.empty_plans_title),
                        description = stringResource(R.string.empty_plans_desc),
                        actionLabel = stringResource(R.string.empty_plans_cta),
                        onAction = { showCreatePlanSheet = true }
                    )
                }
            } else {
                items(state.plans, key = { it.plan.id }) { planWithEx ->
                    WorkoutPlanCard(
                        planWithExercises = planWithEx,
                        onStart = { onStartActivePlan(planWithEx.plan.id) },
                        onDelete = { viewModel.deletePlan(planWithEx.plan) }
                    )
                }
            }
        }
    }

    if (showActivityPicker) {
        ActivityPickerSheet(
            favoriteTypes = state.favoriteTypes,
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onSelectActivity = { type ->
                showActivityPicker = false
                when (type) {
                    WorkoutType.STRENGTH -> showStrengthSheet = true
                    WorkoutType.SWIMMING -> showSwimmingSheet = true
                    else -> activeGenericSport = type
                }
            },
            onDismiss = { showActivityPicker = false }
        )
    }

    if (showStrengthSheet) {
        AddStrengthWorkoutSheet(
            recentExercises = state.recentExerciseNames,
            lastExerciseSummary = state.lastExerciseSummary,
            onDismiss = { showStrengthSheet = false },
            onSave = { dateEpochDay, title, duration, kcal, notes, sets ->
                viewModel.addStrengthWorkout(
                    dateEpochDay = dateEpochDay,
                    title = title,
                    durationMinutes = duration,
                    caloriesBurned = kcal,
                    notes = notes,
                    sets = sets
                )
                showStrengthSheet = false
            }
        )
    }

    if (showSwimmingSheet) {
        AddSwimmingWorkoutSheet(
            defaultPoolLength = state.defaultPoolLengthM,
            onDismiss = { showSwimmingSheet = false },
            onSave = { dateEpochDay, title, duration, kcal, distance, poolLength, style, notes ->
                viewModel.addSwimmingWorkout(
                    dateEpochDay = dateEpochDay,
                    title = title,
                    durationMinutes = duration,
                    caloriesBurned = kcal,
                    distanceMeters = distance,
                    poolLengthMeters = poolLength,
                    style = style,
                    notes = notes
                )
                showSwimmingSheet = false
            }
        )
    }

    activeGenericSport?.let { sport ->
        AddGenericActivitySheet(
            type = sport,
            onDismiss = { activeGenericSport = null },
            onSave = { dateEpochDay, title, duration, kcal, distanceMeters, preset, peakGrade, notes ->
                viewModel.addGenericActivity(
                    dateEpochDay = dateEpochDay,
                    type = sport,
                    title = title,
                    durationMinutes = duration,
                    caloriesBurned = kcal,
                    distanceMeters = distanceMeters,
                    subtypeTag = preset,
                    peakGrade = peakGrade,
                    notes = notes
                )
                activeGenericSport = null
            }
        )
    }

    workoutToEdit?.let { existing ->
        EditWorkoutSheet(
            workout = existing,
            onDismiss = { workoutToEdit = null },
            onSave = { dateEpochDay, title, duration, kcal, distanceMeters, subtypeTag, peakGrade, notes ->
                viewModel.updateWorkout(
                    existing = existing,
                    dateEpochDay = dateEpochDay,
                    title = title,
                    durationMinutes = duration,
                    caloriesBurned = kcal,
                    distanceMeters = distanceMeters,
                    subtypeTag = subtypeTag,
                    peakGrade = peakGrade,
                    notes = notes
                )
                workoutToEdit = null
            }
        )
    }

    if (showCreatePlanSheet) {
        CreateWorkoutPlanSheet(
            onDismiss = { showCreatePlanSheet = false },
            onSave = { name, exercises ->
                viewModel.createPlan(name, exercises)
                showCreatePlanSheet = false
            }
        )
    }
}

@Composable
private fun WeeklyStatColumn(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WorkoutPlanCard(
    planWithExercises: WorkoutPlanWithExercises,
    onStart: () -> Unit,
    onDelete: () -> Unit
) {
    val ordered = planWithExercises.orderedExercises()
    val totalSets = ordered.sumOf { it.targetSets }

    FitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = planWithExercises.plan.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.plan_exercises_count, ordered.size, totalSets),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        ordered.take(5).forEach { ex ->
            Text(
                text = "• ${ex.exerciseName} (${ex.targetSets}×${ex.targetReps})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (ordered.size > 5) {
            Text(
                text = "+ ${ordered.size - 5} więcej...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.plan_start), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun WorkoutHistoryCard(
    workout: WorkoutSessionWithDetails,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val session = workout.session
    val accentColor = session.type.accentColor()
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM, EEE", Locale.getDefault()) }
    val dateText = LocalDate.ofEpochDay(session.dateEpochDay).format(dateFormatter)

    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = session.type.icon(),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (session.source == "HEALTH_CONNECT") {
                            Icon(
                                Icons.Rounded.Watch,
                                contentDescription = "Health Connect",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (session.subtypeTag.isNotBlank() && session.type != WorkoutType.SWIMMING) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = session.subtypeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (session.peakGrade.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Max ${session.peakGrade}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$dateText  ·  ${session.durationMinutes} min" +
                                if (session.caloriesBurned > 0) "  ·  ${session.caloriesBurned} kcal" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        val hasBodyDetails = session.type == WorkoutType.SWIMMING ||
                (session.type == WorkoutType.STRENGTH && workout.strengthSets.isNotEmpty()) ||
                session.distanceMeters > 0

        if (hasBodyDetails) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
            Spacer(Modifier.height(10.dp))

            when (session.type) {
                WorkoutType.SWIMMING -> {
                    workout.swimmingDetail?.let { detail ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            WeeklyStatColumn("Dystans", "${detail.distanceMeters} m")
                            WeeklyStatColumn("Długości (${detail.poolLengthMeters}m)", "${workout.swimmingLengths()}")
                            WeeklyStatColumn("Tempo", workout.formattedPacePer100m() ?: "—")
                            WeeklyStatColumn("Styl", detail.style)
                        }
                    }
                }
                WorkoutType.STRENGTH -> {
                    val grouped = workout.strengthSets.groupBy { it.exerciseName }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        grouped.forEach { (exercise, sets) ->
                            val summary = sets.joinToString(", ") {
                                "${it.reps}×${WorkoutViewModel.formatWeight(it.weightKg)}kg"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = exercise,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Łączna objętość: ${workout.totalVolumeKg().toInt()} kg  ·  ${workout.strengthSets.size} serii",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    if (session.distanceMeters > 0) {
                        val km = session.distanceMeters / 1000.0
                        Text(
                            text = "Dystans: %.2f km".format(km),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                    }
                }
            }
        }

        if (session.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = session.notes,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityPickerSheet(
    favoriteTypes: Set<WorkoutType>,
    onToggleFavorite: (WorkoutType) -> Unit,
    onSelectActivity: (WorkoutType) -> Unit,
    onDismiss: () -> Unit
) {
    val favorites = WorkoutType.entries.filter { favoriteTypes.contains(it) }
    val others = WorkoutType.entries.filterNot { favoriteTypes.contains(it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.workout_picker_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(4.dp))
            }

            if (favorites.isNotEmpty()) {
                item { SectionHeader(title = stringResource(R.string.workout_picker_favorites)) }
                items(favorites, key = { "fav_${it.name}" }) { type ->
                    ActivityPickerRow(
                        type = type,
                        isFavorite = true,
                        onToggleFavorite = { onToggleFavorite(type) },
                        onClick = { onSelectActivity(type) }
                    )
                }
                item { Spacer(Modifier.height(6.dp)) }
            }

            item { SectionHeader(title = stringResource(R.string.workout_picker_all)) }
            items(others, key = { "other_${it.name}" }) { type ->
                ActivityPickerRow(
                    type = type,
                    isFavorite = false,
                    onToggleFavorite = { onToggleFavorite(type) },
                    onClick = { onSelectActivity(type) }
                )
            }
        }
    }
}

@Composable
private fun ActivityPickerRow(
    type: WorkoutType,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val accent = type.accentColor()
    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = type.icon(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(type.labelRes),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
@Composable
private fun ClimbingGradeSelector(
    selectedGrade: String,
    onGradeSelected: (String) -> Unit
) {
    var isBoulderScale by remember {
        mutableStateOf(
            selectedGrade.isBlank() || com.example.fitlog.data.workout.ClimbingGrades.isBoulderGrade(selectedGrade)
        )
    }
    val grades = if (isBoulderScale) {
        com.example.fitlog.data.workout.ClimbingGrades.boulderGrades
    } else {
        com.example.fitlog.data.workout.ClimbingGrades.sportGrades
    }

    Text(
        text = stringResource(R.string.climbing_grade_label).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = isBoulderScale,
            onClick = { isBoulderScale = true },
            label = { Text(stringResource(R.string.climbing_scale_boulder)) }
        )
        FilterChip(
            selected = !isBoulderScale,
            onClick = { isBoulderScale = false },
            label = { Text(stringResource(R.string.climbing_scale_sport)) }
        )
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(grades) { grade ->
            FilterChip(
                selected = selectedGrade == grade,
                onClick = { onGradeSelected(if (selectedGrade == grade) "" else grade) },
                label = { Text(grade, fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGenericActivitySheet(
    type: WorkoutType,
    onDismiss: () -> Unit,
    onSave: (Long, String, Int, Int, Int, String, String, String) -> Unit
) {
    val defaultName = stringResource(type.labelRes)
    val presets = remember(type) { PolishExerciseCatalog.presetsFor(type) }

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var title by remember { mutableStateOf(defaultName) }
    var selectedPreset by remember { mutableStateOf(presets.firstOrNull().orEmpty()) }
    var selectedGrade by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("60") }
    var kcalText by remember { mutableStateOf("") }
    var distanceKmText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(type.icon(), contentDescription = null, tint = type.accentColor())
                Text(defaultName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }

            InlineDateField(selectedDate = selectedDate, onDateSelected = { selectedDate = it })

            if (presets.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.workout_presets_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = if (selectedPreset == preset) "" else preset },
                            label = { Text(preset) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            if (type == WorkoutType.CLIMBING) {
                ClimbingGradeSelector(
                    selectedGrade = selectedGrade,
                    onGradeSelected = { selectedGrade = it }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nazwa sesji") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Czas (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (type.tracksDistance) {
                    OutlinedTextField(
                        value = distanceKmText,
                        onValueChange = { s -> distanceKmText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text(stringResource(R.string.workout_distance_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notatka (np. drogi / tempo / wrażenia)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val distMeters = ((distanceKmText.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toInt()
                    onSave(
                        selectedDate.toEpochDay(),
                        title,
                        durationText.toIntOrNull() ?: 0,
                        kcalText.toIntOrNull() ?: 0,
                        distMeters,
                        selectedPreset,
                        selectedGrade,
                        notes
                    )
                },
                enabled = (durationText.toIntOrNull() ?: 0) > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.workout_save_activity), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditWorkoutSheet(
    workout: WorkoutSessionWithDetails,
    onDismiss: () -> Unit,
    onSave: (Long, String, Int, Int, Int, String, String, String) -> Unit
) {
    val session = workout.session
    val presets = remember(session.type) { PolishExerciseCatalog.presetsFor(session.type) }

    var selectedDate by remember(session.id) { mutableStateOf(LocalDate.ofEpochDay(session.dateEpochDay)) }
    var title by remember(session.id) { mutableStateOf(session.title) }
    var durationText by remember(session.id) { mutableStateOf(session.durationMinutes.toString()) }
    var kcalText by remember(session.id) { mutableStateOf(if (session.caloriesBurned > 0) session.caloriesBurned.toString() else "") }
    var distanceText by remember(session.id) {
        val dist = workout.effectiveDistanceMeters()
        mutableStateOf(
            when {
                dist <= 0 -> ""
                session.type == WorkoutType.SWIMMING -> dist.toString()
                else -> "%.2f".format(Locale.US, dist / 1000.0)
            }
        )
    }
    var selectedPreset by remember(session.id) { mutableStateOf(session.subtypeTag) }
    var selectedGrade by remember(session.id) { mutableStateOf(session.peakGrade) }
    var notes by remember(session.id) { mutableStateOf(session.notes) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.edit_workout_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            InlineDateField(selectedDate = selectedDate, onDateSelected = { selectedDate = it })

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nazwa sesji") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Czas (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (session.type.tracksDistance) {
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { s ->
                            distanceText = if (session.type == WorkoutType.SWIMMING) {
                                s.filter(Char::isDigit)
                            } else {
                                s.filter { it.isDigit() || it == '.' || it == ',' }
                            }
                        },
                        label = {
                            Text(
                                stringResource(
                                    if (session.type == WorkoutType.SWIMMING) R.string.workout_distance_meters
                                    else R.string.workout_distance_km
                                )
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            if (presets.isNotEmpty() && session.type != WorkoutType.STRENGTH) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = if (selectedPreset == preset) "" else preset },
                            label = { Text(preset) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            if (session.type == WorkoutType.CLIMBING) {
                ClimbingGradeSelector(
                    selectedGrade = selectedGrade,
                    onGradeSelected = { selectedGrade = it }
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notatka") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val distMeters = if (session.type == WorkoutType.SWIMMING) {
                        distanceText.toIntOrNull() ?: 0
                    } else {
                        ((distanceText.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toInt()
                    }
                    onSave(
                        selectedDate.toEpochDay(),
                        title,
                        durationText.toIntOrNull() ?: 0,
                        kcalText.toIntOrNull() ?: 0,
                        distMeters,
                        selectedPreset,
                        selectedGrade,
                        notes
                    )
                },
                enabled = title.isNotBlank(),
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateWorkoutPlanSheet(
    onDismiss: () -> Unit,
    onSave: (String, List<PlanExerciseDraft>) -> Unit
) {
    var planName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscleGroup by remember { mutableStateOf<String?>(null) }
    var customExerciseName by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("10") }
    val draftExercises = remember { mutableStateListOf<PlanExerciseDraft>() }

    val catalogSuggestions = remember(searchQuery, selectedMuscleGroup) {
        PolishExerciseCatalog.strengthExercises.filter { item ->
            val matchGroup = selectedMuscleGroup == null || item.muscleGroup == selectedMuscleGroup
            val matchQuery = searchQuery.isBlank() || item.name.lowercase().contains(searchQuery.trim().lowercase())
            matchGroup && matchQuery
        }.take(10)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.plan_new), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

            OutlinedTextField(
                value = planName,
                onValueChange = { planName = it },
                label = { Text(stringResource(R.string.plan_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PolishExerciseCatalog.muscleGroups) { group ->
                    FilterChip(
                        selected = selectedMuscleGroup == group,
                        onClick = { selectedMuscleGroup = if (selectedMuscleGroup == group) null else group },
                        label = { Text(group) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    customExerciseName = it
                },
                label = { Text("Szukaj w bazie ćwiczeń PL lub wpisz własne") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(catalogSuggestions) { ex ->
                    AssistChip(
                        onClick = {
                            customExerciseName = ex.name
                            searchQuery = ex.name
                        },
                        label = { Text(ex.name) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { setsText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.plan_target_sets)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.plan_target_reps)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        if (customExerciseName.isNotBlank()) {
                            draftExercises.add(
                                PlanExerciseDraft(
                                    exerciseName = customExerciseName.trim(),
                                    targetSets = setsText.toIntOrNull()?.coerceAtLeast(1) ?: 3,
                                    targetReps = repsText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                                )
                            )
                            customExerciseName = ""
                            searchQuery = ""
                        }
                    },
                    enabled = customExerciseName.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }

            if (draftExercises.isNotEmpty()) {
                FitCard(contentPadding = PaddingValues(12.dp)) {
                    draftExercises.forEachIndexed { idx, ex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${ex.exerciseName} (${ex.targetSets}×${ex.targetReps})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { draftExercises.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(planName, draftExercises.toList()) },
                enabled = planName.isNotBlank() && draftExercises.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.plan_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStrengthWorkoutSheet(
    recentExercises: List<String>,
    lastExerciseSummary: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (Long, String, Int, Int, String, List<StrengthSetDraft>) -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var title by remember { mutableStateOf("Trening siłowy") }
    var durationText by remember { mutableStateOf("60") }
    var kcalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var exerciseName by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("8") }
    var weightText by remember { mutableStateOf("") }
    val addedSets = remember { mutableStateListOf<StrengthSetDraft>() }

    val previousBest = lastExerciseSummary[exerciseName.trim().lowercase()]
    val suggestions = remember(exerciseName, recentExercises) {
        val q = exerciseName.trim().lowercase()
        val combined = (recentExercises + PolishExerciseCatalog.strengthExercises.map { it.name }).distinct()
        if (q.isBlank()) combined.take(8) else combined.filter { it.lowercase().contains(q) }.take(8)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Szybki trening siłowy", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            InlineDateField(selectedDate = selectedDate, onDateSelected = { selectedDate = it })
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nazwa treningu (np. Push A, FBW)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Czas (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Kcal (opcj.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions) { item ->
                    AssistChip(onClick = { exerciseName = item }, label = { Text(item) })
                }
            }
            OutlinedTextField(
                value = exerciseName,
                onValueChange = { exerciseName = it },
                label = { Text("Ćwiczenie") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (previousBest != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.active_workout_prev_hint, previousBest),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter(Char::isDigit) },
                    label = { Text("Powt.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { s -> weightText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Ciężar (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                FilledTonalButton(
                    onClick = {
                        val reps = repsText.toIntOrNull() ?: 0
                        val weight = weightText.replace(',', '.').toFloatOrNull() ?: 0f
                        if (exerciseName.isNotBlank() && reps > 0) {
                            addedSets.add(StrengthSetDraft(exerciseName.trim(), reps, weight))
                        }
                    },
                    enabled = exerciseName.isNotBlank() && (repsText.toIntOrNull() ?: 0) > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }
            if (addedSets.isNotEmpty()) {
                FitCard(contentPadding = PaddingValues(12.dp)) {
                    addedSets.forEachIndexed { idx, set ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${idx + 1}. ${set.exerciseName} — ${set.reps} × ${WorkoutViewModel.formatWeight(set.weightKg)} kg",
                                style = MaterialTheme.typography.bodySmall
                            )
                            IconButton(onClick = { addedSets.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notatka (opcjonalnie)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        selectedDate.toEpochDay(),
                        title,
                        durationText.toIntOrNull() ?: 0,
                        kcalText.toIntOrNull() ?: 0,
                        notes,
                        addedSets.toList()
                    )
                },
                enabled = addedSets.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Zapisz trening (${addedSets.size} serii)", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSwimmingWorkoutSheet(
    defaultPoolLength: Int,
    onDismiss: () -> Unit,
    onSave: (Long, String, Int, Int, Int, Int, String, String) -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var title by remember { mutableStateOf("Basen") }
    var distanceText by remember { mutableStateOf("1000") }
    var durationText by remember { mutableStateOf("30") }
    var kcalText by remember { mutableStateOf("") }
    var poolLength by remember { mutableIntStateOf(defaultPoolLength) }
    var selectedStyle by remember { mutableStateOf("Kraul") }
    var notes by remember { mutableStateOf("") }

    val styles = remember { PolishExerciseCatalog.presetsFor(WorkoutType.SWIMMING) }
    val distance = distanceText.toIntOrNull() ?: 0
    val duration = durationText.toIntOrNull() ?: 0
    val lengths = if (poolLength > 0) distance / poolLength else 0
    val livePace = if (distance > 0 && duration > 0) {
        val secPer100 = ((duration * 60.0) / (distance / 100.0)).toInt()
        "%d:%02d /100m".format(secPer100 / 60, secPer100 % 60)
    } else "—"

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Nowy trening pływacki", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            InlineDateField(selectedDate = selectedDate, onDateSelected = { selectedDate = it })
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nazwa sesji") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = { distanceText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.workout_distance_meters)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Czas (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }
            FitCard(contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Długości: $lengths × ${poolLength}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text("Tempo: $livePace", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Basen:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(25, 50).forEach { len ->
                    FilterChip(selected = poolLength == len, onClick = { poolLength = len }, label = { Text("${len}m") })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(styles) { style ->
                    FilterChip(selected = selectedStyle == style, onClick = { selectedStyle = style }, label = { Text(style) })
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notatka (opcjonalnie)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        selectedDate.toEpochDay(),
                        title,
                        duration,
                        kcalText.toIntOrNull() ?: 0,
                        distance,
                        poolLength,
                        selectedStyle,
                        notes
                    )
                },
                enabled = distance > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("Zapisz basen", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}