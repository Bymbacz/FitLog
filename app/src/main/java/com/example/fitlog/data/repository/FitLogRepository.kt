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
        val updated = current.copy(waterMl = (current.waterMl + deltaMl).coerceAtLeast(0))
        dao.upsertDailyHabits(updated)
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

    suspend fun updateSteps(epochDay: Long, steps: Int) {
        val current = dao.getDailyHabitsOnce(epochDay) ?: DailyHabits(dateEpochDay = epochDay)
        dao.upsertDailyHabits(current.copy(stepsCount = steps.coerceAtLeast(0)))
    }

    suspend fun updateMeal(entry: MealEntry) = dao.insertMeal(entry)
}