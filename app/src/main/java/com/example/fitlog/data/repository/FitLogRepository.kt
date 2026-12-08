package com.example.fitlog.data.repository

import com.example.fitlog.data.local.*
import kotlinx.coroutines.flow.Flow

class FitLogRepository(private val dao: FitLogDao) {

    fun observeMealsForDay(epochDay: Long): Flow<List<MealEntry>> =
        dao.observeMealsForDay(epochDay)

    suspend fun addMeal(
        entry: MealEntry,
        saveAsTemplate: Boolean,
        templateBlocks: Set<MealBlock> = setOf(entry.block)
    ) {
        dao.insertMeal(entry)
        if (saveAsTemplate) {
            dao.insertMealTemplate(
                MealTemplate(
                    name = entry.name,
                    kcal = entry.kcal,
                    proteinG = entry.proteinG,
                    carbsG = entry.carbsG,
                    fatG = entry.fatG,
                    allowedBlocks = templateBlocks.ifEmpty { setOf(entry.block) }
                )
            )
        }
    }

    suspend fun deleteMeal(entry: MealEntry) = dao.deleteMeal(entry)

    fun observeMealTemplates(): Flow<List<MealTemplate>> = dao.observeMealTemplates()

    suspend fun deleteMealTemplate(template: MealTemplate) = dao.deleteMealTemplate(template)

    fun observeDailyHabits(epochDay: Long): Flow<DailyHabits?> = dao.observeDailyHabits(epochDay)

    suspend fun addWater(epochDay: Long, deltaMl: Int) {
        val current = dao.getDailyHabitsOnce(epochDay) ?: DailyHabits(dateEpochDay = epochDay)
        val updatedMl = (current.waterMl + deltaMl).coerceAtLeast(0)
        dao.upsertDailyHabits(current.copy(waterMl = updatedMl))
    }

    suspend fun logDrink(
        epochDay: Long,
        volumeMl: Int,
        mealEntry: MealEntry?
    ) {
        if (volumeMl > 0) {
            addWater(epochDay, volumeMl)
        }
        if (mealEntry != null) {
            dao.insertMeal(mealEntry)
        }
    }

    fun observeActiveSupplements(): Flow<List<SupplementItem>> = dao.observeActiveSupplements()

    fun observeTakenSupplementIds(epochDay: Long): Flow<List<Long>> =
        dao.observeTakenSupplementIds(epochDay)

    suspend fun ensureDefaultSupplements() {
        if (dao.countSupplements() == 0) {
            dao.insertSupplement(SupplementItem(name = "Kreatyna", dosage = "5 g"))
            dao.insertSupplement(SupplementItem(name = "Witamina D3", dosage = "4000 IU"))
            dao.insertSupplement(SupplementItem(name = "Omega-3", dosage = "2 kaps."))
        }
    }

    suspend fun addSupplement(name: String, dosage: String) {
        dao.insertSupplement(SupplementItem(name = name.trim(), dosage = dosage.trim()))
    }

    suspend fun deleteSupplement(item: SupplementItem) = dao.deleteSupplement(item)

    suspend fun toggleSupplement(epochDay: Long, supplementId: Long, currentlyTaken: Boolean) {
        if (currentlyTaken) {
            dao.deleteSupplementLog(epochDay, supplementId)
        } else {
            dao.insertSupplementLog(SupplementLog(dateEpochDay = epochDay, supplementId = supplementId))
        }
    }

    suspend fun updateSteps(epochDay: Long, steps: Int, preserveHigher: Boolean = false) {
        val current = dao.getDailyHabitsOnce(epochDay) ?: DailyHabits(dateEpochDay = epochDay)
        val cleanSteps = steps.coerceAtLeast(0)
        val finalSteps = if (preserveHigher) maxOf(current.stepsCount, cleanSteps) else cleanSteps
        dao.upsertDailyHabits(current.copy(stepsCount = finalSteps))
    }

    suspend fun addSteps(epochDay: Long, deltaSteps: Int) {
        val current = dao.getDailyHabitsOnce(epochDay) ?: DailyHabits(dateEpochDay = epochDay)
        val updated = (current.stepsCount + deltaSteps).coerceAtLeast(0)
        dao.upsertDailyHabits(current.copy(stepsCount = updated))
    }

    suspend fun updateMeal(entry: MealEntry) = dao.insertMeal(entry)

    suspend fun addMealWithExtras(
        entry: MealEntry,
        templateToSave: MealTemplate? = null,
        liquidVolumeMl: Int = 0
    ) {
        dao.insertMeal(entry)
        if (templateToSave != null) {
            dao.insertMealTemplate(templateToSave)
        }
        if (liquidVolumeMl > 0) {
            addWater(entry.dateEpochDay, liquidVolumeMl)
        }
    }

    suspend fun copyBlockFromPreviousDay(targetEpochDay: Long, block: MealBlock): Int {
        val previousMeals = dao.getMealsForDayAndBlockOnce(targetEpochDay - 1L, block)
        previousMeals.forEach { old ->
            dao.insertMeal(
                old.copy(
                    id = 0L,
                    dateEpochDay = targetEpochDay
                )
            )
        }
        return previousMeals.size
    }
}