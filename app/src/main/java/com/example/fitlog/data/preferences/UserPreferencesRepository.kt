package com.example.fitlog.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.fitlog.data.local.WorkoutType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fitlog_prefs")

enum class AppThemePreset(val label: String, val subtitle: String, val isLight: Boolean) {
    GRAPHITE_MINT("Graphite Mint", "Ciemny grafit · mięta", false),
    AMOLED_BLACK("AMOLED Black", "Czysta czerń · mięta", false),
    OCEAN_DARK("Ocean Dark", "Granatowy ciemny · błękit", false),
    CLEAN_LIGHT("Clean Light", "Jasny minimalistyczny", true)
}

data class UserPreferences(
    val themePreset: AppThemePreset = AppThemePreset.GRAPHITE_MINT,
    val kcalGoal: Int = 2500,
    val proteinGoalG: Int = 170,
    val carbsGoalG: Int = 280,
    val fatGoalG: Int = 75,
    val waterGoalMl: Int = 2500,
    val stepsGoal: Int = 10000,
    val weeklyWorkoutGoal: Int = 3,
    val defaultPoolLengthM: Int = 25,
    val favoriteWorkoutTypes: Set<WorkoutType> = setOf(
        WorkoutType.STRENGTH,
        WorkoutType.SWIMMING,
        WorkoutType.CLIMBING
    ),
    // Powiadomienia i własne godziny
    val weeklyReminderEnabled: Boolean = false,
    val weeklyReminderDayOfWeek: Int = 7, // 1 = Poniedziałek ... 7 = Niedziela
    val weeklyReminderHour: Int = 19,
    val weeklyReminderMinute: Int = 0,
    val monthlyReminderEnabled: Boolean = false,
    val monthlyReminderHour: Int = 19,
    val monthlyReminderMinute: Int = 0,
    val dailyHabitsReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 18,
    val dailyReminderMinute: Int = 0,
    // Auto-synchronizacja Health Connect
    val autoHealthSyncEnabled: Boolean = true,
    val lastHealthSyncMillis: Long = 0L,
    val onboardingCompleted: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val KCAL_GOAL = intPreferencesKey("kcal_goal")
        val PROTEIN_GOAL = intPreferencesKey("protein_goal")
        val CARBS_GOAL = intPreferencesKey("carbs_goal")
        val FAT_GOAL = intPreferencesKey("fat_goal")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val STEPS_GOAL = intPreferencesKey("steps_goal")
        val WEEKLY_WORKOUT_GOAL = intPreferencesKey("weekly_workout_goal")
        val POOL_LENGTH = intPreferencesKey("pool_length")
        val FAVORITE_WORKOUTS = stringSetPreferencesKey("favorite_workout_types")

        val WEEKLY_REMINDER = booleanPreferencesKey("weekly_reminder")
        val WEEKLY_DAY = intPreferencesKey("weekly_reminder_day")
        val WEEKLY_HOUR = intPreferencesKey("weekly_reminder_hour")
        val WEEKLY_MINUTE = intPreferencesKey("weekly_reminder_minute")

        val MONTHLY_REMINDER = booleanPreferencesKey("monthly_reminder")
        val MONTHLY_HOUR = intPreferencesKey("monthly_reminder_hour")
        val MONTHLY_MINUTE = intPreferencesKey("monthly_reminder_minute")

        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val DAILY_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_MINUTE = intPreferencesKey("daily_reminder_minute")

        val AUTO_HEALTH_SYNC = booleanPreferencesKey("auto_health_sync")
        val LAST_HEALTH_SYNC_MILLIS = longPreferencesKey("last_health_sync_millis")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_PRESET]
            val preset = AppThemePreset.entries.firstOrNull { it.name == themeName }
                ?: AppThemePreset.GRAPHITE_MINT

            val favSet = prefs[Keys.FAVORITE_WORKOUTS]
                ?.mapNotNull { runCatching { WorkoutType.valueOf(it) }.getOrNull() }
                ?.toSet()
                ?: setOf(WorkoutType.STRENGTH, WorkoutType.SWIMMING, WorkoutType.CLIMBING)

            UserPreferences(
                themePreset = preset,
                kcalGoal = prefs[Keys.KCAL_GOAL] ?: 2500,
                proteinGoalG = prefs[Keys.PROTEIN_GOAL] ?: 170,
                carbsGoalG = prefs[Keys.CARBS_GOAL] ?: 280,
                fatGoalG = prefs[Keys.FAT_GOAL] ?: 75,
                waterGoalMl = prefs[Keys.WATER_GOAL] ?: 2500,
                stepsGoal = prefs[Keys.STEPS_GOAL] ?: 10000,
                weeklyWorkoutGoal = (prefs[Keys.WEEKLY_WORKOUT_GOAL] ?: 3).coerceIn(1, 14),
                defaultPoolLengthM = prefs[Keys.POOL_LENGTH] ?: 25,
                favoriteWorkoutTypes = favSet,
                weeklyReminderEnabled = prefs[Keys.WEEKLY_REMINDER] ?: false,
                weeklyReminderDayOfWeek = (prefs[Keys.WEEKLY_DAY] ?: 7).coerceIn(1, 7),
                weeklyReminderHour = (prefs[Keys.WEEKLY_HOUR] ?: 19).coerceIn(0, 23),
                weeklyReminderMinute = (prefs[Keys.WEEKLY_MINUTE] ?: 0).coerceIn(0, 59),
                monthlyReminderEnabled = prefs[Keys.MONTHLY_REMINDER] ?: false,
                monthlyReminderHour = (prefs[Keys.MONTHLY_HOUR] ?: 19).coerceIn(0, 23),
                monthlyReminderMinute = (prefs[Keys.MONTHLY_MINUTE] ?: 0).coerceIn(0, 59),
                dailyHabitsReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
                dailyReminderHour = (prefs[Keys.DAILY_HOUR] ?: 18).coerceIn(0, 23),
                dailyReminderMinute = (prefs[Keys.DAILY_MINUTE] ?: 0).coerceIn(0, 59),
                autoHealthSyncEnabled = prefs[Keys.AUTO_HEALTH_SYNC] ?: true,
                lastHealthSyncMillis = prefs[Keys.LAST_HEALTH_SYNC_MILLIS] ?: 0L,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            )
        }

    suspend fun updateThemePreset(preset: AppThemePreset) {
        context.dataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun updateGoals(
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        waterMl: Int,
        stepsGoal: Int,
        weeklyWorkoutGoal: Int = 3,
        poolLengthM: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KCAL_GOAL] = kcal.coerceIn(800, 10000)
            prefs[Keys.PROTEIN_GOAL] = proteinG.coerceIn(20, 600)
            prefs[Keys.CARBS_GOAL] = carbsG.coerceIn(0, 1000)
            prefs[Keys.FAT_GOAL] = fatG.coerceIn(10, 400)
            prefs[Keys.WATER_GOAL] = waterMl.coerceIn(500, 10000)
            prefs[Keys.STEPS_GOAL] = stepsGoal.coerceIn(1000, 100000)
            prefs[Keys.WEEKLY_WORKOUT_GOAL] = weeklyWorkoutGoal.coerceIn(1, 14)
            prefs[Keys.POOL_LENGTH] = if (poolLengthM == 50) 50 else 25
        }
    }

    suspend fun toggleFavoriteWorkoutType(type: WorkoutType) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_WORKOUTS]
                ?: setOf(WorkoutType.STRENGTH.name, WorkoutType.SWIMMING.name, WorkoutType.CLIMBING.name)
            prefs[Keys.FAVORITE_WORKOUTS] = if (current.contains(type.name)) {
                current - type.name
            } else {
                current + type.name
            }
        }
    }

    suspend fun updateReminders(weekly: Boolean, monthly: Boolean, daily: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEEKLY_REMINDER] = weekly
            prefs[Keys.MONTHLY_REMINDER] = monthly
            prefs[Keys.DAILY_REMINDER] = daily
        }
    }

    suspend fun updateWeeklyReminderSchedule(dayOfWeek: Int, hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEEKLY_DAY] = dayOfWeek.coerceIn(1, 7)
            prefs[Keys.WEEKLY_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.WEEKLY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateMonthlyReminderSchedule(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.MONTHLY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateDailyReminderSchedule(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DAILY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateAutoHealthSync(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_HEALTH_SYNC] = enabled }
    }

    suspend fun updateLastHealthSyncMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_HEALTH_SYNC_MILLIS] = millis }
    }

    suspend fun updateWeeklyWorkoutGoal(goal: Int) {
        context.dataStore.edit { it[Keys.WEEKLY_WORKOUT_GOAL] = goal.coerceIn(1, 14) }
    }

    suspend fun completeOnboarding(
        kcalGoal: Int? = null,
        waterGoalMl: Int? = null,
        weeklyWorkoutGoal: Int? = null
    ) {
        context.dataStore.edit { prefs ->
            kcalGoal?.let { prefs[Keys.KCAL_GOAL] = it.coerceIn(800, 10000) }
            waterGoalMl?.let { prefs[Keys.WATER_GOAL] = it.coerceIn(500, 10000) }
            weeklyWorkoutGoal?.let { prefs[Keys.WEEKLY_WORKOUT_GOAL] = it.coerceIn(1, 14) }
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun resetOnboarding() {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = false }
    }
}