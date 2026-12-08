package com.example.fitlog.data.notifications

import android.content.Context
import androidx.work.*
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    fun syncSchedules(weekly: Boolean, monthly: Boolean, daily: Boolean) {
        if (weekly) scheduleWeekly() else workManager.cancelUniqueWork(WORK_WEEKLY)
        if (monthly) scheduleMonthly() else workManager.cancelUniqueWork(WORK_MONTHLY)
        if (daily) scheduleDaily() else workManager.cancelUniqueWork(WORK_DAILY)
    }

    private fun scheduleWeekly() {
        val now = LocalDateTime.now()
        var nextSunday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            .withHour(19).withMinute(0).withSecond(0)
        if (!nextSunday.isAfter(now)) {
            nextSunday = nextSunday.plusWeeks(1)
        }
        val delayMin = Duration.between(now, nextSunday).toMinutes().coerceAtLeast(1)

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

    private fun scheduleMonthly() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(30, TimeUnit.DAYS)
            .setInitialDelay(30, TimeUnit.DAYS)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_MONTHLY))
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_MONTHLY,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun scheduleDaily() {
        val now = LocalDateTime.now()
        var nextRun = now.withHour(18).withMinute(0).withSecond(0)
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