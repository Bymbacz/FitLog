package com.example.fitlog.ui.screens.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealEntry
import com.example.fitlog.data.local.MealTemplate
import com.example.fitlog.data.repository.FitLogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class DietUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val mealsByBlock: Map<MealBlock, List<MealEntry>> = emptyMap(),
    val templates: List<MealTemplate> = emptyList(),
    val totalKcal: Int = 0,
    val totalProtein: Int = 0,
    val totalCarbs: Int = 0,
    val totalFat: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class DietViewModel(private val repository: FitLogRepository) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<DietUiState> = selectedDate
        .flatMapLatest { date ->
            combine(
                repository.observeMealsForDay(date.toEpochDay()),
                repository.observeMealTemplates()
            ) { meals, templates ->
                DietUiState(
                    selectedDate = date,
                    mealsByBlock = MealBlock.entries.associateWith { block ->
                        meals.filter { it.block == block }
                    },
                    templates = templates,
                    totalKcal = meals.sumOf { it.kcal },
                    totalProtein = meals.sumOf { it.proteinG },
                    totalCarbs = meals.sumOf { it.carbsG },
                    totalFat = meals.sumOf { it.fatG }
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DietUiState()
        )

    fun shiftDay(days: Long) {
        val next = selectedDate.value.plusDays(days)
        if (!next.isAfter(LocalDate.now())) {
            selectedDate.value = next
        }
    }

    fun addMeal(
        block: MealBlock,
        name: String,
        hour: Int,
        minute: Int,
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        saveAsTemplate: Boolean
    ) {
        if (name.isBlank()) return
        val minutesOfDay = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
        viewModelScope.launch {
            repository.addMeal(
                entry = MealEntry(
                    dateEpochDay = selectedDate.value.toEpochDay(),
                    timeMinutesOfDay = minutesOfDay,
                    block = block,
                    name = name.trim(),
                    kcal = kcal.coerceAtLeast(0),
                    proteinG = proteinG.coerceAtLeast(0),
                    carbsG = carbsG.coerceAtLeast(0),
                    fatG = fatG.coerceAtLeast(0)
                ),
                saveAsTemplate = saveAsTemplate
            )
        }
    }

    fun quickAddFromTemplate(block: MealBlock, template: MealTemplate) {
        val now = LocalTime.now()
        addMeal(
            block = block,
            name = template.name,
            hour = now.hour,
            minute = now.minute,
            kcal = template.kcal,
            proteinG = template.proteinG,
            carbsG = template.carbsG,
            fatG = template.fatG,
            saveAsTemplate = false
        )
    }

    fun deleteMeal(entry: MealEntry) {
        viewModelScope.launch { repository.deleteMeal(entry) }
    }

    fun deleteTemplate(template: MealTemplate) {
        viewModelScope.launch { repository.deleteMealTemplate(template) }
    }

    fun selectDate(date: LocalDate) {
        if (!date.isAfter(LocalDate.now())) {
            selectedDate.value = date
        }
    }

    fun updateMeal(entry: MealEntry, name: String, hour: Int, minute: Int, kcal: Int, p: Int, c: Int, f: Int) {
        if (name.isBlank()) return
        val mins = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
        viewModelScope.launch {
            repository.updateMeal(
                entry.copy(
                    name = name.trim(),
                    timeMinutesOfDay = mins,
                    kcal = kcal.coerceAtLeast(0),
                    proteinG = p.coerceAtLeast(0),
                    carbsG = c.coerceAtLeast(0),
                    fatG = f.coerceAtLeast(0)
                )
            )
        }
    }

    companion object {
        fun factory(repository: FitLogRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DietViewModel(repository) as T
                }
            }
    }
}