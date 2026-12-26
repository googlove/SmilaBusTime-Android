package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.models.BusRoute
import com.example.data.models.ScheduleDay
import com.example.data.repository.BusRepository
import com.example.notifications.BusReminderManager
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AlertRose
import com.example.ui.theme.LocalGlassPalette

private data class PendingReminderTarget(
    val stopName: String,
    val departureTime: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouteDetailScreen(
    bus: BusRoute,
    repository: BusRepository,
    onBack: (() -> Unit)? = null,
    contentBottomPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val context = LocalContext.current
    val glass = LocalGlassPalette.current
    var isFavorite by remember(bus.number) { mutableStateOf(repository.isFavorite(bus.number)) }
    var selectedDirectionIndex by remember(bus.number) { mutableIntStateOf(0) }
    var selectedDay by remember(bus.number) { mutableStateOf(ScheduleDay.TODAY) }
    var reminderTarget by remember { mutableStateOf<PendingReminderTarget?>(null) }
    var leadMinutes by remember { mutableIntStateOf(10) }
    var repeatWeekdays by remember { mutableStateOf(false) }
    var savedReminders by remember(bus.number) {
        mutableStateOf(BusReminderManager.getSavedReminders(context).filter { it.busNumber == bus.number })
    }

    fun executeScheduleReminder(target: PendingReminderTarget, lead: Int, repeat: Boolean) {
        val saved = BusReminderManager.scheduleReminder(
            context = context,
            busNumber = bus.number,
            stopName = target.stopName,
            departureTime = target.departureTime,
            leadMinutes = lead,
            repeatWeekdays = repeat
        )
        if (saved != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(
                        VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    v?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } catch (_: Exception) {
            }
            savedReminders = BusReminderManager.getSavedReminders(context).filter { it.busNumber == bus.number }
            val repeatHint = if (repeat) " (Пн–Пт)" else ""
            Toast.makeText(
                context,
                "Нагадування за $lead хв до ${target.departureTime}$repeatHint збережено",
                Toast.LENGTH_SHORT
            ).show()
        }
        reminderTarget = null
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = reminderTarget
        if (granted && pending != null) {
            executeScheduleReminder(pending, leadMinutes, repeatWeekdays)
        } else {
            Toast.makeText(
                context,
                "Дозвіл на сповіщення потрібен для нагадувань про автобус",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val routeColor = parseHexColor(bus.color)
    val curMinutes = repository.getCurrentMinutes()
    val lastDepMin = remember(bus, selectedDay) { repository.findLastDepartureForDay(bus, selectedDay) }
    val showLastTripBanner = selectedDay == ScheduleDay.TODAY &&
        lastDepMin != null &&
        (lastDepMin - curMinutes) in 0..60

    val hasDirectionRoutes = bus.directionRoutes != null &&
        (bus.directionRoutes.forward != null || bus.directionRoutes.backward != null)

    val currentDirData = if (hasDirectionRoutes) {
        if (selectedDirectionIndex == 0) bus.directionRoutes?.forward else bus.directionRoutes?.backward
    } else null

    val currentFallbackRoute = if (!hasDirectionRoutes && bus.routes.isNotEmpty()) {
        bus.routes.getOrNull(selectedDirectionIndex) ?: bus.routes.first()
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (onBack != null) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
    ) {
        // Liquid Glass Header Bar
        LiquidGlassCard(
            strong = true,
            shape = if (onBack != null) RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp) else RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onBack == null) Modifier.padding(horizontal = 12.dp, vertical = 12.dp) else Modifier)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = routeColor
                ) {
                    Text(
                        text = "№${bus.number}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = bus.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (!bus.mapIframeSrc.isNullOrBlank()) {
                    IconButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(bus.mapIframeSrc)))
                        },
                        modifier = Modifier.testTag("detail_map_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Схема маршруту на карті",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = { isFavorite = repository.toggleFavorite(bus.number) },
                    modifier = Modifier.testTag("detail_fav_btn")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isFavorite) "В обраному" else "Додати в обране",
                        tint = if (isFavorite) AccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Direction selector pills
            if (hasDirectionRoutes) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassChip(
                            label = "Прямий напрямок",
                            selected = selectedDirectionIndex == 0,
                            onClick = { selectedDirectionIndex = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dir_forward_tab")
                        )
                        LiquidGlassChip(
                            label = "Зворотній напрямок",
                            selected = selectedDirectionIndex == 1,
                            onClick = { selectedDirectionIndex = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dir_backward_tab")
                        )
                    }
                }
            } else if (bus.routes.size > 1) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(bus.routes) { index, route ->
                            LiquidGlassChip(
                                label = route.direction,
                                selected = selectedDirectionIndex == index,
                                onClick = { selectedDirectionIndex = index }
                            )
                        }
                    }
                }
            }

            // Day of Week Schedule Selector (Today / Tomorrow / Weekdays / Weekend)
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_day_selector"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ScheduleDay.entries) { day ->
                        LiquidGlassChip(
                            label = day.label,
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            modifier = Modifier.testTag("day_chip_${day.name.lowercase()}")
                        )
                    }
                }
            }

            // Last Trip Warning Banner (< 60 min left today)
            if (showLastTripBanner && lastDepMin != null) {
                item {
                    val left = (lastDepMin - curMinutes).coerceAtLeast(0)
                    LiquidGlassCard(
                        strong = true,
                        tintOverlay = AlertRose.copy(alpha = 0.18f),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("last_trip_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (glass.isDark) Color(0xFFFCA5A5) else AlertRose,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Останній рейс сьогодні о ${repository.minToHHMM(lastDepMin)} (залишилось $left хв)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (glass.isDark) Color(0xFFFECACA) else Color(0xFF991B1B),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Active Reminders for this route
            if (savedReminders.isNotEmpty()) {
                item {
                    LiquidGlassCard(
                        tintOverlay = AccentGold.copy(alpha = 0.12f),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("active_reminders_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Активні нагадування (${savedReminders.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedReminders.forEach { rem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${rem.departureTime} • ${rem.stopName} (за ${rem.leadMinutes} хв${if (rem.repeatWeekdays) ", Пн–Пт" else ""})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            BusReminderManager.cancelReminder(context, rem.id)
                                            savedReminders = BusReminderManager.getSavedReminders(context)
                                                .filter { it.busNumber == bus.number }
                                        },
                                        modifier = Modifier.testTag("cancel_reminder_${rem.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Скасувати нагадування",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Direction summary card
            item {
                val dirTitle = currentDirData?.name ?: currentFallbackRoute?.direction ?: bus.title
                val workDays = currentDirData?.workDays ?: currentFallbackRoute?.workDays

                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = routeColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dirTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!workDays.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = workDays,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Натисніть на будь-який час, щоб встановити push-нагадування",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Stops & departure times filtered by selectedDay
            if (currentDirData != null) {
                val departureTimes = currentDirData.departureTimes
                items(currentDirData.stops) { stop ->
                    val parsedTimes = departureTimes.mapNotNull { depStr ->
                        val baseMin = repository.parseTimeStr(depStr) ?: return@mapNotNull null
                        val stopMin = baseMin + stop.offsetMin
                        val note = repository.extractDayNote(depStr)
                        val matchesDay = repository.noteMatchesDay(note, selectedDay)
                        val isUpcoming = matchesDay && (selectedDay != ScheduleDay.TODAY || stopMin >= curMinutes)
                        Triple(repository.minToHHMM(stopMin), note, isUpcoming to matchesDay)
                    }
                    StopScheduleCard(
                        stopName = stop.name,
                        offsetBadge = if (stop.offsetMin > 0) "+${stop.offsetMin} хв" else null,
                        routeColor = routeColor,
                        times = parsedTimes,
                        onTimeTap = { formatted ->
                            reminderTarget = PendingReminderTarget(stop.name, formatted)
                        }
                    )
                }
            } else if (currentFallbackRoute != null) {
                items(currentFallbackRoute.stops) { stop ->
                    val parsedTimes = stop.times.mapNotNull { timeStr ->
                        val tMin = repository.parseTimeStr(timeStr) ?: return@mapNotNull null
                        val note = repository.extractDayNote(timeStr)
                        val matchesDay = repository.noteMatchesDay(note, selectedDay)
                        val isUpcoming = matchesDay && (selectedDay != ScheduleDay.TODAY || tMin >= curMinutes)
                        val timeOnly = timeStr.split(" ")[0]
                        Triple(timeOnly, note, isUpcoming to matchesDay)
                    }
                    StopScheduleCard(
                        stopName = stop.name,
                        offsetBadge = null,
                        routeColor = routeColor,
                        times = parsedTimes,
                        onTimeTap = { formatted ->
                            reminderTarget = PendingReminderTarget(stop.name, formatted)
                        }
                    )
                }
            }

            // Fare Card
            item {
                LiquidGlassCard(
                    strong = true,
                    tintOverlay = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Вартість проїзду: ${bus.fare}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!bus.fareNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bus.fareNote.replace("<br>", "\n"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (reminderTarget != null) {
        val target = reminderTarget!!
        AlertDialog(
            onDismissRequest = { reminderTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = AccentGold
                )
            },
            title = {
                Text(
                    text = "Нагадування • №${bus.number}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Рейс о ${target.departureTime} із зупинки «${target.stopName}».",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = "Сповістити заздалегідь:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { mins ->
                            LiquidGlassChip(
                                label = "За $mins хв",
                                selected = leadMinutes == mins,
                                onClick = { leadMinutes = mins },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reminder_lead_$mins")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Повторювати по буднях",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Щодня з Пн по Пт",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = repeatWeekdays,
                            onCheckedChange = { repeatWeekdays = it },
                            modifier = Modifier.testTag("reminder_repeat_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        if (needsPermission) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            executeScheduleReminder(target, leadMinutes, repeatWeekdays)
                        }
                    },
                    modifier = Modifier.testTag("confirm_reminder_btn")
                ) {
                    Text("Увімкнути")
                }
            },
            dismissButton = {
                TextButton(onClick = { reminderTarget = null }) {
                    Text("Скасувати")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StopScheduleCard(
    stopName: String,
    offsetBadge: String?,
    routeColor: Color,
    times: List<Triple<String, String?, Pair<Boolean, Boolean>>>,
    onTimeTap: (String) -> Unit
) {
    val glass = LocalGlassPalette.current
    val activeTimes = times.filter { it.third.second }
    val displayTimes = if (activeTimes.isNotEmpty()) activeTimes else times
    val lastIdx = displayTimes.lastIndex

    LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(routeColor)
            )
            Text(
                text = stopName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (offsetBadge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = glass.glassSurfaceSubtle
                ) {
                    Text(
                        text = offsetBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displayTimes.forEachIndexed { idx, (timeText, note, flags) ->
                val (isUpcoming, _) = flags
                val isLastOfDay = idx == lastIdx && displayTimes.size > 1
                val bg = when {
                    isLastOfDay && isUpcoming -> AlertRose.copy(alpha = 0.20f)
                    isUpcoming -> glass.liveContainer
                    else -> glass.glassSurfaceSubtle
                }
                val fg = when {
                    isLastOfDay && isUpcoming -> if (glass.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                    isUpcoming -> glass.liveOnContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val borderCol = when {
                    isLastOfDay && isUpcoming -> AlertRose.copy(alpha = 0.50f)
                    isUpcoming -> glass.liveTint.copy(alpha = 0.45f)
                    else -> glass.glassBorderBottom
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                        .clickable { onTimeTap(timeText) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isUpcoming) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (isLastOfDay) {
                            Text(
                                text = "ост.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else if (!note.isNullOrBlank()) {
                            Text(
                                text = "($note)",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
