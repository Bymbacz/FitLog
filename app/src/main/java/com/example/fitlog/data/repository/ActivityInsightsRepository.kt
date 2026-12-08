package com.example.fitlog.data.repository

import com.example.fitlog.data.local.FitLogDao
import com.example.fitlog.data.local.WorkoutDao
import com.example.fitlog.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class HeatmapDay(
    val date: LocalDate,
    val level: Int, // 0 = brak aktywności, 1 = nawyki/dieta, 2 = dzień z treningiem
    val isFuture: Boolean
)

data class ActivityInsights(
    val dailyHabitStreak: Int = 0,
    val loggedToday: Boolean = false,
    val weeklyWorkoutStreak: Int = 0,
    val thisWeekWorkoutsCount: Int = 0,
    val weeklyWorkoutGoal: Int = 3,
    val heatmapWeeks: List<List<HeatmapDay>> = emptyList() // 12 kolumn x 7 wierszy (Pn..Nd)
)

class ActivityInsightsRepository(
    private val fitLogDao: FitLogDao,
    private val workoutDao: WorkoutDao,
    private val prefsRepository: UserPreferencesRepository
) {
    fun observeInsights(): Flow<ActivityInsights> {
        val today = LocalDate.now()
        val sinceEpoch = today.minusDays(365).toEpochDay()

        return combine(
            fitLogDao.observeMealDaysSince(sinceEpoch),
            fitLogDao.observeHabitDaysSince(sinceEpoch),
            fitLogDao.observeSupplementDaysSince(sinceEpoch),
            workoutDao.observeAllWorkouts(),
            prefsRepository.preferencesFlow
        ) { mealDays, habitDays, suppDays, workouts, prefs ->
            val now = LocalDate.now()
            val todayEpoch = now.toEpochDay()

            val workoutDaySet = workouts.map { it.session.dateEpochDay }.toSet()
            val anyActivityDaySet = buildSet {
                addAll(mealDays)
                addAll(habitDays)
                addAll(suppDays)
                addAll(workoutDaySet)
            }

            // 1. Dzienny Streak nawyków (jeśli dziś jeszcze nic nie wpisano, seria z wczoraj nadal żyje!)
            val loggedToday = anyActivityDaySet.contains(todayEpoch)
            var cursor = if (loggedToday) todayEpoch else todayEpoch - 1L
            var dailyStreak = 0
            while (anyActivityDaySet.contains(cursor)) {
                dailyStreak++
                cursor--
            }

            // 2. Tygodniowy Streak treningowy (wg celu tygodniowego, np. 3 treningi/tydzień)
            val goal = prefs.weeklyWorkoutGoal.coerceAtLeast(1)
            val currentMonday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val workoutsByMonday = workouts.groupingBy { w ->
                LocalDate.ofEpochDay(w.session.dateEpochDay)
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }.eachCount()

            val thisWeekCount = workoutsByMonday[currentMonday] ?: 0
            var weekCursor = if (thisWeekCount >= goal) currentMonday else currentMonday.minusWeeks(1)
            var weeklyStreak = 0
            while ((workoutsByMonday[weekCursor] ?: 0) >= goal) {
                weeklyStreak++
                weekCursor = weekCursor.minusWeeks(1)
            }

            // 3. Heatmapa ostatnich 12 pełnych tygodni (Pn..Nd)
            val startMonday = currentMonday.minusWeeks(11)
            val weeks = (0 until 12).map { weekOffset ->
                val monday = startMonday.plusWeeks(weekOffset.toLong())
                (0 until 7).map { dayOffset ->
                    val d = monday.plusDays(dayOffset.toLong())
                    val ep = d.toEpochDay()
                    val isFuture = d.isAfter(now)
                    val level = when {
                        isFuture -> 0
                        workoutDaySet.contains(ep) -> 2
                        anyActivityDaySet.contains(ep) -> 1
                        else -> 0
                    }
                    HeatmapDay(date = d, level = level, isFuture = isFuture)
                }
            }

            ActivityInsights(
                dailyHabitStreak = dailyStreak,
                loggedToday = loggedToday,
                weeklyWorkoutStreak = weeklyStreak,
                thisWeekWorkoutsCount = thisWeekCount,
                weeklyWorkoutGoal = goal,
                heatmapWeeks = weeks
            )
        }
    }
}