package com.example.fitlog.domain.export

import com.example.fitlog.data.local.*
import com.example.fitlog.data.preferences.UserPreferences
import com.example.fitlog.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ExportRange(val label: String, val days: Long) {
    TODAY("Dziś", 1),
    LAST_7_DAYS("7 dni", 7),
    LAST_30_DAYS("30 dni", 30)
}

class MarkdownReportGenerator(
    private val fitLogDao: FitLogDao,
    private val workoutDao: WorkoutDao,
    private val progressDao: ProgressDao,
    private val prefsRepository: UserPreferencesRepository
) {
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale("pl", "PL"))
    private val dayLabelFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd (EEE)", Locale("pl", "PL"))

    suspend fun generateReport(range: ExportRange): String {
        val endDate = LocalDate.now()
        val startDate = endDate.minusDays(range.days - 1)
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()

        val prefs = prefsRepository.preferencesFlow.first()
        val meals = fitLogDao.getMealsInRange(startEpoch, endEpoch)
        val habits = fitLogDao.getHabitsInRange(startEpoch, endEpoch)
        val supplements = fitLogDao.getActiveSupplementsOnce()
        val suppLogs = fitLogDao.getSupplementLogsInRange(startEpoch, endEpoch)
        val workouts = workoutDao.getWorkoutsInRange(startEpoch, endEpoch)
        val measurements = progressDao.getMeasurementsInRange(startEpoch, endEpoch)

        return buildMarkdown(
            startDate = startDate,
            endDate = endDate,
            rangeLabel = range.label,
            prefs = prefs,
            meals = meals,
            habits = habits,
            supplements = supplements,
            suppLogs = suppLogs,
            workouts = workouts,
            measurements = measurements
        )
    }

    private fun buildMarkdown(
        startDate: LocalDate,
        endDate: LocalDate,
        rangeLabel: String,
        prefs: UserPreferences,
        meals: List<MealEntry>,
        habits: List<DailyHabits>,
        supplements: List<SupplementItem>,
        suppLogs: List<SupplementLog>,
        workouts: List<WorkoutSessionWithDetails>,
        measurements: List<BodyMeasurement>
    ): String = buildString {
        appendLine("# Raport FitLogMD (${startDate.format(dateFmt)} – ${endDate.format(dateFmt)})")
        appendLine("_Zakres: $rangeLabel")
        appendLine()

        // 1. PODSUMOWANIE OGÓLNE
        appendLine("## Podsumowanie")
        val mealsByDay = meals.groupBy { it.dateEpochDay }
        val activeDietDays = mealsByDay.size.coerceAtLeast(1)
        val avgKcal = meals.sumOf { it.kcal } / activeDietDays
        val avgP = meals.sumOf { it.proteinG } / activeDietDays
        val avgC = meals.sumOf { it.carbsG } / activeDietDays
        val avgF = meals.sumOf { it.fatG } / activeDietDays

        appendLine("- **Cele dzienne:** ${prefs.kcalGoal} kcal (B: ${prefs.proteinGoalG}g · W: ${prefs.carbsGoalG}g · T: ${prefs.fatGoalG}g) · Woda: ${prefs.waterGoalMl} ml")
        if (meals.isNotEmpty()) {
            appendLine("- **Średnia dieta (${mealsByDay.size} dni z wpisami):** $avgKcal kcal (B: ${avgP}g · W: ${avgC}g · T: ${avgF}g)")
        } else {
            appendLine("- **Dieta:** brak zapisanych posiłków w tym okresie")
        }

        val weights = measurements.mapNotNull { it.weightKg }
        if (weights.isNotEmpty()) {
            val latestW = weights.last()
            val deltaText = if (weights.size >= 2) {
                val delta = latestW - weights.first()
                val sign = if (delta > 0f) "+" else ""
                " (zmiana: $sign%.1f kg)".format(delta)
            } else ""
            appendLine("- **Masa ciała:** %.1f kg%s".format(latestW, deltaText))
        }

        val strengthCount = workouts.count { it.session.type == WorkoutType.STRENGTH }
        val swimCount = workouts.count { it.session.type == WorkoutType.SWIMMING }
        val totalWorkoutKcal = workouts.sumOf { it.session.caloriesBurned }
        appendLine("- **Treningi:** ${workouts.size} łącznie (Siłownia: $strengthCount, Basen: $swimCount, spalone: $totalWorkoutKcal kcal)")

        if (habits.isNotEmpty()) {
            val avgWater = habits.sumOf { it.waterMl } / habits.size
            appendLine("- **Średnie nawodnienie:** $avgWater ml / dzień")
        }
        appendLine()

        // 2. POMIARY CIAŁA
        if (measurements.isNotEmpty()) {
            appendLine("## Pomiary ciała")
            appendLine("| Data | Waga (kg) | Pas (cm) | Klatka (cm) | Biceps (cm) | Udo (cm) |")
            appendLine("|---|---:|---:|---:|---:|---:|")
            measurements.forEach { m ->
                val d = LocalDate.ofEpochDay(m.dateEpochDay).format(dateFmt)
                appendLine(
                    "| $d | ${fmtOpt(m.weightKg)} | ${fmtOpt(m.waistCm)} | ${fmtOpt(m.chestCm)} | ${fmtOpt(m.bicepsCm)} | ${fmtOpt(m.thighCm)} |"
                )
            }
            appendLine()
        }

        // 3. TRENINGI
        appendLine("## Treningi")
        if (workouts.isEmpty()) {
            appendLine("_Brak zarejestrowanych treningów w wybranym okresie._")
        } else {
            workouts.forEach { w ->
                val s = w.session
                val d = LocalDate.ofEpochDay(s.dateEpochDay).format(dayLabelFmt)
                val kcalPart = if (s.caloriesBurned > 0) " · ${s.caloriesBurned} kcal" else ""
                appendLine("### $d — ${s.title} (${s.type.label}, ${s.durationMinutes} min$kcalPart)")
                if (s.type == WorkoutType.SWIMMING) {
                    w.swimmingDetail?.let { swim ->
                        val pace = w.formattedPacePer100m() ?: "—"
                        appendLine("- Dystans: **${swim.distanceMeters} m** (${w.swimmingLengths()} × ${swim.poolLengthMeters}m) · Tempo: $pace · Styl: ${swim.style}")
                    }
                } else if (s.type == WorkoutType.STRENGTH) {
                    val grouped = w.strengthSets.groupBy { it.exerciseName }
                    grouped.forEach { (exercise, sets) ->
                        val setsStr = sets.joinToString(", ") {
                            val wt = if (it.weightKg % 1f == 0f) it.weightKg.toInt().toString() else "%.1f".format(it.weightKg)
                            "${it.reps}×${wt}kg"
                        }
                        appendLine("- **$exercise:** $setsStr")
                    }
                    appendLine("- _Objętość całkowita: ${w.totalVolumeKg().toInt()} kg_")
                }
                if (s.notes.isNotBlank()) {
                    appendLine("- _Notatka: ${s.notes}_")
                } else {
                    if (s.subtypeTag.isNotBlank()) appendLine("- Typ sesji: **${s.subtypeTag}**")
                    if (s.distanceMeters > 0) appendLine("- Dystans: **%.2f km**".format(s.distanceMeters / 1000.0))
                    if (s.peakGrade.isNotBlank()) appendLine("- Najwyższa wycena: **${s.peakGrade}**")
                }
            }
        }
        appendLine()

        // 4. DIETA (DZIEŃ PO DNIU Z GODZINAMI)
        appendLine("## Dziennik posiłków")
        if (meals.isEmpty()) {
            appendLine("_Brak zapisanych posiłków w wybranym okresie._")
        } else {
            mealsByDay.toSortedMap().forEach { (epochDay, dayMeals) ->
                val d = LocalDate.ofEpochDay(epochDay).format(dayLabelFmt)
                val dayKcal = dayMeals.sumOf { it.kcal }
                val dayP = dayMeals.sumOf { it.proteinG }
                val dayC = dayMeals.sumOf { it.carbsG }
                val dayF = dayMeals.sumOf { it.fatG }
                appendLine("### $d — $dayKcal kcal (B: ${dayP}g · W: ${dayC}g · T: ${dayF}g)")
                dayMeals.forEach { meal ->
                    appendLine("- `[${meal.formattedTime()}]` **${meal.block.label}:** ${meal.name} — ${meal.kcal} kcal (B ${meal.proteinG}g / W ${meal.carbsG}g / T ${meal.fatG}g)")
                }
            }
        }
        appendLine()

        // 5. NAWYKI I SUPLEMENTY
        if (habits.isNotEmpty() || supplements.isNotEmpty()) {
            appendLine("## Nawyki i suplementacja")
            habits.forEach { h ->
                val d = LocalDate.ofEpochDay(h.dateEpochDay).format(dateFmt)
                appendLine("- **$d:** woda ${h.waterMl} ml")
                val stepsPart = if (h.stepsCount > 0) " · kroki ${h.stepsCount}" else ""
                appendLine("- **$d:** woda ${h.waterMl} ml$stepsPart")
            }
            if (supplements.isNotEmpty()) {
                val logsBySupp = suppLogs.groupBy { it.supplementId }
                val totalDays = (endDate.toEpochDay() - startDate.toEpochDay() + 1).toInt()
                appendLine()
                appendLine("**Regularność suplementów:**")
                supplements.forEach { s ->
                    val count = logsBySupp[s.id]?.size ?: 0
                    val dose = if (s.dosage.isNotBlank()) " (${s.dosage})" else ""
                    appendLine("- ${s.name}$dose: $count / $totalDays dni")
                }
            }
        }
    }

    private fun fmtOpt(v: Float?): String = v?.let { "%.1f".format(it) } ?: "—"
}