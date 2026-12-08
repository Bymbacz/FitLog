package com.example.fitlog.ui.screens.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.*
import com.example.fitlog.data.preferences.UserPreferencesRepository
import com.example.fitlog.data.repository.PlanExerciseDraft
import com.example.fitlog.data.repository.StrengthSetDraft
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WorkoutUiState(
    val selectedFilterTypes: Set<WorkoutType> = emptySet(), // pusty = Wszystkie
    val favoriteTypes: Set<WorkoutType> = setOf(WorkoutType.STRENGTH, WorkoutType.SWIMMING, WorkoutType.CLIMBING),
    val defaultPoolLengthM: Int = 25,
    val workouts: List<WorkoutSessionWithDetails> = emptyList(),
    val plans: List<WorkoutPlanWithExercises> = emptyList(),
    val weeklyCount: Int = 0,
    val weeklyKcal: Int = 0,
    val weeklyPrimaryMetricLabel: String = "Czas (7d)",
    val weeklyPrimaryMetricValue: String = "0 min",
    val recentExerciseNames: List<String> = emptyList(),
    val lastExerciseSummary: Map<String, String> = emptyMap(),
    val lastExerciseWeight: Map<String, Float> = emptyMap()
)

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    private val filterTypesFlow = MutableStateFlow<Set<WorkoutType>>(emptySet())

    val uiState: StateFlow<WorkoutUiState> = combine(
        repository.observeAllWorkouts(),
        repository.observeWorkoutPlans(),
        prefsRepository.preferencesFlow,
        filterTypesFlow
    ) { allWorkouts, plans, prefs, selectedTypes ->
        val filtered = if (selectedTypes.isEmpty()) {
            allWorkouts
        } else {
            allWorkouts.filter { selectedTypes.contains(it.session.type) }
        }

        val weekCutoff = LocalDate.now().minusDays(6).toEpochDay()
        val last7Days = filtered.filter { it.session.dateEpochDay >= weekCutoff }

        val singleSelected = selectedTypes.singleOrNull()
        val (metricLabel, metricValue) = when {
            singleSelected == WorkoutType.SWIMMING -> {
                val meters = last7Days.sumOf { it.effectiveDistanceMeters() }
                "Dystans (7d)" to "$meters m"
            }
            singleSelected != null && singleSelected.tracksDistance -> {
                val km = last7Days.sumOf { it.effectiveDistanceMeters() } / 1000.0
                "Dystans (7d)" to "%.1f km".format(km)
            }
            singleSelected == WorkoutType.STRENGTH -> {
                val vol = last7Days.sumOf { it.totalVolumeKg().toDouble() }.toInt()
                "Objętość (7d)" to "$vol kg"
            }
            else -> {
                val mins = last7Days.sumOf { it.session.durationMinutes }
                "Czas (7d)" to "$mins min"
            }
        }

        // Ostatni wynik dla każdego ćwiczenia siłowego (używany też w Trybie aktywnego treningu)
        val lastSummary = linkedMapOf<String, String>()
        val lastWeight = linkedMapOf<String, Float>()
        val originalNames = linkedMapOf<String, String>()
        allWorkouts
            .filter { it.session.type == WorkoutType.STRENGTH }
            .forEach { workout ->
                workout.strengthSets.groupBy { it.exerciseName.trim().lowercase() }.forEach { (key, sets) ->
                    if (key.isNotBlank() && !lastSummary.containsKey(key)) {
                        val best = sets.maxByOrNull { it.weightKg } ?: sets.first()
                        lastSummary[key] = "${sets.size}×${best.reps} @ ${formatWeight(best.weightKg)} kg"
                        lastWeight[key] = best.weightKg
                        originalNames[key] = sets.first().exerciseName.trim()
                    }
                }
            }

        WorkoutUiState(
            selectedFilterTypes = selectedTypes,
            favoriteTypes = prefs.favoriteWorkoutTypes,
            defaultPoolLengthM = prefs.defaultPoolLengthM,
            workouts = filtered,
            plans = plans,
            weeklyCount = last7Days.size,
            weeklyKcal = last7Days.sumOf { it.session.caloriesBurned },
            weeklyPrimaryMetricLabel = metricLabel,
            weeklyPrimaryMetricValue = metricValue,
            recentExerciseNames = originalNames.values.take(10),
            lastExerciseSummary = lastSummary,
            lastExerciseWeight = lastWeight
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkoutUiState()
    )

    fun applyFilter(types: Set<WorkoutType>) {
        filterTypesFlow.value = types
    }

    fun toggleFavorite(type: WorkoutType) {
        viewModelScope.launch { prefsRepository.toggleFavoriteWorkoutType(type) }
    }

    fun addStrengthWorkout(
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        notes: String,
        sets: List<StrengthSetDraft>,
        dateEpochDay: Long,
    ) {
        viewModelScope.launch {
            repository.saveStrengthWorkout(
                dateEpochDay = LocalDate.now().toEpochDay(),
                title = title,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                notes = notes,
                sets = sets,
            )
        }
    }

    fun addSwimmingWorkout(
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceMeters: Int,
        poolLengthMeters: Int,
        style: String,
        notes: String,
        dateEpochDay: Long
    ) {
        viewModelScope.launch {
            repository.saveSwimmingWorkout(
                dateEpochDay = LocalDate.now().toEpochDay(),
                title = title,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                distanceMeters = distanceMeters,
                poolLengthMeters = poolLengthMeters,
                style = style,
                notes = notes
            )
        }
    }

    fun addGenericActivity(
        type: WorkoutType,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceMeters: Int,
        subtypeTag: String,
        notes: String,
        dateEpochDay: Long,
        peakGrade: String = ""
    ) {
        viewModelScope.launch {
            repository.saveGenericActivity(
                dateEpochDay = LocalDate.now().toEpochDay(),
                type = type,
                title = title,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                distanceMeters = distanceMeters,
                subtypeTag = subtypeTag,
                notes = notes,
                peakGrade = peakGrade
            )
        }
    }

    fun createPlan(name: String, exercises: List<PlanExerciseDraft>) {
        viewModelScope.launch { repository.saveWorkoutPlan(name, exercises) }
    }

    fun deletePlan(plan: WorkoutPlan) {
        viewModelScope.launch { repository.deleteWorkoutPlan(plan) }
    }

    fun deleteWorkout(session: WorkoutSession) {
        viewModelScope.launch { repository.deleteWorkout(session) }
    }

    fun updateWorkout(
        existing: WorkoutSessionWithDetails,
        dateEpochDay: Long,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceMeters: Int,
        subtypeTag: String,
        notes: String,
        peakGrade: String = ""
    ) {
        viewModelScope.launch {
            val updatedSession = existing.session.copy(
                dateEpochDay = dateEpochDay,
                title = title.ifBlank { existing.session.title }.trim(),
                durationMinutes = durationMinutes.coerceAtLeast(0),
                caloriesBurned = caloriesBurned.coerceAtLeast(0),
                distanceMeters = distanceMeters.coerceAtLeast(0),
                subtypeTag = subtypeTag.trim(),
                notes = notes.trim(),
                peakGrade = peakGrade.trim()
            )
            val updatedSwim = existing.swimmingDetail?.copy(distanceMeters = distanceMeters.coerceAtLeast(0))
            repository.updateWorkoutSession(updatedSession, updatedSwim)
        }
    }

    companion object {
        fun formatWeight(weight: Float): String =
            if (weight % 1f == 0f) weight.toInt().toString() else "%.1f".format(weight)

        fun factory(
            repository: WorkoutRepository,
            prefsRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WorkoutViewModel(repository, prefsRepository) as T
            }
        }
    }
}