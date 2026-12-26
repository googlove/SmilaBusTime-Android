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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DepartureBoard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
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
import com.example.data.models.ScheduleDay
import com.example.data.models.StopBoardEntry
import com.example.data.repository.BusRepository
import com.example.notifications.BusReminderManager
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BOARD_POPULAR_STOPS = listOf(
    "Центр", "АС-2", "Школа №3", "Пушка", "Вул. Волошкова", "Юрова гора", "Завод СМЕЗ", "Вокзал"
)

@Composable
fun StopBoardScreen(
    repository: BusRepository,
    onSelectBus: (BusRoute) -> Unit,
    isExpandedScreen: Boolean = false,
    contentBottomPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassPalette.current

    val allStops = remember { repository.getAllStopNames() }
    val homeStop = remember { repository.getHomeStop() }
    val workStop = remember { repository.getWorkStop() }
    var favoriteStops by remember { mutableStateOf(repository.getFavoriteStops()) }

    var selectedStop by remember {
        mutableStateOf(
            homeStop
                ?: favoriteStops.firstOrNull()
                ?: workStop
                ?: allStops.firstOrNull { it.contains("Центр", ignoreCase = true) }
                ?: allStops.firstOrNull()
                ?: "Центр"
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDay by remember { mutableStateOf(ScheduleDay.TODAY) }
    var currentTimeStr by remember { mutableStateOf("") }
    var activeReminders by remember { mutableStateOf(BusReminderManager.getSavedReminders(context)) }

    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTimeStr = sdf.format(Date())
            activeReminders = BusReminderManager.getSavedReminders(context)
            delay(10_000)
        }
    }

    val matchingStops = remember(searchQuery, allStops) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else allStops.filter { it.contains(q, ignoreCase = true) }.take(8)
    }

    val boardEntries: List<StopBoardEntry> = remember(selectedStop, selectedDay, currentTimeStr) {
        repository.findBoardEntriesForStop(selectedStop, selectedDay)
    }

    val isSelectedFavorite = favoriteStops.contains(selectedStop)

    val selectorPanel: @Composable (Modifier) -> Unit = { mod ->
        LiquidGlassCard(
            strong = true,
            contentPadding = PaddingValues(16.dp),
            modifier = mod
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BusBluePrimary.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DepartureBoard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Табло зупинки",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Усі автобуси через обрану зупинку",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentTimeStr.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = currentTimeStr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search any stop in Smila
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Знайти зупинку Сміли…",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Пошук зупинки"
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистити")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("board_stop_search")
            )

            if (matchingStops.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glass.glassSurfaceSubtle,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        matchingStops.forEachIndexed { idx, stop ->
                            Text(
                                text = stop,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (stop == selectedStop) FontWeight.Bold else FontWeight.Normal,
                                color = if (stop == selectedStop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedStop = stop
                                        searchQuery = ""
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                            if (idx < matchingStops.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick stops: Home, Work, Favorite Stops, Popular Stops
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("board_quick_stops")
            ) {
                if (!homeStop.isNullOrBlank()) {
                    item {
                        LiquidGlassChip(
                            label = "Дім: $homeStop",
                            selected = selectedStop.equals(homeStop, true),
                            leadingIcon = Icons.Default.Home,
                            onClick = { selectedStop = homeStop }
                        )
                    }
                }
                if (!workStop.isNullOrBlank()) {
                    item {
                        LiquidGlassChip(
                            label = "Робота: $workStop",
                            selected = selectedStop.equals(workStop, true),
                            leadingIcon = Icons.Default.Work,
                            onClick = { selectedStop = workStop }
                        )
                    }
                }
                items(favoriteStops.sorted()) { favStop ->
                    if (!favStop.equals(homeStop, true) && !favStop.equals(workStop, true)) {
                        LiquidGlassChip(
                            label = favStop,
                            selected = selectedStop.equals(favStop, true),
                            leadingIcon = Icons.Default.Star,
                            onClick = { selectedStop = favStop }
                        )
                    }
                }
                items(BOARD_POPULAR_STOPS) { pop ->
                    if (!pop.equals(homeStop, true) &&
                        !pop.equals(workStop, true) &&
                        !favoriteStops.any { it.equals(pop, true) }
                    ) {
                        LiquidGlassChip(
                            label = pop,
                            selected = selectedStop.equals(pop, true),
                            onClick = { selectedStop = pop }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Day selector
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("board_day_selector")
            ) {
                items(ScheduleDay.entries) { day ->
                    LiquidGlassChip(
                        label = day.label,
                        selected = selectedDay == day,
                        onClick = { selectedDay = day }
                    )
                }
            }
        }
    }

    val boardList: @Composable (Modifier, PaddingValues) -> Unit = { mod, pad ->
        LazyColumn(
            modifier = mod.testTag("stop_board_list"),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isExpandedScreen) {
                item { selectorPanel(Modifier.fillMaxWidth()) }
            }

            // Active Stop Banner with Favorite Toggle
            item {
                LiquidGlassCard(
                    strong = true,
                    tintOverlay = BusBluePrimary.copy(alpha = if (glass.isDark) 0.16f else 0.08f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedStop,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedDay.label} • Маршрутів на табло: ${boardEntries.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                repository.toggleFavoriteStop(selectedStop)
                                favoriteStops = repository.getFavoriteStops()
                            },
                            modifier = Modifier.testTag("board_fav_stop_btn")
                        ) {
                            Icon(
                                imageVector = if (isSelectedFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isSelectedFavorite) "Видалити зупинку з обраних" else "Зберегти зупинку в обрані",
                                tint = if (isSelectedFavorite) AccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (boardEntries.isEmpty()) {
                item {
                    LiquidGlassCard(contentPadding = PaddingValues(22.dp)) {
                        Text(
                            text = "Рейсів для цієї зупинки не знайдено",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Спробуйте обрати іншу зупинку зі списку або змінити день тижня.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(boardEntries, key = { "${it.bus.number}|${it.directionName}" }) { entry ->
                    StopBoardEntryCard(
                        entry = entry,
                        selectedDay = selectedDay,
                        repository = repository,
                        onClick = { onSelectBus(entry.bus) }
                    )
                }
            }

            // Global Active Reminders Panel (manage all scheduled push alerts in one place)
            if (activeReminders.isNotEmpty()) {
                item {
                    LiquidGlassCard(
                        tintOverlay = AccentGold.copy(alpha = 0.12f),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("board_reminders_card")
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
                                text = "Мої активні нагадування (${activeReminders.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeReminders.forEach { rem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "№${rem.busNumber} о ${rem.departureTime} • ${rem.stopName} (за ${rem.leadMinutes} хв${if (rem.repeatWeekdays) ", Пн–Пт" else ""})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            BusReminderManager.cancelReminder(context, rem.id)
                                            activeReminders = BusReminderManager.getSavedReminders(context)
                                        }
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
            Box(modifier = Modifier.weight(0.92f)) {
                selectorPanel(Modifier.fillMaxWidth())
            }
            boardList(
                Modifier
                    .weight(1.18f)
                    .fillMaxHeight(),
                PaddingValues(bottom = 20.dp)
            )
        }
    } else {
        boardList(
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
private fun StopBoardEntryCard(
    entry: StopBoardEntry,
    selectedDay: ScheduleDay,
    repository: BusRepository,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val busColor = parseHexColor(entry.bus.color)
    val isSoon = selectedDay == ScheduleDay.TODAY && entry.diffMinutes != null && entry.diffMinutes in 0..15

    LiquidGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("board_entry_${entry.bus.number}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 56.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(busColor)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "№${entry.bus.number}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.directionName.ifBlank { entry.bus.title },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.followUpTimes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Далі: ${entry.followUpTimes.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (entry.isLastTrip) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = AlertRose.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "Останній рейс",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (glass.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                if (entry.nextTimeFormatted != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSoon) glass.liveContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = entry.nextTimeFormatted,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSoon) glass.liveOnContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (selectedDay == ScheduleDay.TODAY && entry.diffMinutes != null) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = repository.formatDiffMinutes(entry.diffMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSoon) glass.liveTint else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Text(
                        text = "Завершено",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
