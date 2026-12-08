package com.example.fitlog.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.SupplementItem
import com.example.fitlog.data.preferences.UserPreferencesRepository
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
    val takenSupplementIds: Set<Long> = emptySet(),
    val stepsCount: Int = 0,
    val stepsGoal: Int = 10000,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: FitLogRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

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
                repository.observeTakenSupplementIds(epochDay),
                prefsRepository.preferencesFlow
            ) { meals, habits, supplements, takenIds, prefs ->
                DashboardUiState(
                    selectedDate = date,
                    kcalTotal = meals.sumOf { it.kcal },
                    kcalGoal = prefs.kcalGoal,
                    proteinG = meals.sumOf { it.proteinG },
                    proteinGoalG = prefs.proteinGoalG,
                    carbsG = meals.sumOf { it.carbsG },
                    carbsGoalG = prefs.carbsGoalG,
                    fatG = meals.sumOf { it.fatG },
                    fatGoalG = prefs.fatGoalG,
                    mealsCount = meals.size,
                    waterMl = habits?.waterMl ?: 0,
                    waterGoalMl = prefs.waterGoalMl,
                    supplements = supplements,
                    takenSupplementIds = takenIds.toSet(),
                    stepsCount = habits?.stepsCount ?: 0,
                    stepsGoal = prefs.stepsGoal,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState()
        )

    fun shiftDay(days: Long) {
        selectDate(selectedDate.value.plusDays(days))
    }

    fun selectDate(date: LocalDate) {
        if (!date.isAfter(LocalDate.now())) {
            selectedDate.value = date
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
        fun factory(
            repository: FitLogRepository,
            prefsRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(repository, prefsRepository) as T
            }
        }
    }
}