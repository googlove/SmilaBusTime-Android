package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BusBlueDeep
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.BusCyanGlow
import com.example.ui.theme.LocalGlassPalette

/**
 * Ambient luminous mesh canvas that gives Liquid Glass surfaces visual depth and refraction.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.bgBase)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Top-left luminous azure orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.bgOrbTop.copy(alpha = if (glass.isDark) 0.55f else 0.52f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.14f, h * 0.08f),
                        radius = maxOf(w, h) * 0.55f
                    ),
                    radius = maxOf(w, h) * 0.55f,
                    center = Offset(w * 0.14f, h * 0.08f)
                )
                // Mid-right soft violet-indigo orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.bgOrbMid.copy(alpha = if (glass.isDark) 0.45f else 0.36f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.38f),
                        radius = maxOf(w, h) * 0.52f
                    ),
                    radius = maxOf(w, h) * 0.52f,
                    center = Offset(w * 0.90f, h * 0.38f)
                )
                // Bottom-left glacial teal orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.bgOrbBottom.copy(alpha = if (glass.isDark) 0.50f else 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.22f, h * 0.88f),
                        radius = maxOf(w, h) * 0.50f
                    ),
                    radius = maxOf(w, h) * 0.50f,
                    center = Offset(w * 0.22f, h * 0.88f)
                )
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

/**
 * Translucent Liquid Glass container with specular rim border and top-light sheen.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    tintOverlay: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val baseFill = if (strong) glass.glassSurfaceStrong else glass.glassSurface

    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            baseFill.copy(alpha = (baseFill.alpha + 0.10f).coerceAtMost(0.95f)),
            baseFill.copy(alpha = (baseFill.alpha - 0.06f).coerceAtLeast(0.35f))
        )
    )

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            glass.glassBorderTop,
            glass.glassBorderBottom,
            glass.glassBorderTop.copy(alpha = 0.45f)
        )
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (glass.isDark) 10.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.40f else 0.10f),
                spotColor = BusBluePrimary.copy(alpha = if (glass.isDark) 0.22f else 0.12f)
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (tintOverlay != Color.Transparent) Modifier.background(tintOverlay) else Modifier
            )
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(clickableModifier)
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Tactile single-line Liquid Glass filter/suggestion chip that never clips or wraps awkwardly.
 */
@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(50)

    val backgroundBrush = if (selected) {
        Brush.horizontalGradient(
            colors = listOf(
                BusBluePrimary,
                if (glass.isDark) BusCyanGlow.copy(alpha = 0.85f) else BusBlueDeep
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(glass.glassSurfaceStrong, glass.glassSurfaceSubtle)
        )
    }

    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.20f)))
    } else {
        Brush.linearGradient(listOf(glass.glassBorderTop, glass.glassBorderBottom))
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(backgroundBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Luminous Liquid Glass primary action button.
 */
@Composable
fun LiquidGlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentGradient: List<Color> = listOf(BusBluePrimary, BusBlueDeep)
) {
    val shape = RoundedCornerShape(16.dp)
    val brush = if (enabled) {
        Brush.horizontalGradient(accentGradient)
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(brush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f))
                ),
                shape = shape
            )
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Floating translucent Liquid Glass bottom bar for compact (phone) viewports.
 * Strictly applies navigationBarsPadding() so gesture pills / 3-button nav never clip it.
 */
data class NavItemSpec(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun LiquidGlassBottomBar(
    items: List<NavItemSpec>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.5f else 0.16f),
                    spotColor = BusBluePrimary.copy(alpha = 0.22f)
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(glass.glassSurfaceStrong, glass.glassSurface)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(glass.glassBorderTop, glass.glassBorderBottom)
                    ),
                    shape = shape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("bottom_nav_bar"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            BusBluePrimary.copy(alpha = if (glass.isDark) 0.32f else 0.16f),
                                            BusCyanGlow.copy(alpha = if (glass.isDark) 0.18f else 0.08f)
                                        )
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelect(item.id) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            modifier = Modifier.size(22.dp),
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating translucent Liquid Glass Navigation Rail for Medium & Expanded screens (tablets/foldables).
 */
@Composable
fun LiquidGlassNavRail(
    items: List<NavItemSpec>,
    selectedId: String,
    onSelect: (String) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    themeIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
            .width(92.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.12f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(glass.glassSurfaceStrong, glass.glassSurface)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(glass.glassBorderTop, glass.glassBorderBottom)),
                shape = shape
            )
            .padding(vertical = 14.dp, horizontal = 8.dp)
            .testTag("nav_rail"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand emblem
        Surface(
            shape = CircleShape,
            color = BusBluePrimary.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, glass.glassBorderTop),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "SB",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        items.forEach { item ->
            val isSelected = item.id == selectedId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                        if (isSelected) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    listOf(
                                        BusBluePrimary.copy(alpha = if (glass.isDark) 0.34f else 0.16f),
                                        BusCyanGlow.copy(alpha = if (glass.isDark) 0.18f else 0.08f)
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(item.id) }
                    .padding(horizontal = 4.dp, vertical = 8.dp)
                    .testTag(item.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    modifier = Modifier.size(22.dp),
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("rail_theme_toggle_btn")
        ) {
            Icon(
                imageVector = themeIcon,
                contentDescription = if (isDarkTheme) "Світла тема" else "Темна тема",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
