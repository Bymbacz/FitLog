package com.example.fitlog.ui.screens.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.R
import com.example.fitlog.data.repository.ActivityInsights
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.MacroCarbsColor
import com.example.fitlog.ui.components.SectionHeader
import com.example.fitlog.ui.components.pluralizePl

@Suppress("DEPRECATION")
@Composable
fun ActivityHeatmapCard(
    insights: ActivityInsights,
    onUpdateWeeklyGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val habitColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
    val workoutColor = MaterialTheme.colorScheme.primary
    var showGoalDialog by remember { mutableStateOf(false) }

    FitCard(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.streak_heatmap_title),
            action = {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showGoalDialog = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.streak_this_week_progress,
                                insights.thisWeekWorkoutsCount,
                                insights.weeklyWorkoutGoal
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.common_edit),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val daysText = "${insights.dailyHabitStreak} ${pluralizePl(insights.dailyHabitStreak, "dzień", "dni", "dni")}"
            StreakMetricTile(
                icon = {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (insights.dailyHabitStreak > 0) MacroCarbsColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                value = daysText,
                label = stringResource(R.string.streak_daily_label),
                modifier = Modifier.weight(1f)
            )
            StreakMetricTile(
                icon = {
                    Icon(
                        Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = if (insights.weeklyWorkoutStreak > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                value = stringResource(R.string.streak_weeks_value, insights.weeklyWorkoutStreak),
                label = stringResource(R.string.streak_weekly_label),
                modifier = Modifier.weight(1f)
            )
        }

        if (insights.heatmapWeeks.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))

            val dayLabels = listOf("Pn", "", "Śr", "", "Pt", "", "Nd")
            val labelStyle = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(24.dp)
                ) {
                    dayLabels.forEach { d ->
                        Box(
                            modifier = Modifier.height(16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (d.isNotEmpty()) {
                                Text(
                                    text = d,
                                    style = labelStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                insights.heatmapWeeks.forEach { weekDays ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekDays.forEach { cell ->
                            val cellColor = when {
                                cell.isFuture -> Color.Transparent
                                cell.level >= 2 -> workoutColor
                                cell.level == 1 -> habitColor
                                else -> emptyColor
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cellColor)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.heatmap_legend_less),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                listOf(emptyColor, habitColor, workoutColor).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Spacer(Modifier.width(2.dp))
                Text(
                    text = stringResource(R.string.heatmap_legend_more),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showGoalDialog) {
        var goalDraft by remember(insights.weeklyWorkoutGoal) { mutableIntStateOf(insights.weeklyWorkoutGoal) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.settings_weekly_workout_goal)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { if (goalDraft > 1) goalDraft-- },
                        enabled = goalDraft > 1
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null)
                    }
                    Text(
                        text = "$goalDraft",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { if (goalDraft < 14) goalDraft++ },
                        enabled = goalDraft < 14
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateWeeklyGoal(goalDraft)
                    showGoalDialog = false
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun StreakMetricTile(
    icon: @Composable () -> Unit,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}