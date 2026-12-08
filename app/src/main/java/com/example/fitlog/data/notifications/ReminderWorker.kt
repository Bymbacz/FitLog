package com.example.fitlog.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first

class ReminderWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: TYPE_WEEKLY
        showNotification(type)

        // Po wysłaniu powiadomienia miesięcznego od razu planujemy kolejny koniec miesiąca kalendarzowego
        if (type == TYPE_MONTHLY) {
            val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
            if (prefs.monthlyReminderEnabled) {
                ReminderScheduler(appContext).scheduleMonthlyEndOfMonth(
                    prefs.monthlyReminderHour,
                    prefs.monthlyReminderMinute
                )
            }
        }
        return Result.success()
    }

    private fun showNotification(type: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)

        val (notifId, titleRes, bodyRes) = when (type) {
            TYPE_MONTHLY -> Triple(1002, R.string.notif_monthly_title, R.string.notif_monthly_body)
            TYPE_DAILY -> Triple(1003, R.string.notif_daily_title, R.string.notif_daily_body)
            else -> Triple(1001, R.string.notif_weekly_title, R.string.notif_weekly_body)
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(appContext.getString(titleRes))
            .setContentText(appContext.getString(bodyRes))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(notifId, notification)
    }

    companion object {
        const val CHANNEL_ID = "fitlog_reminders_channel"
        const val KEY_TYPE = "reminder_type"
        const val TYPE_WEEKLY = "weekly"
        const val TYPE_MONTHLY = "monthly"
        const val TYPE_DAILY = "daily"
    }
}