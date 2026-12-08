package com.example.fitlog.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FitLogDao {

    // --- POSIŁKI ---
    @Query("SELECT * FROM meal_entries WHERE dateEpochDay = :epochDay ORDER BY timeMinutesOfDay ASC")
    fun observeMealsForDay(epochDay: Long): Flow<List<MealEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(entry: MealEntry)

    @Delete
    suspend fun deleteMeal(entry: MealEntry)

    // --- SZABLONY POSIŁKÓW (WŁASNA BAZA) ---
    @Query("SELECT * FROM meal_templates ORDER BY name ASC")
    fun observeMealTemplates(): Flow<List<MealTemplate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealTemplate(template: MealTemplate)

    @Delete
    suspend fun deleteMealTemplate(template: MealTemplate)

    // --- WODA I NAWYKI ---
    @Query("SELECT * FROM daily_habits WHERE dateEpochDay = :epochDay")
    fun observeDailyHabits(epochDay: Long): Flow<DailyHabits?>

    @Query("SELECT * FROM daily_habits WHERE dateEpochDay = :epochDay")
    suspend fun getDailyHabitsOnce(epochDay: Long): DailyHabits?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyHabits(habits: DailyHabits)

    // --- SUPLEMENTY ---
    @Query("SELECT * FROM supplement_items WHERE isActive = 1 ORDER BY id ASC")
    fun observeActiveSupplements(): Flow<List<SupplementItem>>

    @Query("SELECT COUNT(*) FROM supplement_items")
    suspend fun countSupplements(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplement(item: SupplementItem)

    @Delete
    suspend fun deleteSupplement(item: SupplementItem)

    @Query("SELECT supplementId FROM supplement_logs WHERE dateEpochDay = :epochDay")
    fun observeTakenSupplementIds(epochDay: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplementLog(log: SupplementLog)

    @Query("DELETE FROM supplement_logs WHERE dateEpochDay = :epochDay AND supplementId = :supplementId")
    suspend fun deleteSupplementLog(epochDay: Long, supplementId: Long)

    // --- ZAPYTANIA ZAKRESOWE POD EKSPORT MARKDOWN ---
    @Query("SELECT * FROM meal_entries WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay ASC, timeMinutesOfDay ASC")
    suspend fun getMealsInRange(startDay: Long, endDay: Long): List<MealEntry>

    @Query("SELECT * FROM daily_habits WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay ASC")
    suspend fun getHabitsInRange(startDay: Long, endDay: Long): List<DailyHabits>

    @Query("SELECT * FROM supplement_items WHERE isActive = 1 ORDER BY id ASC")
    suspend fun getActiveSupplementsOnce(): List<SupplementItem>

    @Query("SELECT * FROM supplement_logs WHERE dateEpochDay BETWEEN :startDay AND :endDay")
    suspend fun getSupplementLogsInRange(startDay: Long, endDay: Long): List<SupplementLog>

    @Query("SELECT * FROM meal_entries")
    suspend fun getAllMealsOnce(): List<MealEntry>

    @Query("SELECT * FROM meal_templates")
    suspend fun getAllMealTemplatesOnce(): List<MealTemplate>

    @Query("SELECT * FROM daily_habits")
    suspend fun getAllHabitsOnce(): List<DailyHabits>

    @Query("SELECT * FROM supplement_items")
    suspend fun getAllSupplementsOnce(): List<SupplementItem>

    @Query("SELECT * FROM supplement_logs")
    suspend fun getAllSupplementLogsOnce(): List<SupplementLog>

    @Query("SELECT * FROM meal_entries WHERE dateEpochDay = :epochDay AND block = :block ORDER BY timeMinutesOfDay ASC")
    suspend fun getMealsForDayAndBlockOnce(epochDay: Long, block: MealBlock): List<MealEntry>

    @Query("SELECT DISTINCT dateEpochDay FROM meal_entries WHERE dateEpochDay >= :sinceEpochDay")
    fun observeMealDaysSince(sinceEpochDay: Long): Flow<List<Long>>

    @Query("SELECT dateEpochDay FROM daily_habits WHERE dateEpochDay >= :sinceEpochDay AND (waterMl > 0 OR stepsCount > 0)")
    fun observeHabitDaysSince(sinceEpochDay: Long): Flow<List<Long>>

    @Query("SELECT DISTINCT dateEpochDay FROM supplement_logs WHERE dateEpochDay >= :sinceEpochDay")
    fun observeSupplementDaysSince(sinceEpochDay: Long): Flow<List<Long>>
}