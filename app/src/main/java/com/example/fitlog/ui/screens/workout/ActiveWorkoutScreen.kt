package com.example.fitlog.ui.screens.workout

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.R
import com.example.fitlog.data.local.WorkoutPlanWithExercises
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.repository.StrengthSetDraft
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class ActiveSetState(
    val repsText: String,
    val weightText: String,
    val isDone: Boolean = false
)
private typealias ActiveSetList = List<ActiveSetState>

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    planId: Long,
    workoutRepository: WorkoutRepository,
    onFinished: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var planWithEx by remember { mutableStateOf<WorkoutPlanWithExercises?>(null) }
    var lastSummaryMap by remember { mutableStateOf(emptyMap<String, String>()) }
    var exerciseSetsMap by remember { mutableStateOf(emptyMap<Int, ActiveSetList>()) }
    var isLoading by remember { mutableStateOf(true) }

    var currentExerciseIdx by remember { mutableIntStateOf(0) }
    var showSummaryStep by remember { mutableStateOf(false) }

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var restSecondsRemaining by remember { mutableIntStateOf(0) }
    var kcalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }

    LaunchedEffect(planId) {
        val loadedPlan = workoutRepository.getWorkoutPlanById(planId)
        val allWorkouts = workoutRepository.observeAllWorkouts().first()

        val summaryMap = linkedMapOf<String, String>()
        val lastWeightMap = linkedMapOf<String, Float>()
        allWorkouts
            .filter { it.session.type == WorkoutType.STRENGTH }
            .forEach { w ->
                w.strengthSets.groupBy { it.exerciseName.trim().lowercase() }.forEach { (key, sets) ->
                    if (!summaryMap.containsKey(key)) {
                        val best = sets.maxByOrNull { it.weightKg } ?: sets.first()
                        summaryMap[key] = "${sets.size}×${best.reps} @ ${WorkoutViewModel.formatWeight(best.weightKg)} kg"
                        lastWeightMap[key] = best.weightKg
                    }
                }
            }

        planWithEx = loadedPlan
        lastSummaryMap = summaryMap
        if (loadedPlan != null) {
            exerciseSetsMap = loadedPlan.orderedExercises().mapIndexed { idx, ex ->
                val defaultWeight = lastWeightMap[ex.exerciseName.trim().lowercase()]
                    ?.let { WorkoutViewModel.formatWeight(it) }
                    .orEmpty()
                idx to List(ex.targetSets) {
                    ActiveSetState(repsText = ex.targetReps.toString(), weightText = defaultWeight, isDone = false)
                }
            }.toMap()
        }
        isLoading = false
    }

    LaunchedEffect(isLoading, showSummaryStep) {
        while (!isLoading && !showSummaryStep) {
            delay(1000)
            elapsedSeconds++
        }
    }

    LaunchedEffect(restSecondsRemaining) {
        if (restSecondsRemaining > 0) {
            delay(1000)
            restSecondsRemaining--
            if (restSecondsRemaining == 0) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 220)
            }
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val plan = planWithEx
    if (plan == null || plan.orderedExercises().isEmpty()) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    val exercises = plan.orderedExercises()
    val elapsedFormatted = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Column {
                        Text(plan.plan.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (showSummaryStep) {
                                stringResource(R.string.active_workout_summary_title)
                            } else {
                                "${stringResource(R.string.active_workout_step, currentExerciseIdx + 1, exercises.size)} · $elapsedFormatted"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onFinished) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_cancel))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (showSummaryStep) {
            val completedDrafts = exercises.flatMapIndexed { idx, ex ->
                exerciseSetsMap[idx].orEmpty()
                    .filter { it.isDone }
                    .mapNotNull { set ->
                        val reps = set.repsText.toIntOrNull() ?: 0
                        val wt = set.weightText.replace(',', '.').toFloatOrNull() ?: 0f
                        if (reps > 0) StrengthSetDraft(ex.exerciseName, reps, wt) else null
                    }
            }
            val totalVolume = completedDrafts.sumOf { (it.reps * it.weightKg).toDouble() }.toInt()
            val durationMin = (elapsedSeconds / 60).coerceAtLeast(1)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FitCard {
                    SectionHeader(title = stringResource(R.string.active_workout_summary_title))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "$durationMin min",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.active_workout_completed_sets, completedDrafts.size),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.active_workout_total_volume, totalVolume),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Spalone kalorie (opcjonalnie)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notatka z treningu (opcjonalnie)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.weight(1f))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showSummaryStep = false },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.common_back))
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                workoutRepository.saveStrengthWorkout(
                                    dateEpochDay = LocalDate.now().toEpochDay(),
                                    title = plan.plan.name,
                                    durationMinutes = durationMin,
                                    caloriesBurned = kcalText.toIntOrNull() ?: 0,
                                    notes = notes,
                                    sets = completedDrafts
                                )
                                onFinished()
                            }
                        },
                        enabled = completedDrafts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.active_workout_save_finish), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            val currentExercise = exercises[currentExerciseIdx]
            val currentSets = exerciseSetsMap[currentExerciseIdx].orEmpty()
            val prevHint = lastSummaryMap[currentExercise.exerciseName.trim().lowercase()]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (currentExerciseIdx + 1f) / exercises.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                if (restSecondsRemaining > 0) {
                    FitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "${stringResource(R.string.active_workout_rest_title)}: %d:%02d".format(
                                        restSecondsRemaining / 60,
                                        restSecondsRemaining % 60
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { restSecondsRemaining += 30 }) { Text("+30s") }
                                TextButton(onClick = { restSecondsRemaining = 0 }) {
                                    Text(stringResource(R.string.active_workout_rest_skip))
                                }
                            }
                        }
                    }
                }

                FitCard {
                    Text(
                        text = currentExercise.exerciseName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cel: ${currentExercise.targetSets} × ${currentExercise.targetReps}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (prevHint != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.active_workout_prev_hint, prevHint),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(currentSets) { setIdx, setState ->
                        FitCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${setIdx + 1}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (setState.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(28.dp)
                                )
                                OutlinedTextField(
                                    value = setState.weightText,
                                    onValueChange = { s ->
                                        val clean = s.filter { it.isDigit() || it == '.' || it == ',' }
                                        val updated = currentSets.toMutableList()
                                        updated[setIdx] = setState.copy(weightText = clean)
                                        exerciseSetsMap = exerciseSetsMap + (currentExerciseIdx to updated)
                                    },
                                    label = { Text("kg") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                                OutlinedTextField(
                                    value = setState.repsText,
                                    onValueChange = { s ->
                                        val clean = s.filter(Char::isDigit)
                                        val updated = currentSets.toMutableList()
                                        updated[setIdx] = setState.copy(repsText = clean)
                                        exerciseSetsMap = exerciseSetsMap + (currentExerciseIdx to updated)
                                    },
                                    label = { Text("powt.") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                                FilledIconToggleButton(
                                    checked = setState.isDone,
                                    onCheckedChange = { checked ->
                                        val updated = currentSets.toMutableList()
                                        updated[setIdx] = setState.copy(isDone = checked)
                                        exerciseSetsMap = exerciseSetsMap + (currentExerciseIdx to updated)
                                        if (checked) {
                                            restSecondsRemaining = 90
                                        }
                                    },
                                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            }
                        }
                    }

                    item {
                        TextButton(
                            onClick = {
                                val last = currentSets.lastOrNull()
                                val updated = currentSets + ActiveSetState(
                                    repsText = last?.repsText ?: currentExercise.targetReps.toString(),
                                    weightText = last?.weightText.orEmpty(),
                                    isDone = false
                                )
                                exerciseSetsMap = exerciseSetsMap + (currentExerciseIdx to updated)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dodaj kolejną serię")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (currentExerciseIdx > 0) currentExerciseIdx-- },
                        enabled = currentExerciseIdx > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.active_workout_prev_ex))
                    }
                    Button(
                        onClick = {
                            if (currentExerciseIdx < exercises.lastIndex) {
                                currentExerciseIdx++
                            } else {
                                showSummaryStep = true
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (currentExerciseIdx < exercises.lastIndex) {
                                    R.string.active_workout_next_ex
                                } else {
                                    R.string.active_workout_finish
                                }
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}