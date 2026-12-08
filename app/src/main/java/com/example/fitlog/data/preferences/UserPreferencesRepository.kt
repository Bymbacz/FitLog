package com.example.fitlog.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import com.example.fitlog.data.local.WorkoutType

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
    val defaultPoolLengthM: Int = 25,
    val favoriteWorkoutTypes: Set<WorkoutType> = setOf(
        WorkoutType.STRENGTH,
        WorkoutType.SWIMMING,
        WorkoutType.CLIMBING
    ),
    val stepsGoal: Int = 10000,
    val weeklyReminderEnabled: Boolean = false,
    val monthlyReminderEnabled: Boolean = false,
    val dailyHabitsReminderEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val KCAL_GOAL = intPreferencesKey("kcal_goal")
        val PROTEIN_GOAL = intPreferencesKey("protein_goal")
        val CARBS_GOAL = intPreferencesKey("carbs_goal")
        val FAT_GOAL = intPreferencesKey("fat_goal")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val POOL_LENGTH = intPreferencesKey("pool_length")
        val FAVORITE_WORKOUTS = stringSetPreferencesKey("favorite_workout_types")
        val STEPS_GOAL = intPreferencesKey("steps_goal")
        val WEEKLY_REMINDER = booleanPreferencesKey("weekly_reminder")
        val MONTHLY_REMINDER = booleanPreferencesKey("monthly_reminder")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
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
                defaultPoolLengthM = prefs[Keys.POOL_LENGTH] ?: 25,
                favoriteWorkoutTypes = favSet,
                stepsGoal = prefs[Keys.STEPS_GOAL] ?: 10000,
                weeklyReminderEnabled = prefs[Keys.WEEKLY_REMINDER] ?: false,
                monthlyReminderEnabled = prefs[Keys.MONTHLY_REMINDER] ?: false,
                dailyHabitsReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false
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
        poolLengthM: Int,
        stepsGoal: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KCAL_GOAL] = kcal.coerceIn(800, 10000)
            prefs[Keys.PROTEIN_GOAL] = proteinG.coerceIn(20, 600)
            prefs[Keys.CARBS_GOAL] = carbsG.coerceIn(0, 1000)
            prefs[Keys.FAT_GOAL] = fatG.coerceIn(10, 400)
            prefs[Keys.WATER_GOAL] = waterMl.coerceIn(500, 10000)
            prefs[Keys.POOL_LENGTH] = if (poolLengthM == 50) 50 else 25
            prefs[Keys.STEPS_GOAL] = stepsGoal.coerceIn(1000, 100000)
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
}