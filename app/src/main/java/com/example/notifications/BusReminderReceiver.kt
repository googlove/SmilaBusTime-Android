package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class BusReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(BusReminderManager.EXTRA_REMINDER_ID, 0)
        val busNumber = intent.getStringExtra(BusReminderManager.EXTRA_BUS_NUMBER) ?: return
        val stopName = intent.getStringExtra(BusReminderManager.EXTRA_STOP_NAME) ?: "Зупинка"
        val departureTime = intent.getStringExtra(BusReminderManager.EXTRA_DEPARTURE_TIME) ?: ""
        val leadMinutes = intent.getIntExtra(BusReminderManager.EXTRA_LEAD_MINUTES, 10)
        val repeatWeekdays = intent.getBooleanExtra(BusReminderManager.EXTRA_REPEAT_WEEKDAYS, false)

        BusReminderManager.ensureNotificationChannel(context)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                id,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, BusReminderManager.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Автобус №$busNumber через $leadMinutes хв")
                .setContentText("Відправлення о $departureTime • $stopName")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Час виходити! Автобус №$busNumber відправляється о $departureTime із зупинки «$stopName».")
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(id, notification)
            } catch (_: SecurityException) {
                // Permission was revoked before notification fired
            }
        }

        // Reschedule for the next weekday if repeating, or clean up if one-shot
        BusReminderManager.rescheduleNextWeekday(
            context,
            SavedBusReminder(
                id = id,
                busNumber = busNumber,
                stopName = stopName,
                departureTime = departureTime,
                leadMinutes = leadMinutes,
                repeatWeekdays = repeatWeekdays,
                triggerAtMillis = System.currentTimeMillis()
            )
        )
    }
}
