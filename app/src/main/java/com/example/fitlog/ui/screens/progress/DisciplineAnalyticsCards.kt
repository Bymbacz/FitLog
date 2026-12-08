package com.example.fitlog.ui.screens.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.workout.ClimbingGrades
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import com.example.fitlog.ui.components.accentColor
import com.example.fitlog.ui.components.icon
import kotlin.math.roundToInt

private data class SportBreakdownItem(
    val type: WorkoutType,
    val sessionsCount: Int,
    val totalMinutes: Int,
    val sharePercent: Int
)

@Composable
fun DisciplineBreakdownCard(
    workoutsInRange: List<WorkoutSessionWithDetails>,
    modifier: Modifier = Modifier
) {
    val breakdown = remember(workoutsInRange) {
        val totalMin = workoutsInRange.sumOf { it.session.durationMinutes }.coerceAtLeast(1)
        workoutsInRange
            .groupBy { it.session.type }
            .map { (type, list) ->
                val mins = list.sumOf { it.session.durationMinutes }
                SportBreakdownItem(
                    type = type,
                    sessionsCount = list.size,
                    totalMinutes = mins,
                    sharePercent = ((mins * 100f) / totalMin).roundToInt().coerceAtLeast(1)
                )
            }
            .sortedByDescending { it.totalMinutes }
    }

    if (breakdown.isEmpty()) return

    FitCard(modifier = modifier) {
        SectionHeader(title = stringResource(R.string.breakdown_title))
        Spacer(Modifier.height(12.dp))

        // Poziomy pasek udziału procentowego dyscyplin
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            breakdown.forEach { item ->
                Box(
                    modifier = Modifier
                        .weight(item.totalMinutes.coerceAtLeast(1).toFloat())
                        .fillMaxHeight()
                        .background(item.type.accentColor())
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            breakdown.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(item.type.accentColor())
                        )
                        Icon(
                            imageVector = item.type.icon(),
                            contentDescription = null,
                            tint = item.type.accentColor(),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(item.type.labelRes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val sessWord = com.example.fitlog.ui.components.pluralizePl(item.sessionsCount, "sesja", "sesje", "sesji")
                    Text(
                        text = "${item.sharePercent}%  ·  ${item.sessionsCount} $sessWord · ${formatMinutesShort(item.totalMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DisciplinePrCard(
    type: WorkoutType,
    allWorkouts: List<WorkoutSessionWithDetails>,
    modifier: Modifier = Modifier
) {
    val sessions = remember(type, allWorkouts) {
        allWorkouts.filter { it.session.type == type }
    }
    if (sessions.isEmpty()) return

    val accent = type.accentColor()
    val stats: List<Pair<String, String>> = remember(type, sessions) {
        when (type) {
            WorkoutType.CLIMBING -> {
                val bestGrade = sessions
                    .map { it.session.peakGrade }
                    .filter { it.isNotBlank() }
                    .maxByOrNull { ClimbingGrades.rankOf(it) } ?: "—"
                val topPreset = sessions
                    .map { it.session.subtypeTag }
                    .filter { it.isNotBlank() }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }?.key ?: "—"
                listOf(
                    "Rekord wyceny" to bestGrade,
                    "Łącznie sesji" to "${sessions.size}",
                    "Główny styl" to topPreset
                )
            }
            WorkoutType.SWIMMING -> {
                val maxDist = sessions.maxOfOrNull { it.effectiveDistanceMeters() } ?: 0
                val totalKm = sessions.sumOf { it.effectiveDistanceMeters() } / 1000.0
                val bestPaceSec = sessions.mapNotNull { w ->
                    val d = w.effectiveDistanceMeters()
                    val m = w.session.durationMinutes
                    if (d > 0 && m > 0) ((m * 60.0) / (d / 100.0)).toInt() else null
                }.minOrNull()
                val paceStr = bestPaceSec?.let { "%d:%02d /100m".format(it / 60, it % 60) } ?: "—"
                listOf(
                    "Najdłuższy PR" to "$maxDist m",
                    "Top tempo" to paceStr,
                    "Łącznie" to "%.1f km".format(totalKm)
                )
            }
            else -> if (type.tracksDistance) {
                val maxDistKm = (sessions.maxOfOrNull { it.effectiveDistanceMeters() } ?: 0) / 1000.0
                val totalKm = sessions.sumOf { it.effectiveDistanceMeters() } / 1000.0
                val bestPaceSecPerKm = sessions.mapNotNull { w ->
                    val d = w.effectiveDistanceMeters()
                    val m = w.session.durationMinutes
                    if (d >= 500 && m > 0) ((m * 60.0) / (d / 1000.0)).toInt() else null
                }.minOrNull()
                val paceStr = bestPaceSecPerKm?.let { "%d:%02d /km".format(it / 60, it % 60) } ?: "—"
                listOf(
                    "Najdłuższy PR" to "%.1f km".format(maxDistKm),
                    "Top tempo" to paceStr,
                    "Łącznie" to "%.1f km".format(totalKm)
                )
            } else {
                val maxDur = sessions.maxOfOrNull { it.session.durationMinutes } ?: 0
                val totalMin = sessions.sumOf { it.session.durationMinutes }
                val avgMin = totalMin / sessions.size.coerceAtLeast(1)
                listOf(
                    "Najdłuższa PR" to "$maxDur min",
                    "Śr. czas" to "$avgMin min",
                    "Łącznie" to formatMinutesShort(totalMin)
                )
            }
        }
    }

    FitCard(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.discipline_pr_title, stringResource(type.labelRes)),
            action = {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stats.forEachIndexed { idx, (label, value) ->
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 0) accent else MaterialTheme.colorScheme.onSurface,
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
        }
    }
}

private fun formatMinutesShort(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}