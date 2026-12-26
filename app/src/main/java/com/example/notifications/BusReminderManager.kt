package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class SavedBusReminder(
    val id: Int,
    val busNumber: String,
    val stopName: String,
    val departureTime: String,
    val leadMinutes: Int,
    val repeatWeekdays: Boolean,
    val triggerAtMillis: Long
)

object BusReminderManager {

    const val CHANNEL_ID = "smilabus_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_BUS_NUMBER = "extra_bus_number"
    const val EXTRA_STOP_NAME = "extra_stop_name"
    const val EXTRA_DEPARTURE_TIME = "extra_departure_time"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    const val EXTRA_REPEAT_WEEKDAYS = "extra_repeat_weekdays"

    private const val PREFS_NAME = "smilabus_reminders_prefs"
    private const val KEY_REMINDERS = "saved_reminders"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Нагадування про автобуси",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Сповіщення за кілька хвилин до відправлення вашого рейсу"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun getSavedReminders(context: Context): List<SavedBusReminder> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return emptyList()
        val now = System.currentTimeMillis()
        val valid = mutableListOf<SavedBusReminder>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val repeat = o.optBoolean("repeatWeekdays", false)
                val triggerAt = o.optLong("triggerAtMillis", 0L)
                // Keep repeating reminders or upcoming one-shot reminders
                if (repeat || triggerAt > now - 60_000L) {
                    valid.add(
                        SavedBusReminder(
                            id = o.optInt("id"),
                            busNumber = o.optString("busNumber"),
                            stopName = o.optString("stopName"),
                            departureTime = o.optString("departureTime"),
                            leadMinutes = o.optInt("leadMinutes", 10),
                            repeatWeekdays = repeat,
                            triggerAtMillis = triggerAt
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return valid.sortedBy { it.triggerAtMillis }
    }

    private fun persistReminders(context: Context, list: List<SavedBusReminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("busNumber", r.busNumber)
                put("stopName", r.stopName)
                put("departureTime", r.departureTime)
                put("leadMinutes", r.leadMinutes)
                put("repeatWeekdays", r.repeatWeekdays)
                put("triggerAtMillis", r.triggerAtMillis)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS, arr.toString())
            .apply()
    }

    fun computeNextTriggerMillis(
        departureTime: String,
        leadMinutes: Int,
        repeatWeekdays: Boolean,
        fromTimeMillis: Long = System.currentTimeMillis()
    ): Long? {
        val parts = departureTime.trim().split(":")
        if (parts.size < 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        val cal = Calendar.getInstance().apply {
            timeInMillis = fromTimeMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -leadMinutes)
        }

        if (cal.timeInMillis <= fromTimeMillis + 15_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        if (repeatWeekdays) {
            while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            ) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        return cal.timeInMillis
    }

    fun scheduleReminder(
        context: Context,
        busNumber: String,
        stopName: String,
        departureTime: String,
        leadMinutes: Int,
        repeatWeekdays: Boolean
    ): SavedBusReminder? {
        ensureNotificationChannel(context)
        val triggerAt = computeNextTriggerMillis(departureTime, leadMinutes, repeatWeekdays) ?: return null
        val id = "$busNumber|$stopName|$departureTime|$leadMinutes".hashCode() and 0x7FFFFFFF

        val reminder = SavedBusReminder(
            id = id,
            busNumber = busNumber,
            stopName = stopName,
            departureTime = departureTime,
            leadMinutes = leadMinutes,
            repeatWeekdays = repeatWeekdays,
            triggerAtMillis = triggerAt
        )

        scheduleAlarmInternal(context, reminder)

        val updated = getSavedReminders(context)
            .filterNot { it.id == id }
            .plus(reminder)
        persistReminders(context, updated)
        return reminder
    }

    fun rescheduleNextWeekday(context: Context, reminder: SavedBusReminder) {
        if (!reminder.repeatWeekdays) {
            removeReminderFromStorage(context, reminder.id)
            return
        }
        val nextTrigger = computeNextTriggerMillis(
            departureTime = reminder.departureTime,
            leadMinutes = reminder.leadMinutes,
            repeatWeekdays = true,
            fromTimeMillis = System.currentTimeMillis() + 65_000L
        ) ?: return

        val next = reminder.copy(triggerAtMillis = nextTrigger)
        scheduleAlarmInternal(context, next)
        val updated = getSavedReminders(context)
            .filterNot { it.id == next.id }
            .plus(next)
        persistReminders(context, updated)
    }

    fun cancelReminder(context: Context, reminderId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BusReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
        removeReminderFromStorage(context, reminderId)
    }

    private fun removeReminderFromStorage(context: Context, reminderId: Int) {
        val updated = getSavedReminders(context).filterNot { it.id == reminderId }
        persistReminders(context, updated)
    }

    private fun scheduleAlarmInternal(context: Context, reminder: SavedBusReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BusReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_BUS_NUMBER, reminder.busNumber)
            putExtra(EXTRA_STOP_NAME, reminder.stopName)
            putExtra(EXTRA_DEPARTURE_TIME, reminder.departureTime)
            putExtra(EXTRA_LEAD_MINUTES, reminder.leadMinutes)
            putExtra(EXTRA_REPEAT_WEEKDAYS, reminder.repeatWeekdays)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Uses setAndAllowWhileIdle (zero restricted exact-alarm permissions, Google Play compliant)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
    }
}
