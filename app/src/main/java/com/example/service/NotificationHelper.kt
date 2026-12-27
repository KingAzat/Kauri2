package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

private const val TAG = "NotificationHelper"

object NotificationHelper {
    const val CHANNEL_BUDGETS = "kauri_budgets"
    const val CHANNEL_REMINDERS = "kauri_reminders"
    private const val REMINDER_REQUEST_CODE = 4201
    private const val REMINDER_NOTIF_ID = 4202
    private const val TEST_NOTIF_ID = 4299

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_BUDGETS,
                    "Alertes de budget",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications dès qu'un budget atteint 80 % ou 100 %."
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Rappel quotidien Kauri",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Rappel pour saisir vos dépenses du jour."
                }
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun mainActivityPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun postSafely(context: Context, notificationId: Int, notification: android.app.Notification): Boolean {
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Notification permission missing when posting notification $notificationId", e)
            false
        }
    }

    fun showBudgetAlert(
        context: Context,
        categoryName: String,
        percent: Int,
        spentFormatted: String,
        limitFormatted: String,
        notificationId: Int
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val title = if (percent >= 100) {
            "Budget dépassé : $categoryName"
        } else {
            "Budget bientôt atteint : $categoryName"
        }
        val body = "$spentFormatted dépensés sur $limitFormatted ($percent %)."

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGETS)
            .setSmallIcon(R.drawable.ic_stat_kauri)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainActivityPendingIntent(context, notificationId))
            .setAutoCancel(true)
            .build()

        return postSafely(context, notificationId, notification)
    }

    fun showTestNotification(context: Context): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kauri)
            .setContentTitle("Kauri • Notification active")
            .setContentText("Vos rappels quotidiens et alertes de budget fonctionnent parfaitement.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainActivityPendingIntent(context, TEST_NOTIF_ID))
            .setAutoCancel(true)
            .build()
        return postSafely(context, TEST_NOTIF_ID, notification)
    }

    fun scheduleDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pending)
        if (!enabled) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    fun showDailyReminder(context: Context): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kauri)
            .setContentTitle("N'oubliez pas vos dépenses du jour")
            .setContentText("Quelques secondes avec la saisie vocale Kauri pour garder vos comptes à jour.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainActivityPendingIntent(context, REMINDER_NOTIF_ID))
            .setAutoCancel(true)
            .build()
        return postSafely(context, REMINDER_NOTIF_ID, notification)
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.showDailyReminder(context)
    }
}
