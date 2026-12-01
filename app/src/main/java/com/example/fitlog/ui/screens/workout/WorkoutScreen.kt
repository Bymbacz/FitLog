package com.example.fitlog.ui.screens.workout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.repository.StrengthSetDraft
import com.example.fitlog.ui.components.CardBorderColor
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WorkoutScreen(viewModel: WorkoutViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showStrengthSheet by remember { mutableStateOf(false) }
    var showSwimmingSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Nagłówek ekranu
        item {
            Text(
                text = "Treningi",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Karta szybkiego podsumowania 7 dni (reaguje na filtr)
        item {
            FitCard(contentPadding = PaddingValues(16.dp)) {
                SectionHeader(title = "Ostatnie 7 dni · ${state.selectedFilter.label}")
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

        // Dwa czytelne przyciski szybkiego dodawania (Siłownia / Basen)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { showStrengthSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("+ Siłownia", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = { showSwimmingSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(Icons.Rounded.Pool, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("+ Basen", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Chipy filtrujące
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkoutFilter.entries.forEach { filter ->
                    val selected = state.selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text(filter.label) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        // Lista historii treningów
        if (state.workouts.isEmpty()) {
            item {
                FitCard {
                    Text(
                        text = "Brak zapisanych treningów dla wybranego filtra.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Dodaj pierwszą sesję na siłowni lub basenie powyżej.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.workouts, key = { it.session.id }) { workout ->
                WorkoutHistoryCard(
                    workout = workout,
                    onDelete = { viewModel.deleteWorkout(workout.session) }
                )
            }
        }
    }

    if (showStrengthSheet) {
        AddStrengthWorkoutSheet(
            recentExercises = state.recentExerciseNames,
            lastExerciseSummary = state.lastExerciseSummary,
            onDismiss = { showStrengthSheet = false },
            onSave = { title, duration, kcal, notes, sets ->
                viewModel.addStrengthWorkout(title, duration, kcal, notes, sets)
                showStrengthSheet = false
            }
        )
    }

    if (showSwimmingSheet) {
        AddSwimmingWorkoutSheet(
            onDismiss = { showSwimmingSheet = false },
            onSave = { title, duration, kcal, distance, poolLength, style, notes ->
                viewModel.addSwimmingWorkout(title, duration, kcal, distance, poolLength, style, notes)
                showSwimmingSheet = false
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
private fun WorkoutHistoryCard(
    workout: WorkoutSessionWithDetails,
    onDelete: () -> Unit
) {
    val session = workout.session
    val isSwimming = session.type == WorkoutType.SWIMMING
    val accentColor = if (isSwimming) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM, EEE", Locale("pl", "PL")) }
    val dateText = LocalDate.ofEpochDay(session.dateEpochDay).format(dateFormatter)

    FitCard {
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
                        imageVector = if (isSwimming) Icons.Rounded.Pool else Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
                    contentDescription = "Usuń trening",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = CardBorderColor, thickness = 0.7.dp)
        Spacer(Modifier.height(10.dp))

        if (isSwimming) {
            val detail = workout.swimmingDetail
            if (detail != null) {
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
        } else {
            val grouped = workout.strengthSets.groupBy { it.exerciseName }
            if (grouped.isEmpty()) {
                Text(
                    text = "Brak zapisanych serii",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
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
private fun AddStrengthWorkoutSheet(
    recentExercises: List<String>,
    lastExerciseSummary: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String, List<StrengthSetDraft>) -> Unit
) {
    var title by remember { mutableStateOf("Trening siłowy") }
    var durationText by remember { mutableStateOf("60") }
    var kcalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var exerciseName by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("8") }
    var weightText by remember { mutableStateOf("") }
    val addedSets = remember { mutableStateListOf<StrengthSetDraft>() }

    // Podpowiedź poprzedniego wyniku dla wpisanego ćwiczenia (widoczny progres!)
    val previousBest = lastExerciseSummary[exerciseName.trim().lowercase()]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nowy trening siłowy",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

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

            HorizontalDivider(color = CardBorderColor)

            Text(
                text = "DODAJ SERIE ĆWICZEŃ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (recentExercises.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentExercises) { recent ->
                        AssistChip(
                            onClick = { exerciseName = recent },
                            label = { Text(recent) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = exerciseName,
                onValueChange = { exerciseName = it },
                label = { Text("Ćwiczenie (np. Wyciskanie ławka)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Baner progresu z poprzedniej sesji
            if (previousBest != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Poprzedni wynik: $previousBest",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    onValueChange = { input ->
                        weightText = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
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
                    Icon(Icons.Rounded.Add, contentDescription = "Dodaj serię")
                }
            }

            // Lista dodanych serii w tej sesji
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
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { addedSets.removeAt(idx) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Usuń serię",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, String, String) -> Unit
) {
    var title by remember { mutableStateOf("Basen") }
    var distanceText by remember { mutableStateOf("1000") }
    var durationText by remember { mutableStateOf("30") }
    var kcalText by remember { mutableStateOf("") }
    var poolLength by remember { mutableIntStateOf(25) }
    var selectedStyle by remember { mutableStateOf("Kraul") }
    var notes by remember { mutableStateOf("") }

    val styles = listOf("Kraul", "Żabka", "Grzbiet", "Mieszany")
    val distance = distanceText.toIntOrNull() ?: 0
    val duration = durationText.toIntOrNull() ?: 0
    val lengths = if (poolLength > 0) distance / poolLength else 0
    val livePace = if (distance > 0 && duration > 0) {
        val secPer100 = ((duration * 60.0) / (distance / 100.0)).toInt()
        "%d:%02d /100m".format(secPer100 / 60, secPer100 % 60)
    } else "—"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nowy trening pływacki",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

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
                    label = { Text("Dystans (m)") },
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

            // Podgląd przeliczeń na żywo
            FitCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Długości: $lengths × ${poolLength}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Tempo: $livePace",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Basen:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(25, 50).forEach { len ->
                    FilterChip(
                        selected = poolLength == len,
                        onClick = { poolLength = len },
                        label = { Text("${len}m") },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(styles) { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = { selectedStyle = style },
                        label = { Text(style) },
                        shape = RoundedCornerShape(10.dp)
                    )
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