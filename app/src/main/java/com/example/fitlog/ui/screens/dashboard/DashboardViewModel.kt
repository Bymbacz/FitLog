package com.example.fitlog.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.SupplementItem
import com.example.fitlog.data.repository.FitLogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val kcalTotal: Int = 0,
    val kcalGoal: Int = 2500,
    val proteinG: Int = 0,
    val proteinGoalG: Int = 170,
    val carbsG: Int = 0,
    val carbsGoalG: Int = 280,
    val fatG: Int = 0,
    val fatGoalG: Int = 75,
    val mealsCount: Int = 0,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val supplements: List<SupplementItem> = emptyList(),
    val takenSupplementIds: Set<Long> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(private val repository: FitLogRepository) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            repository.ensureDefaultSupplements()
        }
    }

    val uiState: StateFlow<DashboardUiState> = selectedDate
        .flatMapLatest { date ->
            val epochDay = date.toEpochDay()
            combine(
                repository.observeMealsForDay(epochDay),
                repository.observeDailyHabits(epochDay),
                repository.observeActiveSupplements(),
                repository.observeTakenSupplementIds(epochDay)
            ) { meals, habits, supplements, takenIds ->
                DashboardUiState(
                    selectedDate = date,
                    kcalTotal = meals.sumOf { it.kcal },
                    proteinG = meals.sumOf { it.proteinG },
                    carbsG = meals.sumOf { it.carbsG },
                    fatG = meals.sumOf { it.fatG },
                    mealsCount = meals.size,
                    waterMl = habits?.waterMl ?: 0,
                    waterGoalMl = habits?.waterGoalMl ?: 2500,
                    supplements = supplements,
                    takenSupplementIds = takenIds.toSet()
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState()
        )

    fun shiftDay(days: Long) {
        val next = selectedDate.value.plusDays(days)
        if (!next.isAfter(LocalDate.now())) {
            selectedDate.value = next
        }
    }

    fun addWater(deltaMl: Int) {
        viewModelScope.launch {
            repository.addWater(selectedDate.value.toEpochDay(), deltaMl)
        }
    }

    fun toggleSupplement(supplementId: Long) {
        val taken = uiState.value.takenSupplementIds.contains(supplementId)
        viewModelScope.launch {
            repository.toggleSupplement(selectedDate.value.toEpochDay(), supplementId, taken)
        }
    }

    fun addSupplement(name: String, dosage: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addSupplement(name, dosage)
        }
    }

    fun deleteSupplement(item: SupplementItem) {
        viewModelScope.launch {
            repository.deleteSupplement(item)
        }
    }

    companion object {
        fun factory(repository: FitLogRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(repository) as T
                }
            }
    }
}