package com.example.fitlog.ui.screens.progress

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.StrengthSet
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.ui.components.AnimatedLineChart
import com.example.fitlog.ui.components.ChartPoint
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class StrengthChartMode(val label: String) {
    ONE_RM("1RM"),
    MAX_WEIGHT("Ciężar"),
    MAX_REPS("Powtórzenia")
}

private data class ExercisePrStats(
    val exerciseName: String,
    val sessionsCount: Int,
    val isBodyweightOnly: Boolean,
    val maxWeightKg: Float,
    val bestEstimated1RmKg: Float,
    val bestSetLabel: String,
    val maxRepsInSet: Int,
    val maxRepsInSession: Int,
    val oneRmPoints: List<ChartPoint>,
    val weightPoints: List<ChartPoint>,
    val repsPoints: List<ChartPoint>
)

private fun estimate1RmEpley(weightKg: Float, reps: Int): Float {
    if (weightKg <= 0f || reps <= 0) return 0f
    return if (reps == 1) weightKg else weightKg * (1f + reps / 30f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthAnalyticsCard(
    allWorkouts: List<WorkoutSessionWithDetails>,
    modifier: Modifier = Modifier
) {
    val fmt = remember { DateTimeFormatter.ofPattern("d.MM", Locale.getDefault()) }

    val statsByExercise = remember(allWorkouts) {
        val strengthSessions = allWorkouts
            .filter { it.session.type == WorkoutType.STRENGTH && it.strengthSets.isNotEmpty() }
            .sortedBy { it.session.dateEpochDay }

        val displayNames = linkedMapOf<String, String>()
        val perExerciseSessions = linkedMapOf<String, MutableList<Pair<Long, List<StrengthSet>>>>()

        strengthSessions.forEach { w ->
            w.strengthSets.groupBy { it.exerciseName.trim().lowercase() }.forEach { (key, sets) ->
                if (key.isNotBlank()) {
                    displayNames.putIfAbsent(key, sets.first().exerciseName.trim())
                    perExerciseSessions.getOrPut(key) { mutableListOf() }.add(w.session.dateEpochDay to sets)
                }
            }
        }

        perExerciseSessions.map { (key, sessions) ->
            val allSets = sessions.flatMap { it.second }
            val maxWeight = allSets.maxOfOrNull { it.weightKg } ?: 0f
            val isBodyweightOnly = maxWeight <= 0f

            val best1RmSet = allSets.maxByOrNull { estimate1RmEpley(it.weightKg, it.reps) }
            val best1Rm = best1RmSet?.let { estimate1RmEpley(it.weightKg, it.reps) } ?: 0f
            val maxRepsSet = allSets.maxOfOrNull { it.reps } ?: 0
            val maxRepsSession = sessions.maxOfOrNull { (_, sets) -> sets.sumOf { it.reps } } ?: 0

            val oneRmPts = sessions.mapNotNull { (day, sets) ->
                val v = sets.maxOfOrNull { estimate1RmEpley(it.weightKg, it.reps) } ?: 0f
                if (v <= 0f) null else ChartPoint(LocalDate.ofEpochDay(day).format(fmt), v)
            }
            val weightPts = sessions.mapNotNull { (day, sets) ->
                val v = sets.maxOfOrNull { it.weightKg } ?: 0f
                if (v <= 0f) null else ChartPoint(LocalDate.ofEpochDay(day).format(fmt), v)
            }
            val repsPts = sessions.mapNotNull { (day, sets) ->
                val v = (sets.maxOfOrNull { it.reps } ?: 0).toFloat()
                if (v <= 0f) null else ChartPoint(LocalDate.ofEpochDay(day).format(fmt), v)
            }

            val bestSetStr = if (isBodyweightOnly) {
                "$maxRepsSet powt."
            } else {
                best1RmSet?.let {
                    val w = if (it.weightKg % 1f == 0f) it.weightKg.toInt().toString() else "%.1f".format(it.weightKg)
                    "${it.reps}×${w}kg"
                } ?: "—"
            }

            ExercisePrStats(
                exerciseName = displayNames[key] ?: key,
                sessionsCount = sessions.size,
                isBodyweightOnly = isBodyweightOnly,
                maxWeightKg = maxWeight,
                bestEstimated1RmKg = best1Rm,
                bestSetLabel = bestSetStr,
                maxRepsInSet = maxRepsSet,
                maxRepsInSession = maxRepsSession,
                oneRmPoints = oneRmPts,
                weightPoints = weightPts,
                repsPoints = repsPts
            )
        }.sortedByDescending { it.sessionsCount }
    }

    var selectedName by remember(statsByExercise) {
        mutableStateOf(statsByExercise.firstOrNull()?.exerciseName)
    }
    var showExercisePicker by remember { mutableStateOf(false) }
    var chartMode by remember { mutableStateOf(StrengthChartMode.ONE_RM) }

    val activeStats = statsByExercise.firstOrNull { it.exerciseName == selectedName } ?: statsByExercise.firstOrNull()

    FitCard(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.strength_analytics_title),
            action = {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
        Spacer(Modifier.height(10.dp))

        if (activeStats == null) {
            Text(
                text = stringResource(R.string.strength_analytics_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@FitCard
        }

        // Wyszukiwalny przycisk wyboru ćwiczenia (zamiast przewijania chipów w bok)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showExercisePicker = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeStats.exerciseName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.strength_choose_exercise),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Statystyki: automatycznie Kalistenika (powtórzenia) lub Siłownia (kg + 1RM)
        if (activeStats.isBodyweightOnly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrStatBox(
                    label = stringResource(R.string.strength_pr_reps),
                    value = "${activeStats.maxRepsInSet} powt.",
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                PrStatBox(
                    label = stringResource(R.string.strength_max_session_reps),
                    value = "${activeStats.maxRepsInSession} powt.",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                PrStatBox(
                    label = stringResource(R.string.strength_sessions_count),
                    value = "${activeStats.sessionsCount}",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))
            AnimatedLineChart(
                points = activeStats.repsPoints,
                lineColor = MaterialTheme.colorScheme.primary,
                unit = "powt."
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrStatBox(
                    label = "Rekord (PR)",
                    value = "%.1f kg".format(activeStats.maxWeightKg),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                PrStatBox(
                    label = "Szac. 1RM",
                    value = "%.1f kg".format(activeStats.bestEstimated1RmKg),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                PrStatBox(
                    label = "Top seria",
                    value = activeStats.bestSetLabel,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StrengthChartMode.entries.forEach { mode ->
                    FilterChip(
                        selected = chartMode == mode,
                        onClick = { chartMode = mode },
                        label = { Text(mode.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            val (points, unit) = when (chartMode) {
                StrengthChartMode.ONE_RM -> activeStats.oneRmPoints to "kg (1RM)"
                StrengthChartMode.MAX_WEIGHT -> activeStats.weightPoints to "kg"
                StrengthChartMode.MAX_REPS -> activeStats.repsPoints to "powt."
            }
            AnimatedLineChart(
                points = points,
                lineColor = MaterialTheme.colorScheme.primary,
                unit = unit
            )
        }
    }

    if (showExercisePicker) {
        var searchQuery by remember { mutableStateOf("") }
        val filtered = remember(searchQuery, statsByExercise) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) statsByExercise else statsByExercise.filter { it.exerciseName.lowercase().contains(q) }
        }

        ModalBottomSheet(
            onDismissRequest = { showExercisePicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.strength_choose_exercise),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.strength_search_exercise)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.exerciseName }) { ex ->
                        val isSelected = ex.exerciseName == activeStats?.exerciseName
                        val prSummary = if (ex.isBodyweightOnly) {
                            "PR: ${ex.maxRepsInSet} powt."
                        } else {
                            "PR: %.1f kg".format(ex.maxWeightKg)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedName = ex.exerciseName
                                    showExercisePicker = false
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${ex.sessionsCount} sesji · $prSummary",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrStatBox(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}