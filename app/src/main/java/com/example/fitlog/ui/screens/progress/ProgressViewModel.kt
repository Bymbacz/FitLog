package com.example.fitlog.ui.screens.progress

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.R
import com.example.fitlog.data.local.BodyMeasurement
import com.example.fitlog.data.local.PoseType
import com.example.fitlog.data.local.ProgressPhoto
import com.example.fitlog.data.local.WorkoutSessionWithDetails
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.data.preferences.UserPreferencesRepository
import com.example.fitlog.data.repository.ActivityInsights
import com.example.fitlog.data.repository.ActivityInsightsRepository
import com.example.fitlog.data.repository.PhotoRepository
import com.example.fitlog.data.repository.ProgressRepository
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.data.workout.ClimbingGrades
import com.example.fitlog.ui.components.ChartPoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class ProgressTopTab(@StringRes val labelRes: Int) {
    CHARTS(R.string.progress_tab_charts),
    MEASUREMENTS(R.string.progress_tab_measurements),
    PHYSIQUE(R.string.progress_tab_physique)
}

enum class ProgressCategory(val label: String) {
    BODY("Pomiary ciała"),
    WORKOUTS("Treningi")
}

enum class TimeRange(val label: String, val shortLabel: String, val days: Long?) {
    DAYS_7("Ostatnie 7 dni", "7 dni", 7L),
    DAYS_30("Ostatnie 30 dni", "30 dni", 30L),
    DAYS_90("Ostatnie 90 dni", "90 dni", 90L),
    MONTHS_6("Ostatnie 6 mies.", "6 mies.", 180L),
    YEAR_1("Ostatni rok", "Rok", 365L),
    ALL("Cała historia", "Całość", null)
}

enum class BodyMetric(val label: String, val unit: String) {
    WEIGHT("Waga", "kg"),
    WAIST("Pas", "cm"),
    CHEST("Klatka", "cm"),
    BICEPS("Biceps", "cm"),
    THIGH("Udo", "cm")
}

enum class WorkoutChartMetric(val label: String) {
    DURATION("Czas"),
    FREQUENCY("Sesje"),
    CALORIES("Kalorie"),
    PERFORMANCE("Progres")
}

data class ProgressUiState(
    val category: ProgressCategory = ProgressCategory.BODY,
    val timeRange: TimeRange = TimeRange.DAYS_30,
    val bodyMetric: BodyMetric = BodyMetric.WEIGHT,
    val selectedActivityTypes: Set<WorkoutType> = emptySet(),
    val workoutMetric: WorkoutChartMetric = WorkoutChartMetric.DURATION,
    val photos: List<ProgressPhoto> = emptyList(),
    val allWorkouts: List<WorkoutSessionWithDetails> = emptyList(),
    val insights: ActivityInsights = ActivityInsights(),
    val filteredWorkoutsInRange: List<WorkoutSessionWithDetails> = emptyList(),

    val chartTitle: String = "Waga ciała",
    val chartPoints: List<ChartPoint> = emptyList(),
    val trendValues: List<Float> = emptyList(),
    val chartUnit: String = "kg",
    val isLineChart: Boolean = true,
    val headlineValue: String = "—",
    val deltaLabel: String? = null,
    val isPositiveTrend: Boolean = true,

    val latestWeight: Float? = null,
    val latestWaist: Float? = null,
    val latestChest: Float? = null,
    val latestBiceps: Float? = null,
    val latestThigh: Float? = null,
    val measurementsHistory: List<BodyMeasurement> = emptyList()
)

class ProgressViewModel(
    private val progressRepository: ProgressRepository,
    private val workoutRepository: WorkoutRepository,
    private val photoRepository: PhotoRepository,
    private val insightsRepository: ActivityInsightsRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    private val categoryFlow = MutableStateFlow(ProgressCategory.BODY)
    private val timeRangeFlow = MutableStateFlow(TimeRange.DAYS_30)
    private val bodyMetricFlow = MutableStateFlow(BodyMetric.WEIGHT)
    private val selectedActivityTypesFlow = MutableStateFlow<Set<WorkoutType>>(emptySet())
    private val workoutMetricFlow = MutableStateFlow(WorkoutChartMetric.DURATION)

    private val filterParamsFlow = combine(
        categoryFlow,
        timeRangeFlow,
        bodyMetricFlow,
        selectedActivityTypesFlow,
        workoutMetricFlow
    ) { category, range, bodyMetric, selectedTypes, workoutMetric ->
        FilterParams(category, range, bodyMetric, selectedTypes, workoutMetric)
    }

    private val _activeTab = MutableStateFlow(ProgressTopTab.CHARTS)
    val activeTab: StateFlow<ProgressTopTab> = _activeTab.asStateFlow()

    fun setActiveTab(tab: ProgressTopTab) {
        _activeTab.value = tab
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.observeAllMeasurements(),
        workoutRepository.observeAllWorkouts(),
        photoRepository.observeAllPhotos(),
        insightsRepository.observeInsights(),
        filterParamsFlow
    ) { measurements, workouts, photos, insights, params ->
        val today = LocalDate.now()
        val cutoffDay = params.range.days?.let { today.minusDays(it - 1).toEpochDay() } ?: Long.MIN_VALUE
        val plLocale = Locale("pl", "PL")
        val shortDateFormatter = DateTimeFormatter.ofPattern("d.MM", plLocale)
        val longDateFormatter = DateTimeFormatter.ofPattern("MM.yy", plLocale)
        val dayNameFormatter = DateTimeFormatter.ofPattern("EEE", plLocale)
        val monthFormatter = DateTimeFormatter.ofPattern("LLL", plLocale)

        val latestWeight = measurements.firstOrNull { it.weightKg != null }?.weightKg
        val latestWaist = measurements.firstOrNull { it.waistCm != null }?.waistCm
        val latestChest = measurements.firstOrNull { it.chestCm != null }?.chestCm
        val latestBiceps = measurements.firstOrNull { it.bicepsCm != null }?.bicepsCm
        val latestThigh = measurements.firstOrNull { it.thighCm != null }?.thighCm

        val effectiveWorkoutMetric = if (
            params.workoutMetric == WorkoutChartMetric.PERFORMANCE &&
            params.selectedActivityTypes.size != 1
        ) {
            WorkoutChartMetric.DURATION
        } else {
            params.workoutMetric
        }

        if (params.category == ProgressCategory.BODY) {
            val useYearFormat = params.range == TimeRange.YEAR_1 || params.range == TimeRange.ALL
            val labelFmt = if (useYearFormat) longDateFormatter else shortDateFormatter

            val matched = measurements
                .filter { it.dateEpochDay >= cutoffDay }
                .sortedBy { it.dateEpochDay }
                .mapNotNull { m ->
                    val v = extractBodyValue(m, params.bodyMetric) ?: return@mapNotNull null
                    m.dateEpochDay to v
                }

            val chartPoints = matched.map { (epochDay, value) ->
                ChartPoint(
                    label = LocalDate.ofEpochDay(epochDay).format(labelFmt),
                    value = value
                )
            }

            val trendValues = if (params.bodyMetric == BodyMetric.WEIGHT && matched.size >= 3) {
                matched.map { (day, _) ->
                    val window = matched.filter { it.first in (day - 6)..day }
                    window.map { it.second }.average().toFloat()
                }
            } else {
                emptyList()
            }

            val latestVal = matched.lastOrNull()?.second
            val delta = if (matched.size >= 2) matched.last().second - matched.first().second else null
            val deltaText = if (delta != null) {
                val spanDays = (matched.last().first - matched.first().first).toInt().coerceAtLeast(0)
                val sign = if (delta > 0f) "+" else ""
                val periodPhrase = when (spanDays) {
                    0 -> "dziś"
                    1 -> "w 1 dzień"
                    else -> "w $spanDays dni"
                }
                "$sign%.1f %s %s".format(delta, params.bodyMetric.unit, periodPhrase)
            } else null

            ProgressUiState(
                category = params.category,
                timeRange = params.range,
                bodyMetric = params.bodyMetric,
                selectedActivityTypes = params.selectedActivityTypes,
                workoutMetric = effectiveWorkoutMetric,
                photos = photos,
                allWorkouts = workouts,
                insights = insights,
                filteredWorkoutsInRange = emptyList(),
                chartTitle = "${params.bodyMetric.label} · ${params.range.shortLabel}",
                chartPoints = chartPoints,
                trendValues = trendValues,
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
                .filter { w -> params.selectedActivityTypes.isEmpty() || params.selectedActivityTypes.contains(w.session.type) }
                .sortedBy { it.session.dateEpochDay }

            val workoutChart = buildWorkoutChart(
                workouts = activityFiltered,
                range = params.range,
                selectedTypes = params.selectedActivityTypes,
                metric = effectiveWorkoutMetric,
                today = today,
                shortDateFormatter = shortDateFormatter,
                dayNameFormatter = dayNameFormatter,
                monthFormatter = monthFormatter
            )

            ProgressUiState(
                category = params.category,
                timeRange = params.range,
                bodyMetric = params.bodyMetric,
                selectedActivityTypes = params.selectedActivityTypes,
                workoutMetric = effectiveWorkoutMetric,
                photos = photos,
                allWorkouts = workouts,
                insights = insights,
                filteredWorkoutsInRange = activityFiltered,
                chartTitle = workoutChart.title,
                chartPoints = workoutChart.points,
                trendValues = emptyList(),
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
    fun setActivityFilter(types: Set<WorkoutType>) { selectedActivityTypesFlow.value = types }
    fun setWorkoutMetric(metric: WorkoutChartMetric) { workoutMetricFlow.value = metric }

    fun saveMeasurement(
        existingId: Long = 0L,
        dateEpochDay: Long = LocalDate.now().toEpochDay(),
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
                    id = existingId,
                    dateEpochDay = dateEpochDay,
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

    fun linkGalleryPhoto(uri: Uri, poseType: PoseType) {
        viewModelScope.launch { photoRepository.linkGalleryPhoto(uri, poseType) }
    }

    fun deletePhoto(photo: ProgressPhoto) {
        viewModelScope.launch { photoRepository.deletePhoto(photo) }
    }

    private fun extractBodyValue(m: BodyMeasurement, metric: BodyMetric): Float? = when (metric) {
        BodyMetric.WEIGHT -> m.weightKg
        BodyMetric.WAIST -> m.waistCm
        BodyMetric.CHEST -> m.chestCm
        BodyMetric.BICEPS -> m.bicepsCm
        BodyMetric.THIGH -> m.thighCm
    }

    fun updateWeeklyWorkoutGoal(goal: Int) {
        viewModelScope.launch { prefsRepository.updateWeeklyWorkoutGoal(goal) }
    }

    private fun buildWorkoutChart(
        workouts: List<WorkoutSessionWithDetails>,
        range: TimeRange,
        selectedTypes: Set<WorkoutType>,
        metric: WorkoutChartMetric,
        today: LocalDate,
        shortDateFormatter: DateTimeFormatter,
        dayNameFormatter: DateTimeFormatter,
        monthFormatter: DateTimeFormatter
    ): WorkoutChartResult {
        val singleType = selectedTypes.singleOrNull()
        val filterLabel = when (selectedTypes.size) {
            0 -> "Wszystkie"
            1 -> singleType!!.label
            else -> "Wybrane (${selectedTypes.size})"
        }

        val effectiveSpanDays = range.days ?: run {
            val earliest = workouts.firstOrNull()?.session?.dateEpochDay ?: today.toEpochDay()
            (today.toEpochDay() - earliest + 1L).coerceAtLeast(7L)
        }

        return when (metric) {
            WorkoutChartMetric.DURATION -> {
                val points = bucketWorkouts(workouts, range, today, shortDateFormatter, dayNameFormatter, monthFormatter) { list ->
                    list.sumOf { it.session.durationMinutes }.toFloat()
                }
                val totalMin = workouts.sumOf { it.session.durationMinutes }
                val h = totalMin / 60
                val m = totalMin % 60
                val headline = if (h > 0) "${h}h ${m}m" else "$totalMin min"
                WorkoutChartResult(
                    title = "Czas aktywności · $filterLabel",
                    points = points,
                    unit = "min",
                    isLineChart = false,
                    headline = headline,
                    deltaLabel = if (workouts.isNotEmpty()) "Śr. ${totalMin / workouts.size} min / sesję" else null,
                    isPositive = totalMin > 0
                )
            }
            WorkoutChartMetric.FREQUENCY -> {
                val points = bucketWorkouts(workouts, range, today, shortDateFormatter, dayNameFormatter, monthFormatter) { it.size.toFloat() }
                val total = workouts.size
                val avgPerWeek = total / (effectiveSpanDays / 7.0)
                WorkoutChartResult(
                    title = "Częstotliwość · $filterLabel",
                    points = points,
                    unit = "sesji",
                    isLineChart = false,
                    headline = "$total sesji",
                    deltaLabel = "Śr. %.1f / tydz.".format(avgPerWeek),
                    isPositive = total > 0
                )
            }
            WorkoutChartMetric.CALORIES -> {
                val points = bucketWorkouts(workouts, range, today, shortDateFormatter, dayNameFormatter, monthFormatter) { list ->
                    list.sumOf { it.session.caloriesBurned }.toFloat()
                }
                val totalKcal = workouts.sumOf { it.session.caloriesBurned }
                WorkoutChartResult(
                    title = "Spalone kalorie · $filterLabel",
                    points = points,
                    unit = "kcal",
                    isLineChart = false,
                    headline = "$totalKcal kcal",
                    deltaLabel = if (workouts.isNotEmpty()) "Śr. ${totalKcal / workouts.size} kcal/sesję" else null,
                    isPositive = true
                )
            }
            WorkoutChartMetric.PERFORMANCE -> {
                val isClimbing = singleType == WorkoutType.CLIMBING
                val (unit, title, valueSelector) = when {
                    isClimbing -> {
                        val grades = workouts.map { it.session.peakGrade }.filter { it.isNotBlank() }
                        val onlyBoulder = grades.isNotEmpty() && grades.all { ClimbingGrades.isBoulderGrade(it) }
                        if (onlyBoulder) {
                            Triple("poz.", "Progres boulder · Ścianka") { w: WorkoutSessionWithDetails ->
                                ClimbingGrades.boulderNumberOrNull(w.session.peakGrade)?.toFloat() ?: 0f
                            }
                        } else {
                            Triple("pkt", "Progres wyceny · Ścianka") { w: WorkoutSessionWithDetails ->
                                ClimbingGrades.rankOf(w.session.peakGrade).toFloat()
                            }
                        }
                    }
                    singleType == WorkoutType.SWIMMING -> Triple("m", "Progres dystansu · Basen") { w: WorkoutSessionWithDetails ->
                        w.effectiveDistanceMeters().toFloat()
                    }
                    singleType != null && singleType.tracksDistance -> Triple("km", "Progres dystansu · ${singleType.label}") { w: WorkoutSessionWithDetails ->
                        w.effectiveDistanceMeters() / 1000f
                    }
                    singleType == WorkoutType.STRENGTH -> Triple("kg", "Objętość treningowa · Siłownia") { w: WorkoutSessionWithDetails ->
                        w.totalVolumeKg()
                    }
                    else -> Triple("min", "Czas sesji · $filterLabel") { w: WorkoutSessionWithDetails ->
                        w.session.durationMinutes.toFloat()
                    }
                }

                val groupedByDay = workouts
                    .groupBy { it.session.dateEpochDay }
                    .toSortedMap()

                val points = groupedByDay.mapNotNull { (day, dayList) ->
                    val value = if (isClimbing) {
                        dayList.maxOfOrNull { valueSelector(it) } ?: 0f
                    } else {
                        dayList.sumOf { valueSelector(it).toDouble() }.toFloat()
                    }
                    if (value <= 0f) null
                    else ChartPoint(
                        label = LocalDate.ofEpochDay(day).format(shortDateFormatter),
                        value = value
                    )
                }

                val headline = when {
                    points.isEmpty() -> "Brak danych"
                    isClimbing -> {
                        val bestGrade = workouts
                            .map { it.session.peakGrade }
                            .filter { it.isNotBlank() }
                            .maxByOrNull { ClimbingGrades.rankOf(it) }
                        if (bestGrade != null) "Max $bestGrade" else "Max ${points.maxOf { it.value }.toInt()} $unit"
                    }
                    unit == "km" -> "%.1f km".format(points.sumOf { it.value.toDouble() })
                    else -> "${points.sumOf { it.value.toDouble() }.toInt()} $unit"
                }

                val deltaText = when {
                    points.size < 2 -> null
                    isClimbing -> "Ostatnio: ${points.last().value.toInt()} $unit"
                    unit == "km" -> "Śr. %.1f km / dzień".format(points.sumOf { it.value.toDouble() } / points.size)
                    else -> "Śr. ${(points.sumOf { it.value.toDouble() } / points.size).toInt()} $unit / dzień"
                }

                WorkoutChartResult(
                    title = title,
                    points = points,
                    unit = unit,
                    isLineChart = true,
                    headline = headline,
                    deltaLabel = deltaText,
                    isPositive = true
                )
            }
        }
    }

    private fun bucketWorkouts(
        workouts: List<WorkoutSessionWithDetails>,
        range: TimeRange,
        today: LocalDate,
        shortDateFormatter: DateTimeFormatter,
        dayNameFormatter: DateTimeFormatter,
        monthFormatter: DateTimeFormatter,
        aggregator: (List<WorkoutSessionWithDetails>) -> Float
    ): List<ChartPoint> {
        return when (range) {
            TimeRange.DAYS_7 -> {
                (6 downTo 0).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    val slice = workouts.filter { it.session.dateEpochDay == day.toEpochDay() }
                    ChartPoint(
                        label = day.format(dayNameFormatter).take(3).replaceFirstChar { it.uppercase() },
                        value = aggregator(slice)
                    )
                }
            }
            TimeRange.DAYS_30 -> {
                val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                (4 downTo 0).map { weeksAgo ->
                    val start = currentMonday.minusWeeks(weeksAgo.toLong())
                    val end = start.plusDays(6)
                    val slice = workouts.filter { it.session.dateEpochDay in start.toEpochDay()..end.toEpochDay() }
                    ChartPoint(label = start.format(shortDateFormatter), value = aggregator(slice))
                }
            }
            TimeRange.DAYS_90 -> {
                buildMonthlyBuckets(workouts, today, monthsCount = 3, monthFormatter = monthFormatter, aggregator = aggregator)
            }
            TimeRange.MONTHS_6 -> {
                buildMonthlyBuckets(workouts, today, monthsCount = 6, monthFormatter = monthFormatter, aggregator = aggregator)
            }
            TimeRange.YEAR_1 -> {
                buildMonthlyBuckets(workouts, today, monthsCount = 12, monthFormatter = monthFormatter, aggregator = aggregator)
            }
            TimeRange.ALL -> {
                val earliestDate = workouts.firstOrNull()?.session?.dateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: today
                val startYm = YearMonth.from(earliestDate)
                val endYm = YearMonth.from(today)
                val monthsBetween = ((endYm.year - startYm.year) * 12 + (endYm.monthValue - startYm.monthValue) + 1)
                    .coerceIn(3, 12)
                buildMonthlyBuckets(workouts, today, monthsCount = monthsBetween, monthFormatter = monthFormatter, aggregator = aggregator)
            }
        }
    }

    private fun buildMonthlyBuckets(
        workouts: List<WorkoutSessionWithDetails>,
        today: LocalDate,
        monthsCount: Int,
        monthFormatter: DateTimeFormatter,
        aggregator: (List<WorkoutSessionWithDetails>) -> Float
    ): List<ChartPoint> {
        val currentYm = YearMonth.from(today)
        return (monthsCount - 1 downTo 0).map { offset ->
            val ym = currentYm.minusMonths(offset.toLong())
            val startDay = ym.atDay(1).toEpochDay()
            val endDay = ym.atEndOfMonth().toEpochDay()
            val slice = workouts.filter { it.session.dateEpochDay in startDay..endDay }
            val label = ym.atDay(1).format(monthFormatter).take(3).replaceFirstChar { it.uppercase() }
            ChartPoint(label = label, value = aggregator(slice))
        }
    }

    private data class FilterParams(
        val category: ProgressCategory,
        val range: TimeRange,
        val bodyMetric: BodyMetric,
        val selectedActivityTypes: Set<WorkoutType>,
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
            workoutRepository: WorkoutRepository,
            photoRepository: PhotoRepository,
            insightsRepository: ActivityInsightsRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProgressViewModel(progressRepository, workoutRepository, photoRepository, insightsRepository, preferencesRepository) as T
            }
        }
    }
}