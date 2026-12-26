package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.models.ScheduleDay
import com.example.data.repository.BusRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmilaBusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SmilaBusWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, SmilaBusWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    for (id in ids) {
                        updateWidget(context, manager, id)
                    }
                }
            } catch (_: Exception) {
                // Ignore if widget manager unavailable in unit tests
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = BusRepository(context.applicationContext)
            val views = RemoteViews(context.packageName, R.layout.widget_smilabus)
            val nowStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            views.setTextViewText(R.id.widget_title, "SmilaBusTime • $nowStr")

            // Priority 1: Configured Home or Work stop departures
            val commuterStop = repo.getHomeStop() ?: repo.getWorkStop()
            val stopDepartures = if (commuterStop != null) {
                repo.findUpcomingDeparturesForStop(commuterStop, ScheduleDay.TODAY, limit = 2)
            } else {
                emptyList()
            }

            if (commuterStop != null && stopDepartures.isNotEmpty()) {
                val first = stopDepartures[0]
                views.setTextViewText(R.id.widget_subtitle, "Зупинка: $commuterStop")
                views.setTextViewText(R.id.widget_bus_badge, "№${first.bus.number}")
                views.setTextViewText(
                    R.id.widget_primary_time,
                    "О ${first.timeFormatted} • ${repo.formatDiffMinutes(first.diffMinutes)}"
                )
                views.setTextViewText(
                    R.id.widget_primary_stop,
                    first.directionName.ifBlank { first.bus.title }
                )

                val second = stopDepartures.getOrNull(1)
                if (second != null) {
                    views.setTextViewText(
                        R.id.widget_secondary_line,
                        "Далі: №${second.bus.number} о ${second.timeFormatted} (${repo.formatDiffMinutes(second.diffMinutes)})"
                    )
                } else {
                    views.setTextViewText(
                        R.id.widget_secondary_line,
                        if (first.isLastTrip) "Увага: це останній рейс сьогодні" else "Натисніть для повного розкладу"
                    )
                }
            } else {
                // Priority 2: Favorite routes (or all routes if no favorites yet)
                val allRoutes = repo.getBusRoutes()
                val favorites = repo.getFavorites()
                val candidates = if (favorites.isNotEmpty()) {
                    allRoutes.filter { favorites.contains(it.number) }
                } else {
                    allRoutes
                }
                val upcoming = candidates.mapNotNull { bus ->
                    repo.findNextDeparture(bus, ScheduleDay.TODAY)?.let { bus to it }
                }.sortedBy { it.second.minutes }

                views.setTextViewText(
                    R.id.widget_subtitle,
                    if (favorites.isNotEmpty()) "Обрані маршрути" else "Найближчий автобус у Смілі"
                )

                val firstPair = upcoming.firstOrNull()
                if (firstPair != null) {
                    val (bus, dep) = firstPair
                    views.setTextViewText(R.id.widget_bus_badge, "№${bus.number}")
                    views.setTextViewText(
                        R.id.widget_primary_time,
                        "О ${dep.timeFormatted} • ${repo.formatDiffMinutes(dep.diffMinutes)}"
                    )
                    views.setTextViewText(R.id.widget_primary_stop, dep.stopName.ifBlank { bus.title })

                    val secondPair = upcoming.getOrNull(1)
                    if (secondPair != null) {
                        views.setTextViewText(
                            R.id.widget_secondary_line,
                            "Далі: №${secondPair.first.number} о ${secondPair.second.timeFormatted} (${repo.formatDiffMinutes(secondPair.second.diffMinutes)})"
                        )
                    } else {
                        views.setTextViewText(
                            R.id.widget_secondary_line,
                            if (dep.isLastTrip) "Останній рейс на сьогодні" else "Натисніть для повного розкладу"
                        )
                    }
                } else {
                    views.setTextViewText(R.id.widget_bus_badge, "🚌")
                    views.setTextViewText(R.id.widget_primary_time, "На сьогодні рейсів немає")
                    views.setTextViewText(R.id.widget_primary_stop, "Відкрийте розклад на завтра")
                    views.setTextViewText(R.id.widget_secondary_line, "Оновіть або оберіть зупинку «Дім»")
                }
            }

            // Tap widget body -> open app
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            // Tap refresh icon -> refresh widget immediately
            val refreshIntent = Intent(context, SmilaBusWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                appWidgetId + 10000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
