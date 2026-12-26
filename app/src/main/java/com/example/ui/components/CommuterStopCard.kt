package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.BusRoute
import com.example.data.models.ScheduleDay
import com.example.data.models.StopDepartureItem
import com.example.data.repository.BusRepository
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.LocalGlassPalette

enum class CommuterSlot { HOME, WORK }

private val POPULAR_COMMUTER_STOPS = listOf(
    "АС-2", "Центр", "Школа №3", "Пушка", "Вул. Волошкова", "Юрова гора", "Завод СМЕЗ", "Вокзал"
)

@Composable
fun CommuterStopCard(
    repository: BusRepository,
    currentTimeKey: String,
    onSelectBus: (BusRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    var activeSlot by remember { mutableStateOf(CommuterSlot.HOME) }
    var homeStop by remember { mutableStateOf(repository.getHomeStop()) }
    var workStop by remember { mutableStateOf(repository.getWorkStop()) }
    var pickerSlot by remember { mutableStateOf<CommuterSlot?>(null) }

    val selectedStop = if (activeSlot == CommuterSlot.HOME) homeStop else workStop
    val departures: List<StopDepartureItem> = remember(selectedStop, currentTimeKey) {
        if (selectedStop.isNullOrBlank()) emptyList()
        else repository.findUpcomingDeparturesForStop(selectedStop, ScheduleDay.TODAY, limit = 3)
    }

    LiquidGlassCard(
        strong = true,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("commuter_stop_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassChip(
                label = "Дім",
                selected = activeSlot == CommuterSlot.HOME,
                leadingIcon = Icons.Default.Home,
                onClick = { activeSlot = CommuterSlot.HOME },
                modifier = Modifier.testTag("commuter_home_chip")
            )
            LiquidGlassChip(
                label = "Робота",
                selected = activeSlot == CommuterSlot.WORK,
                leadingIcon = Icons.Default.Work,
                onClick = { activeSlot = CommuterSlot.WORK },
                modifier = Modifier.testTag("commuter_work_chip")
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = { pickerSlot = activeSlot },
                modifier = Modifier.testTag("commuter_edit_stop_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Налаштувати зупинку",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedStop.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glass.glassSurfaceSubtle,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { pickerSlot = activeSlot }
                    .testTag("commuter_setup_cta")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeSlot == CommuterSlot.HOME) "Оберіть зупинку «Дім»" else "Оберіть зупинку «Робота»",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Бачитимете найближчі автобуси одразу при відкритті",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Обрати",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            Text(
                text = "Зупинка: $selectedStop",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (departures.isEmpty()) {
                Text(
                    text = "На сьогодні рейсів із цієї зупинки більше немає",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    departures.forEach { dep ->
                        val busColor = parseHexColor(dep.bus.color)
                        val isSoon = dep.diffMinutes <= 15
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (isSoon) glass.liveContainer else glass.glassSurfaceSubtle,
                            contentColor = if (isSoon) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBus(dep.bus) }
                                .testTag("commuter_dep_${dep.bus.number}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 46.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(busColor)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "№${dep.bus.number}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dep.directionName.ifBlank { dep.bus.title },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSoon) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (dep.isLastTrip) {
                                        Text(
                                            text = "Останній рейс сьогодні",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (glass.isDark) Color(0xFFFCA5A5) else AlertRose,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = dep.timeFormatted,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSoon) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = repository.formatDiffMinutes(dep.diffMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSoon) glass.liveTint else MaterialTheme.colorScheme.primary,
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
    }

    if (pickerSlot != null) {
        val editing = pickerSlot!!
        StopPickerDialog(
            title = if (editing == CommuterSlot.HOME) "Зупинка «Дім»" else "Зупинка «Робота»",
            currentStop = if (editing == CommuterSlot.HOME) homeStop else workStop,
            allStops = remember { repository.getAllStopNames() },
            onSelect = { chosen ->
                if (editing == CommuterSlot.HOME) {
                    repository.setHomeStop(chosen)
                    homeStop = chosen
                } else {
                    repository.setWorkStop(chosen)
                    workStop = chosen
                }
                pickerSlot = null
            },
            onDismiss = { pickerSlot = null }
        )
    }
}

@Composable
private fun StopPickerDialog(
    title: String,
    currentStop: String?,
    allStops: List<String>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, allStops) {
        val q = query.trim()
        if (q.isEmpty()) allStops.take(30)
        else allStops.filter { it.contains(q, ignoreCase = true) }.take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Пошук зупинки…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Очистити")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(POPULAR_COMMUTER_STOPS) { stop ->
                        LiquidGlassChip(
                            label = stop,
                            selected = currentStop.equals(stop, ignoreCase = true),
                            onClick = { onSelect(stop) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                ) {
                    items(filtered) { stop ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(stop) }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stop,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (currentStop.equals(stop, true)) FontWeight.Bold else FontWeight.Normal,
                                color = if (currentStop.equals(stop, true)) BusBluePrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        },
        confirmButton = {
            if (!currentStop.isNullOrBlank()) {
                TextButton(onClick = { onSelect(null) }) {
                    Text("Очистити", color = AccentGold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрити")
            }
        }
    )
}
