package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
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
import com.example.data.models.BusRoute
import com.example.data.repository.BusRepository
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.LocalGlassPalette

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
    var reminderTimeDialog by remember { mutableStateOf<String?>(null) }

    val routeColor = parseHexColor(bus.color)
    val curMinutes = repository.getCurrentMinutes()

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
            // Direction selector pills (never overflow or wrap)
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
                        }
                    }
                }
            }

            // Stops & departure times
            if (currentDirData != null) {
                val departureTimes = currentDirData.departureTimes
                items(currentDirData.stops) { stop ->
                    StopScheduleCard(
                        stopName = stop.name,
                        offsetBadge = if (stop.offsetMin > 0) "+${stop.offsetMin} хв" else null,
                        routeColor = routeColor,
                        times = departureTimes.mapNotNull { depStr ->
                            val baseMin = repository.parseTimeStr(depStr) ?: return@mapNotNull null
                            val stopMin = baseMin + stop.offsetMin
                            val note = repository.extractDayNote(depStr)
                            val isUpcoming = stopMin >= curMinutes && repository.noteMatchesToday(note)
                            Triple(repository.minToHHMM(stopMin), note, isUpcoming)
                        },
                        onTimeTap = { formatted ->
                            reminderTimeDialog = "$formatted на зупинці «${stop.name}»"
                        }
                    )
                }
            } else if (currentFallbackRoute != null) {
                items(currentFallbackRoute.stops) { stop ->
                    StopScheduleCard(
                        stopName = stop.name,
                        offsetBadge = null,
                        routeColor = routeColor,
                        times = stop.times.mapNotNull { timeStr ->
                            val tMin = repository.parseTimeStr(timeStr) ?: return@mapNotNull null
                            val note = repository.extractDayNote(timeStr)
                            val isUpcoming = tMin >= curMinutes && repository.noteMatchesToday(note)
                            val timeOnly = timeStr.split(" ")[0]
                            Triple(timeOnly, note, isUpcoming)
                        },
                        onTimeTap = { formatted ->
                            reminderTimeDialog = "$formatted на зупинці «${stop.name}»"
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

    if (reminderTimeDialog != null) {
        val target = reminderTimeDialog!!
        AlertDialog(
            onDismissRequest = { reminderTimeDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = AccentGold
                )
            },
            title = { Text("Нагадування про рейс") },
            text = { Text("Встановити нагадування на $target?") },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                                vm?.defaultVibrator?.vibrate(
                                    VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE)
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                v?.vibrate(VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE))
                            }
                        } catch (_: Exception) {
                        }
                        Toast.makeText(context, "Нагадування збережено: $target", Toast.LENGTH_SHORT).show()
                        reminderTimeDialog = null
                    }
                ) {
                    Text("Встановити")
                }
            },
            dismissButton = {
                TextButton(onClick = { reminderTimeDialog = null }) {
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
    times: List<Triple<String, String?, Boolean>>,
    onTimeTap: (String) -> Unit
) {
    val glass = LocalGlassPalette.current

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
            times.forEach { (timeText, note, isUpcoming) ->
                val bg = if (isUpcoming) glass.liveContainer else glass.glassSurfaceSubtle
                val fg = if (isUpcoming) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface
                val borderCol = if (isUpcoming) glass.liveTint.copy(alpha = 0.45f) else glass.glassBorderBottom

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
                        if (!note.isNullOrBlank()) {
                            Text(
                                text = "($note)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUpcoming) glass.liveOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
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
