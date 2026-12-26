package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.BusRoute
import com.example.data.models.NextDepartureInfo
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.LocalGlassPalette

fun parseHexColor(colorStr: String?, defaultColor: Color = BusBluePrimary): Color {
    if (colorStr.isNullOrBlank()) return defaultColor
    return try {
        val clean = colorStr.trim().removePrefix("#")
        val longVal = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or longVal)
            8 -> Color(longVal)
            else -> defaultColor
        }
    } catch (_: Exception) {
        defaultColor
    }
}

@Composable
fun BusCard(
    bus: BusRoute,
    nextDeparture: NextDepartureInfo?,
    isFavorite: Boolean,
    isSelected: Boolean = false,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val routeColor = parseHexColor(bus.color)
    val glass = LocalGlassPalette.current

    LiquidGlassCard(
        strong = isSelected,
        tintOverlay = if (isSelected) BusBluePrimary.copy(alpha = if (glass.isDark) 0.16f else 0.08f) else Color.Transparent,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("bus_card_${bus.number}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bus Number Luminous Badge
            Box(
                modifier = Modifier
                    .widthIn(min = 58.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(routeColor, routeColor.copy(alpha = 0.80f))
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "№${bus.number}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Route Metadata & Title
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (bus.isUrban) "Міський" else "Приміський",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = bus.fare,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = bus.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Favorite Button (48.dp touch target)
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${bus.number}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Видалити з обраного" else "Додати в обране",
                    tint = if (isFavorite) AccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Next Departure Glass Pill — structured cleanly so time and stop NEVER collide
        val isSoon = nextDeparture != null && nextDeparture.diffMinutes <= 15
        val pillBg = when {
            isSoon -> glass.liveContainer
            nextDeparture != null -> glass.glassSurfaceSubtle
            else -> glass.glassSurfaceSubtle.copy(alpha = 0.45f)
        }
        val primaryTextColor = if (isSoon) glass.liveOnContainer else MaterialTheme.colorScheme.onSurface

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = pillBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSoon) glass.liveTint else MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (nextDeparture != null) {
                    val diffLabel = when {
                        nextDeparture.diffMinutes <= 0 -> "зараз"
                        nextDeparture.diffMinutes < 60 -> "через ${nextDeparture.diffMinutes} хв"
                        else -> {
                            val h = nextDeparture.diffMinutes / 60
                            val m = nextDeparture.diffMinutes % 60
                            if (m == 0) "через $h год" else "через $h год $m хв"
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "О ${nextDeparture.timeFormatted} • $diffLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (nextDeparture.stopName.isNotBlank()) {
                            Text(
                                text = nextDeparture.stopName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val showLastWarning = nextDeparture.isLastTrip ||
                        (nextDeparture.minutesUntilLast != null && nextDeparture.minutesUntilLast in 0..60)
                    if (showLastWarning) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AlertRose.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (nextDeparture.isLastTrip) "Останній" else "Ост. о ${nextDeparture.lastDepartureFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (glass.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "На сьогодні рейсів більше немає",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
