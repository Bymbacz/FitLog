package com.example.fitlog.ui.screens.progress

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.ui.components.AnimatedLineChart
import com.example.fitlog.ui.components.ChartPoint
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ExercisePrStats(
    val exerciseName: String,
    val maxWeightKg: Float,
    val bestEstimated1RmKg: Float,
    val bestSetLabel: String,
    val progressionPoints: List<ChartPoint>
)

/**
 * Wzór Epleya: 1RM = weight * (1 + reps / 30). Dla 1 powtórzenia 1RM = weight.
 */
private fun estimate1RmEpley(weightKg: Float, reps: Int): Float {
    if (weightKg <= 0f || reps <= 0) return 0f
    return if (reps == 1) weightKg else weightKg * (1f + reps / 30f)
}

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
        val perExerciseSessions = linkedMapOf<String, MutableList<Pair<Long, List<com.example.fitlog.data.local.StrengthSet>>>>()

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
            val prSet = allSets.maxByOrNull { it.weightKg }
            val best1RmSet = allSets.maxByOrNull { estimate1RmEpley(it.weightKg, it.reps) }
            val best1Rm = best1RmSet?.let { estimate1RmEpley(it.weightKg, it.reps) } ?: 0f

            val points = sessions.mapNotNull { (epochDay, sets) ->
                val sessionMax1Rm = sets.maxOfOrNull { estimate1RmEpley(it.weightKg, it.reps) } ?: 0f
                if (sessionMax1Rm <= 0f) null
                else ChartPoint(
                    label = LocalDate.ofEpochDay(epochDay).format(fmt),
                    value = sessionMax1Rm
                )
            }

            val bestSetStr = best1RmSet?.let {
                val w = if (it.weightKg % 1f == 0f) it.weightKg.toInt().toString() else "%.1f".format(it.weightKg)
                "${it.reps}×${w}kg"
            } ?: "—"

            ExercisePrStats(
                exerciseName = displayNames[key] ?: key,
                maxWeightKg = prSet?.weightKg ?: 0f,
                bestEstimated1RmKg = best1Rm,
                bestSetLabel = bestSetStr,
                progressionPoints = points
            )
        }.sortedByDescending { it.progressionPoints.size }
    }

    var selectedName by remember(statsByExercise) {
        mutableStateOf(statsByExercise.firstOrNull()?.exerciseName)
    }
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

        // Wybór ćwiczenia z historii
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(statsByExercise) { item ->
                FilterChip(
                    selected = item.exerciseName == activeStats.exerciseName,
                    onClick = { selectedName = item.exerciseName },
                    label = { Text(item.exerciseName, maxLines = 1) },
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3 odznaki PR / 1RM / Najlepsza seria
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PrStatBox(
                label = stringResource(R.string.strength_pr_weight),
                value = "%.1f kg".format(activeStats.maxWeightKg),
                highlight = true
            )
            PrStatBox(
                label = stringResource(R.string.strength_est_1rm),
                value = "%.1f kg".format(activeStats.bestEstimated1RmKg),
                highlight = false
            )
            PrStatBox(
                label = stringResource(R.string.strength_best_set),
                value = activeStats.bestSetLabel,
                highlight = false
            )
        }

        Spacer(Modifier.height(14.dp))

        AnimatedLineChart(
            points = activeStats.progressionPoints,
            lineColor = MaterialTheme.colorScheme.primary,
            unit = "kg (1RM)"
        )
    }
}

@Composable
private fun PrStatBox(label: String, value: String, highlight: Boolean) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}