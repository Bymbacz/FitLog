package com.example.fitlog.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.health.HealthConnectManager
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealEntry
import com.example.fitlog.data.local.SupplementItem
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.preferences.UserPreferencesRepository
import com.example.fitlog.data.repository.ActivityInsightsRepository
import com.example.fitlog.data.repository.FitLogRepository
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class DrinkPreset(
    val id: String,
    val name: String,
    val defaultVolumeMl: Int,
    val kcalPer100ml: Float = 0f,
    val proteinPer100ml: Float = 0f,
    val carbsPer100ml: Float = 0f,
    val fatPer100ml: Float = 0f
) {
    val isCaloric: Boolean get() = kcalPer100ml > 0f
    fun kcalFor(ml: Int): Int = ((kcalPer100ml * ml) / 100f).toInt()
    fun proteinFor(ml: Int): Int = ((proteinPer100ml * ml) / 100f).toInt()
    fun carbsFor(ml: Int): Int = ((carbsPer100ml * ml) / 100f).toInt()
    fun fatFor(ml: Int): Int = ((fatPer100ml * ml) / 100f).toInt()
}

val DefaultDrinkPresets = listOf(
    DrinkPreset("water", "Woda", 250),
    DrinkPreset("tea", "Herbata", 250),
    DrinkPreset("coffee_black", "Kawa czarna", 200, kcalPer100ml = 1f),
    DrinkPreset("coffee_milk", "Kawa z mlekiem", 250, kcalPer100ml = 18f, proteinPer100ml = 1.0f, carbsPer100ml = 1.5f, fatPer100ml = 0.8f),
    DrinkPreset("isotonic", "Izotonik", 500, kcalPer100ml = 24f, carbsPer100ml = 6.0f)
)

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
    val stepsCount: Int = 0,
    val stepsGoal: Int = 10000,
    val dailyStreak: Int = 0,
    val todayWorkouts: List<WorkoutSessionWithDetails> = emptyList(),
    val supplements: List<SupplementItem> = emptyList(),
    val takenSupplementIds: Set<Long> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: FitLogRepository,
    private val workoutRepository: WorkoutRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val insightsRepository: ActivityInsightsRepository,
    private val healthConnectManager: HealthConnectManager
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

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
                    stepsCount = habits?.stepsCount ?: 0,
                    stepsGoal = prefs.stepsGoal,
                    supplements = supplements,
                    takenSupplementIds = takenIds.toSet()
                )
            }
        }
        .combine(insightsRepository.observeInsights()) { ui, insights ->
            ui.copy(dailyStreak = insights.dailyHabitStreak)
        }
        .combine(workoutRepository.observeAllWorkouts()) { ui, allWorkouts ->
            val dayEpoch = ui.selectedDate.toEpochDay()
            ui.copy(todayWorkouts = allWorkouts.filter { it.session.dateEpochDay == dayEpoch })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState()
        )

    fun refreshHealthConnect() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            runCatching {
                if (healthConnectManager.hasAllPermissions()) {
                    healthConnectManager.syncLastDays(days = 14)
                }
            }
            _isRefreshing.value = false
        }
    }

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

    fun setWaterMl(targetMl: Int) {
        viewModelScope.launch {
            val delta = targetMl.coerceAtLeast(0) - uiState.value.waterMl
            if (delta != 0) {
                repository.addWater(selectedDate.value.toEpochDay(), delta)
            }
        }
    }

    fun logDrink(
        preset: DrinkPreset,
        volumeMl: Int,
        includeInDiet: Boolean,
        targetBlock: MealBlock
    ) {
        if (volumeMl <= 0) return
        val epochDay = selectedDate.value.toEpochDay()
        val now = LocalTime.now()
        val meal = if (includeInDiet && preset.kcalFor(volumeMl) > 0) {
            MealEntry(
                dateEpochDay = epochDay,
                timeMinutesOfDay = now.hour * 60 + now.minute,
                block = targetBlock,
                name = "${preset.name} (${volumeMl} ml)",
                kcal = preset.kcalFor(volumeMl),
                proteinG = preset.proteinFor(volumeMl),
                carbsG = preset.carbsFor(volumeMl),
                fatG = preset.fatFor(volumeMl)
            )
        } else null

        viewModelScope.launch {
            repository.logDrink(epochDay, volumeMl, meal)
        }
    }

    fun setSteps(steps: Int) {
        viewModelScope.launch {
            repository.updateSteps(selectedDate.value.toEpochDay(), steps, preserveHigher = false)
        }
    }

    fun addSteps(deltaSteps: Int) {
        viewModelScope.launch {
            repository.addSteps(selectedDate.value.toEpochDay(), deltaSteps)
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
            workoutRepository: WorkoutRepository,
            prefsRepository: UserPreferencesRepository,
            insightsRepository: ActivityInsightsRepository,
            healthConnectManager: HealthConnectManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    repository,
                    workoutRepository,
                    prefsRepository,
                    insightsRepository,
                    healthConnectManager
                ) as T
            }
        }
    }
}