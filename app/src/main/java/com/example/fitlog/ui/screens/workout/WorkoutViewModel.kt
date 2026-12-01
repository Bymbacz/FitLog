package com.example.fitlog.ui.screens.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.WorkoutSession
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.repository.StrengthSetDraft
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class WorkoutFilter(val label: String) {
    ALL("Wszystkie"),
    STRENGTH("Siłownia"),
    SWIMMING("Basen")
}

data class WorkoutUiState(
    val selectedFilter: WorkoutFilter = WorkoutFilter.ALL,
    val workouts: List<WorkoutSessionWithDetails> = emptyList(),
    val weeklyCount: Int = 0,
    val weeklyKcal: Int = 0,
    val weeklyPrimaryMetricLabel: String = "Objętość (7d)",
    val weeklyPrimaryMetricValue: String = "0 kg",
    val recentExerciseNames: List<String> = emptyList(),
    val lastExerciseSummary: Map<String, String> = emptyMap()
)

class WorkoutViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val filterFlow = MutableStateFlow(WorkoutFilter.ALL)

    val uiState: StateFlow<WorkoutUiState> = combine(
        repository.observeAllWorkouts(),
        filterFlow
    ) { allWorkouts, filter ->
        val filtered = when (filter) {
            WorkoutFilter.ALL -> allWorkouts
            WorkoutFilter.STRENGTH -> allWorkouts.filter { it.session.type == WorkoutType.STRENGTH }
            WorkoutFilter.SWIMMING -> allWorkouts.filter { it.session.type == WorkoutType.SWIMMING }
        }

        val weekCutoff = LocalDate.now().minusDays(6).toEpochDay()
        val last7Days = filtered.filter { it.session.dateEpochDay >= weekCutoff }

        val (metricLabel, metricValue) = when (filter) {
            WorkoutFilter.SWIMMING -> {
                val meters = last7Days.sumOf { it.swimmingDetail?.distanceMeters ?: 0 }
                "Dystans (7d)" to "$meters m"
            }
            WorkoutFilter.STRENGTH -> {
                val volume = last7Days.sumOf { it.totalVolumeKg().toDouble() }.toInt()
                "Objętość (7d)" to "$volume kg"
            }
            WorkoutFilter.ALL -> {
                val minutes = last7Days.sumOf { it.session.durationMinutes }
                "Czas (7d)" to "$minutes min"
            }
        }

        // Wyciągamy ostatni zapisany wynik każdego ćwiczenia (lista jest posortowana od najnowszych)
        val lastByExercise = linkedMapOf<String, String>()
        val originalNames = linkedMapOf<String, String>()
        allWorkouts
            .filter { it.session.type == WorkoutType.STRENGTH }
            .forEach { workout ->
                workout.strengthSets.groupBy { it.exerciseName.trim().lowercase() }.forEach { (key, sets) ->
                    if (key.isNotBlank() && !lastByExercise.containsKey(key)) {
                        val best = sets.maxByOrNull { it.weightKg } ?: sets.first()
                        val weightStr = formatWeight(best.weightKg)
                        lastByExercise[key] = "${sets.size}×${best.reps} @ $weightStr kg"
                        originalNames[key] = sets.first().exerciseName.trim()
                    }
                }
            }

        WorkoutUiState(
            selectedFilter = filter,
            workouts = filtered,
            weeklyCount = last7Days.size,
            weeklyKcal = last7Days.sumOf { it.session.caloriesBurned },
            weeklyPrimaryMetricLabel = metricLabel,
            weeklyPrimaryMetricValue = metricValue,
            recentExerciseNames = originalNames.values.take(8),
            lastExerciseSummary = lastByExercise
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkoutUiState()
    )

    fun setFilter(filter: WorkoutFilter) {
        filterFlow.value = filter
    }

    fun addStrengthWorkout(
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        notes: String,
        sets: List<StrengthSetDraft>
    ) {
        viewModelScope.launch {
            repository.saveStrengthWorkout(
                dateEpochDay = LocalDate.now().toEpochDay(),
                title = title,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                notes = notes,
                sets = sets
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
        notes: String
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

    fun deleteWorkout(session: WorkoutSession) {
        viewModelScope.launch { repository.deleteWorkout(session) }
    }

    companion object {
        fun formatWeight(weight: Float): String =
            if (weight % 1f == 0f) weight.toInt().toString() else "%.1f".format(weight)

        fun factory(repository: WorkoutRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WorkoutViewModel(repository) as T
                }
            }
    }
}