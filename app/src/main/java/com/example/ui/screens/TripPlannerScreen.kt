package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.BusRoute
import com.example.data.models.ScheduleDay
import com.example.data.models.TripPlanResult
import com.example.data.repository.BusRepository
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalGlassPalette

@Composable
fun TripPlannerScreen(
    repository: BusRepository,
    onSelectBus: (BusRoute) -> Unit,
    isExpandedScreen: Boolean = false,
    contentBottomPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    var fromStop by remember { mutableStateOf("") }
    var toStop by remember { mutableStateOf("") }
    var selectedDay by remember { mutableStateOf(ScheduleDay.TODAY) }
    var recentTrips by remember { mutableStateOf(repository.getRecentTrips()) }

    val allStops = remember { repository.getAllStopNames() }
    val popularStops = remember {
        listOf("АС-2", "Центр", "Школа №3", "Пушка", "Вул. Волошкова", "Юрова гора", "Завод СМЕЗ", "Вокзал")
    }

    val results = remember(fromStop, toStop, selectedDay) {
        if (fromStop.isNotBlank() && toStop.isNotBlank() && !fromStop.trim().equals(toStop.trim(), ignoreCase = true)) {
            repository.planTrip(fromStop, toStop, selectedDay)
        } else {
            emptyList()
        }
    }

    // Automatically save successful trip pairs to Recent Trips history
    LaunchedEffect(fromStop, toStop, results.size) {
        if (results.isNotEmpty() && fromStop.isNotBlank() && toStop.isNotBlank()) {
            repository.saveRecentTrip(fromStop, toStop)
            recentTrips = repository.getRecentTrips()
        }
    }

    val fromSuggestions = remember(fromStop, allStops) {
        if (fromStop.length < 2) emptyList()
        else allStops.filter { it.contains(fromStop.trim(), ignoreCase = true) && !it.equals(fromStop.trim(), true) }.take(5)
    }

    val toSuggestions = remember(toStop, allStops) {
        if (toStop.length < 2) emptyList()
        else allStops.filter { it.contains(toStop.trim(), ignoreCase = true) && !it.equals(toStop.trim(), true) }.take(5)
    }

    val inputPanel: @Composable (Modifier) -> Unit = { mod ->
        LiquidGlassCard(
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = mod
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BusBluePrimary.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Прокласти маршрут",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Оберіть зупинки — покажу найближчий автобус",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = fromStop,
                onValueChange = { fromStop = it },
                label = { Text("Звідки") },
                placeholder = { Text("Початкова зупинка") },
                leadingIcon = {
                    Surface(
                        shape = CircleShape,
                        color = LiveEmerald,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                trailingIcon = {
                    if (fromStop.isNotEmpty()) {
                        IconButton(onClick = { fromStop = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистити")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tp_from_input")
            )

            if (fromSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                SuggestionList(suggestions = fromSuggestions, onPick = { fromStop = it })
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        val tmp = fromStop
                        fromStop = toStop
                        toStop = tmp
                    },
                    modifier = Modifier.testTag("tp_swap_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Поміняти місцями",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = toStop,
                onValueChange = { toStop = it },
                label = { Text("Куди") },
                placeholder = { Text("Кінцева зупинка") },
                leadingIcon = {
                    Surface(
                        shape = CircleShape,
                        color = AlertRose,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("B", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                trailingIcon = {
                    if (toStop.isNotEmpty()) {
                        IconButton(onClick = { toStop = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистити")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tp_to_input")
            )

            if (toSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                SuggestionList(suggestions = toSuggestions, onPick = { toStop = it })
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Schedule Day Selector
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tp_day_selector")
            ) {
                items(ScheduleDay.entries) { day ->
                    LiquidGlassChip(
                        label = day.label,
                        selected = selectedDay == day,
                        onClick = { selectedDay = day }
                    )
                }
            }

            if (recentTrips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Нещодавні поїздки",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            repository.clearRecentTrips()
                            recentTrips = emptyList()
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Очистити", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("tp_recent_trips_row")
                ) {
                    items(recentTrips) { trip ->
                        LiquidGlassChip(
                            label = "${trip.fromStop} → ${trip.toStop}",
                            selected = fromStop.equals(trip.fromStop, true) && toStop.equals(trip.toStop, true),
                            leadingIcon = Icons.Default.History,
                            onClick = {
                                fromStop = trip.fromStop
                                toStop = trip.toStop
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Популярні зупинки",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(popularStops) { stop ->
                    LiquidGlassChip(
                        label = stop,
                        selected = fromStop.equals(stop, true) || toStop.equals(stop, true),
                        onClick = {
                            when {
                                fromStop.isBlank() -> fromStop = stop
                                toStop.isBlank() && !fromStop.equals(stop, true) -> toStop = stop
                                else -> fromStop = stop
                            }
                        }
                    )
                }
            }
        }
    }

    val resultsList: @Composable (Modifier, PaddingValues) -> Unit = { mod, pad ->
        LazyColumn(
            modifier = mod,
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isExpandedScreen) {
                item { inputPanel(Modifier.fillMaxWidth()) }
            }

            if (fromStop.isNotBlank() && toStop.isNotBlank()) {
                if (results.isEmpty()) {
                    item {
                        LiquidGlassCard(contentPadding = PaddingValues(22.dp)) {
                            Text(
                                text = "Прямого рейсу не знайдено",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Між «$fromStop» та «$toStop» немає прямого маршруту. Спробуйте сусідню зупинку або пересадку в центрі.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    item {
                        val glass = LocalGlassPalette.current
                        val nextUpcoming = results.firstOrNull { it.today && it.diff >= 0 }
                        LiquidGlassCard(
                            strong = true,
                            tintOverlay = if (nextUpcoming != null) glass.liveContainer.copy(alpha = 0.45f) else Color.Transparent,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                        Text(
                            text = if (nextUpcoming != null) {
                                val diffTxt = if (selectedDay == ScheduleDay.TODAY) {
                                    " (${repository.formatDiffMinutes(nextUpcoming.diff)})"
                                } else {
                                    " • ${selectedDay.label}"
                                }
                                "Найближчий: №${nextUpcoming.busNumber} о ${repository.minToHHMM(nextUpcoming.boardMin)}$diffTxt"
                            } else {
                                "На обраний день (${selectedDay.label}) рейсів більше немає"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (nextUpcoming != null) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface
                        )
                        }
                    }

                    items(results) { res ->
                        TripResultCard(
                            res = res,
                            repository = repository,
                            onClick = { onSelectBus(res.bus) }
                        )
                    }
                }
            } else if (isExpandedScreen) {
                item {
                    LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                        Text(
                            text = "Оберіть точки A та B ліворуч",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ми миттєво підберемо прямі міські й приміські рейси Сміли з точним часом відправлення.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (isExpandedScreen) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.weight(0.95f)) {
                inputPanel(Modifier.fillMaxWidth())
            }
            resultsList(
                Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                PaddingValues(bottom = 20.dp)
            )
        }
    } else {
        resultsList(
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 20.dp
            )
        )
    }
}

@Composable
private fun SuggestionList(
    suggestions: List<String>,
    onPick: (String) -> Unit
) {
    val glass = LocalGlassPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = glass.glassSurfaceStrong,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            suggestions.forEachIndexed { idx, s ->
                Text(
                    text = s,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(s) }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                )
                if (idx < suggestions.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun TripResultCard(
    res: TripPlanResult,
    repository: BusRepository,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val busColor = parseHexColor(res.color)
    val isPast = res.diff < 0
    val isSoon = res.today && res.diff in 0..15

    LiquidGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = busColor
            ) {
                Text(
                    text = "№${res.busNumber}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = res.dirName.ifEmpty { res.busTitle },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (res.urban) "Міський" else "Приміський",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    !res.today -> glass.glassSurfaceSubtle
                    isSoon -> glass.liveContainer
                    isPast -> glass.glassSurfaceSubtle
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = when {
                        !res.today -> "не сьогодні"
                        isPast -> repository.minToHHMM(res.boardMin)
                        else -> repository.formatDiffMinutes(res.diff)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        !res.today -> MaterialTheme.colorScheme.onSurfaceVariant
                        isSoon -> glass.liveOnContainer
                        isPast -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Properly weighted 3-column timeline — long Ukrainian stop names NEVER overflow or collide
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = repository.minToHHMM(res.boardMin),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = res.fromName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(min = 64.dp)
            ) {
                Text(
                    text = if (res.rideMin != null) "≈${repository.formatRide(res.rideMin)}" else "→",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.5.dp,
                    modifier = Modifier.width(56.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (res.arriveMin != null) repository.minToHHMM(res.arriveMin) else "--:--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = res.toName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    textAlign = TextAlign.End,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!res.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Графік: ${res.note}",
                style = MaterialTheme.typography.labelSmall,
                color = if (res.today) MaterialTheme.colorScheme.primary else AlertRose
            )
        }
    }
}
