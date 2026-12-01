package com.example.fitlog.ui.screens.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.local.BodyMeasurement
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.repository.ProgressRepository
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.ui.components.ChartPoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ProgressCategory(val label: String) {
    BODY("Sylwetka"),
    WORKOUTS("Treningi")
}

enum class TimeRange(val label: String, val days: Long) {
    DAYS_7("7 dni", 7),
    DAYS_30("30 dni", 30),
    DAYS_90("90 dni", 90)
}

enum class BodyMetric(val label: String, val unit: String) {
    WEIGHT("Waga", "kg"),
    WAIST("Pas", "cm"),
    CHEST("Klatka", "cm"),
    BICEPS("Biceps", "cm"),
    THIGH("Udo", "cm")
}

enum class ActivityChartFilter(val label: String) {
    ALL("Wszystkie"),
    STRENGTH("Siłownia"),
    SWIMMING("Basen")
}

enum class WorkoutChartMetric(val label: String) {
    FREQUENCY("Częstotliwość"),
    CALORIES("Kalorie"),
    PERFORMANCE("Progres")
}

data class ProgressUiState(
    val category: ProgressCategory = ProgressCategory.BODY,
    val timeRange: TimeRange = TimeRange.DAYS_30,
    val bodyMetric: BodyMetric = BodyMetric.WEIGHT,
    val activityFilter: ActivityChartFilter = ActivityChartFilter.ALL,
    val workoutMetric: WorkoutChartMetric = WorkoutChartMetric.FREQUENCY,

    // Dane wykresu aktywnego w danym momencie
    val chartTitle: String = "Waga ciała",
    val chartPoints: List<ChartPoint> = emptyList(),
    val chartUnit: String = "kg",
    val isLineChart: Boolean = true,
    val headlineValue: String = "—",
    val deltaLabel: String? = null,
    val isPositiveTrend: Boolean = true,

    // Najnowsze pomiary i pełna historia
    val latestWeight: Float? = null,
    val latestWaist: Float? = null,
    val latestChest: Float? = null,
    val latestBiceps: Float? = null,
    val latestThigh: Float? = null,
    val measurementsHistory: List<BodyMeasurement> = emptyList()
)

class ProgressViewModel(
    private val progressRepository: ProgressRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val categoryFlow = MutableStateFlow(ProgressCategory.BODY)
    private val timeRangeFlow = MutableStateFlow(TimeRange.DAYS_30)
    private val bodyMetricFlow = MutableStateFlow(BodyMetric.WEIGHT)
    private val activityFilterFlow = MutableStateFlow(ActivityChartFilter.ALL)
    private val workoutMetricFlow = MutableStateFlow(WorkoutChartMetric.FREQUENCY)

    private val filterParamsFlow = combine(
        categoryFlow,
        timeRangeFlow,
        bodyMetricFlow,
        activityFilterFlow,
        workoutMetricFlow
    ) { category, range, bodyMetric, activityFilter, workoutMetric ->
        FilterParams(category, range, bodyMetric, activityFilter, workoutMetric)
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.observeAllMeasurements(),
        workoutRepository.observeAllWorkouts(),
        filterParamsFlow
    ) { measurements, workouts, params ->
        val today = LocalDate.now()
        val cutoffDay = today.minusDays(params.range.days - 1).toEpochDay()
        val shortDateFormatter = DateTimeFormatter.ofPattern("d.MM", Locale("pl", "PL"))
        val dayNameFormatter = DateTimeFormatter.ofPattern("EEE", Locale("pl", "PL"))

        val latestWeight = measurements.firstOrNull { it.weightKg != null }?.weightKg
        val latestWaist = measurements.firstOrNull { it.waistCm != null }?.waistCm
        val latestChest = measurements.firstOrNull { it.chestCm != null }?.chestCm
        val latestBiceps = measurements.firstOrNull { it.bicepsCm != null }?.bicepsCm
        val latestThigh = measurements.firstOrNull { it.thighCm != null }?.thighCm

        if (params.category == ProgressCategory.BODY) {
            val filtered = measurements
                .filter { it.dateEpochDay >= cutoffDay }
                .sortedBy { it.dateEpochDay }
                .mapNotNull { m ->
                    val v = extractBodyValue(m, params.bodyMetric) ?: return@mapNotNull null
                    val label = LocalDate.ofEpochDay(m.dateEpochDay).format(shortDateFormatter)
                    ChartPoint(label = label, value = v)
                }

            val latestVal = filtered.lastOrNull()?.value
            val delta = if (filtered.size >= 2) filtered.last().value - filtered.first().value else null
            val deltaText = delta?.let { d ->
                val sign = if (d > 0f) "+" else ""
                "$sign%.1f %s w %s".format(d, params.bodyMetric.unit, params.range.label)
            }

            ProgressUiState(
                category = params.category,
                timeRange = params.range,
                bodyMetric = params.bodyMetric,
                activityFilter = params.activityFilter,
                workoutMetric = params.workoutMetric,
                chartTitle = "${params.bodyMetric.label} · ${params.range.label}",
                chartPoints = filtered,
                chartUnit = params.bodyMetric.unit,
                isLineChart = true,
                headlineValue = latestVal?.let { "%.1f %s".format(it, params.bodyMetric.unit) } ?: "Brak danych",
                deltaLabel = deltaText,
                isPositiveTrend = delta == null || when (params.bodyMetric) {
                    BodyMetric.WAIST, BodyMetric.WEIGHT -> delta <= 0f
                    else -> delta >= 0f
                },
                latestWeight = latestWeight,
                latestWaist = latestWaist,
                latestChest = latestChest,
                latestBiceps = latestBiceps,
                latestThigh = latestThigh,
                measurementsHistory = measurements
            )
        } else {
            val activityFiltered = workouts
                .filter { it.session.dateEpochDay >= cutoffDay }
                .filter { w ->
                    when (params.activityFilter) {
                        ActivityChartFilter.ALL -> true
                        ActivityChartFilter.STRENGTH -> w.session.type == WorkoutType.STRENGTH
                        ActivityChartFilter.SWIMMING -> w.session.type == WorkoutType.SWIMMING
                    }
                }
                .sortedBy { it.session.dateEpochDay }

            val workoutChart = buildWorkoutChart(
                workouts = activityFiltered,
                range = params.range,
                activityFilter = params.activityFilter,
                metric = params.workoutMetric,
                today = today,
                shortDateFormatter = shortDateFormatter,
                dayNameFormatter = dayNameFormatter
            )

            ProgressUiState(
                category = params.category,
                timeRange = params.range,
                bodyMetric = params.bodyMetric,
                activityFilter = params.activityFilter,
                workoutMetric = params.workoutMetric,
                chartTitle = workoutChart.title,
                chartPoints = workoutChart.points,
                chartUnit = workoutChart.unit,
                isLineChart = workoutChart.isLineChart,
                headlineValue = workoutChart.headline,
                deltaLabel = workoutChart.deltaLabel,
                isPositiveTrend = workoutChart.isPositive,
                latestWeight = latestWeight,
                latestWaist = latestWaist,
                latestChest = latestChest,
                latestBiceps = latestBiceps,
                latestThigh = latestThigh,
                measurementsHistory = measurements
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressUiState()
    )

    fun setCategory(category: ProgressCategory) { categoryFlow.value = category }
    fun setTimeRange(range: TimeRange) { timeRangeFlow.value = range }
    fun setBodyMetric(metric: BodyMetric) { bodyMetricFlow.value = metric }
    fun setActivityFilter(filter: ActivityChartFilter) { activityFilterFlow.value = filter }
    fun setWorkoutMetric(metric: WorkoutChartMetric) { workoutMetricFlow.value = metric }

    fun addMeasurement(
        weightKg: Float?,
        waistCm: Float?,
        chestCm: Float?,
        bicepsCm: Float?,
        thighCm: Float?
    ) {
        if (listOf(weightKg, waistCm, chestCm, bicepsCm, thighCm).all { it == null }) return
        viewModelScope.launch {
            progressRepository.addMeasurement(
                BodyMeasurement(
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    weightKg = weightKg,
                    waistCm = waistCm,
                    chestCm = chestCm,
                    bicepsCm = bicepsCm,
                    thighCm = thighCm
                )
            )
        }
    }

    fun deleteMeasurement(measurement: BodyMeasurement) {
        viewModelScope.launch { progressRepository.deleteMeasurement(measurement) }
    }

    private fun extractBodyValue(m: BodyMeasurement, metric: BodyMetric): Float? = when (metric) {
        BodyMetric.WEIGHT -> m.weightKg
        BodyMetric.WAIST -> m.waistCm
        BodyMetric.CHEST -> m.chestCm
        BodyMetric.BICEPS -> m.bicepsCm
        BodyMetric.THIGH -> m.thighCm
    }

    private fun buildWorkoutChart(
        workouts: List<WorkoutSessionWithDetails>,
        range: TimeRange,
        activityFilter: ActivityChartFilter,
        metric: WorkoutChartMetric,
        today: LocalDate,
        shortDateFormatter: DateTimeFormatter,
        dayNameFormatter: DateTimeFormatter
    ): WorkoutChartResult {
        return when (metric) {
            WorkoutChartMetric.FREQUENCY -> {
                val points = bucketWorkouts(workouts, range, today, dayNameFormatter) { list -> list.size.toFloat() }
                val total = workouts.size
                WorkoutChartResult(
                    title = "Częstotliwość · ${activityFilter.label}",
                    points = points,
                    unit = "sesji",
                    isLineChart = false,
                    headline = "$total sesji",
                    deltaLabel = "Śr. %.1f / tydz.".format(total / (range.days / 7.0)),
                    isPositive = total > 0
                )
            }
            WorkoutChartMetric.CALORIES -> {
                val points = bucketWorkouts(workouts, range, today, dayNameFormatter) { list ->
                    list.sumOf { it.session.caloriesBurned }.toFloat()
                }
                val totalKcal = workouts.sumOf { it.session.caloriesBurned }
                WorkoutChartResult(
                    title = "Spalone kalorie · ${activityFilter.label}",
                    points = points,
                    unit = "kcal",
                    isLineChart = false,
                    headline = "$totalKcal kcal",
                    deltaLabel = if (workouts.isNotEmpty()) "Śr. ${totalKcal / workouts.size} kcal / sesję" else null,
                    isPositive = true
                )
            }
            WorkoutChartMetric.PERFORMANCE -> {
                val (unit, title, valueSelector) = when (activityFilter) {
                    ActivityChartFilter.SWIMMING -> Triple(
                        "m",
                        "Progres dystansu · Basen"
                    ) { w: WorkoutSessionWithDetails -> (w.swimmingDetail?.distanceMeters ?: 0).toFloat() }
                    ActivityChartFilter.STRENGTH -> Triple(
                        "kg",
                        "Objętość treningowa · Siłownia"
                    ) { w: WorkoutSessionWithDetails -> w.totalVolumeKg() }
                    ActivityChartFilter.ALL -> Triple(
                        "min",
                        "Czas trwania sesji · Wszystkie"
                    ) { w: WorkoutSessionWithDetails -> w.session.durationMinutes.toFloat() }
                }

                val points = workouts.map { w ->
                    ChartPoint(
                        label = LocalDate.ofEpochDay(w.session.dateEpochDay).format(shortDateFormatter),
                        value = valueSelector(w)
                    )
                }.filter { it.value > 0f }

                val total = points.sumOf { it.value.toDouble() }.toInt()
                val delta = if (points.size >= 2) points.last().value - points.first().value else null
                val deltaText = delta?.let { d ->
                    val sign = if (d >= 0f) "+" else ""
                    "$sign${d.toInt()} $unit (ostatnia vs pierwsza)"
                }

                WorkoutChartResult(
                    title = title,
                    points = points,
                    unit = unit,
                    isLineChart = true,
                    headline = if (points.isEmpty()) "Brak danych" else "$total $unit łącznie",
                    deltaLabel = deltaText,
                    isPositive = (delta ?: 0f) >= 0f
                )
            }
        }
    }

    private fun bucketWorkouts(
        workouts: List<WorkoutSessionWithDetails>,
        range: TimeRange,
        today: LocalDate,
        dayNameFormatter: DateTimeFormatter,
        aggregator: (List<WorkoutSessionWithDetails>) -> Float
    ): List<ChartPoint> {
        return when (range) {
            TimeRange.DAYS_7 -> {
                (6 downTo 0).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    val dayWorkouts = workouts.filter { it.session.dateEpochDay == day.toEpochDay() }
                    ChartPoint(
                        label = day.format(dayNameFormatter).take(3).replaceFirstChar { it.uppercase() },
                        value = aggregator(dayWorkouts)
                    )
                }
            }
            TimeRange.DAYS_30 -> {
                // 5 czystych przedziałów po 6 dni
                (4 downTo 0).map { idx ->
                    val endDay = today.minusDays(idx * 6L).toEpochDay()
                    val startDay = today.minusDays(idx * 6L + 5L).toEpochDay()
                    val slice = workouts.filter { it.session.dateEpochDay in startDay..endDay }
                    ChartPoint(label = "T${5 - idx}", value = aggregator(slice))
                }
            }
            TimeRange.DAYS_90 -> {
                // 6 przedziałów dwutygodniowych
                (5 downTo 0).map { idx ->
                    val endDay = today.minusDays(idx * 15L).toEpochDay()
                    val startDay = today.minusDays(idx * 15L + 14L).toEpochDay()
                    val slice = workouts.filter { it.session.dateEpochDay in startDay..endDay }
                    ChartPoint(label = "O${6 - idx}", value = aggregator(slice))
                }
            }
        }
    }

    private data class FilterParams(
        val category: ProgressCategory,
        val range: TimeRange,
        val bodyMetric: BodyMetric,
        val activityFilter: ActivityChartFilter,
        val workoutMetric: WorkoutChartMetric
    )

    private data class WorkoutChartResult(
        val title: String,
        val points: List<ChartPoint>,
        val unit: String,
        val isLineChart: Boolean,
        val headline: String,
        val deltaLabel: String?,
        val isPositive: Boolean
    )

    companion object {
        fun factory(
            progressRepository: ProgressRepository,
            workoutRepository: WorkoutRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProgressViewModel(progressRepository, workoutRepository) as T
            }
        }
    }
}