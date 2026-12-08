package com.example.fitlog.data.notifications

import android.content.Context
import androidx.work.*
import com.example.fitlog.data.preferences.UserPreferences
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    fun syncSchedules(prefs: UserPreferences) {
        if (prefs.weeklyReminderEnabled) {
            scheduleWeekly(prefs.weeklyReminderDayOfWeek, prefs.weeklyReminderHour, prefs.weeklyReminderMinute)
        } else {
            workManager.cancelUniqueWork(WORK_WEEKLY)
        }

        if (prefs.monthlyReminderEnabled) {
            scheduleMonthlyEndOfMonth(prefs.monthlyReminderHour, prefs.monthlyReminderMinute)
        } else {
            workManager.cancelUniqueWork(WORK_MONTHLY)
        }

        if (prefs.dailyHabitsReminderEnabled) {
            scheduleDaily(prefs.dailyReminderHour, prefs.dailyReminderMinute)
        } else {
            workManager.cancelUniqueWork(WORK_DAILY)
        }
    }

    fun scheduleWeekly(dayOfWeekIso: Int, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        val targetDow = DayOfWeek.of(dayOfWeekIso.coerceIn(1, 7))
        var nextRun = now.with(TemporalAdjusters.nextOrSame(targetDow))
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusWeeks(1)
        }
        val delayMin = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1)

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_WEEKLY))
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_WEEKLY,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Planuje powiadomienie dokładnie na ostatni dzień bieżącego (lub następnego) miesiąca kalendarzowego.
     */
    fun scheduleMonthlyEndOfMonth(hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        val currentYm = YearMonth.from(now)
        var target = currentYm.atEndOfMonth()
            .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        if (!target.isAfter(now)) {
            target = currentYm.plusMonths(1)
                .atEndOfMonth()
                .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        }
        val delayMin = Duration.between(now, target).toMinutes().coerceAtLeast(1)

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_MONTHLY))
            .build()

        workManager.enqueueUniqueWork(
            WORK_MONTHLY,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleDaily(hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var nextRun = now.withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        val delayMin = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1)

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_DAILY))
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_DAILY,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        private const val WORK_WEEKLY = "fitlog_weekly_reminder"
        private const val WORK_MONTHLY = "fitlog_monthly_reminder"
        private const val WORK_DAILY = "fitlog_daily_reminder"
    }
}