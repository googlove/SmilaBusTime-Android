package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DepartureBoard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.DepartureBoard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.models.BusRoute
import com.example.data.repository.BusRepository
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.NavItemSpec

enum class MainTab {
    ROUTES, BOARD, PLANNER, INFO
}

@Composable
fun MainScreen(
    repository: BusRepository,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(MainTab.ROUTES) }
    var selectedBus by remember { mutableStateOf<BusRoute?>(null) }
    val allRoutes = remember(repository) { repository.getBusRoutes() }

    val navItems = remember {
        listOf(
            NavItemSpec(
                id = MainTab.ROUTES.name,
                label = "Маршрути",
                selectedIcon = Icons.Filled.DirectionsBus,
                unselectedIcon = Icons.Outlined.DirectionsBus,
                testTag = "tab_routes"
            ),
            NavItemSpec(
                id = MainTab.BOARD.name,
                label = "Табло",
                selectedIcon = Icons.Filled.DepartureBoard,
                unselectedIcon = Icons.Outlined.DepartureBoard,
                testTag = "tab_board"
            ),
            NavItemSpec(
                id = MainTab.PLANNER.name,
                label = "Поїздка",
                selectedIcon = Icons.Filled.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                testTag = "tab_planner"
            ),
            NavItemSpec(
                id = MainTab.INFO.name,
                label = "Інфо",
                selectedIcon = Icons.Filled.Info,
                unselectedIcon = Icons.Outlined.Info,
                testTag = "tab_info"
            )
        )
    }

    LiquidGlassBackground(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isMediumOrExpanded = maxWidth >= 600.dp
            val isExpandedTablet = maxWidth >= 840.dp
            val systemBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            // Return to Routes tab on Back press when on secondary tabs (and not viewing a detail overlay)
            BackHandler(enabled = selectedBus == null && currentTab != MainTab.ROUTES) {
                currentTab = MainTab.ROUTES
            }

            if (selectedBus != null && !isExpandedTablet) {
                RouteDetailScreen(
                    bus = selectedBus!!,
                    repository = repository,
                    onBack = { selectedBus = null },
                    contentBottomPadding = PaddingValues(bottom = systemBottomInset),
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isMediumOrExpanded) {
                // Canonical Medium (Foldable) & Expanded (Tablet) Layout with Liquid Glass Navigation Rail
                val railContentBottomPadding = PaddingValues(bottom = systemBottomInset)

                Row(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassNavRail(
                        items = navItems,
                        selectedId = currentTab.name,
                        onSelect = { id ->
                            currentTab = MainTab.valueOf(id)
                            if (!isExpandedTablet) {
                                selectedBus = null
                            }
                        },
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        themeIcon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        when (currentTab) {
                            MainTab.ROUTES -> {
                                if (isExpandedTablet) {
                                    // Canonical List-Detail side-by-side for tablets
                                    val activeDetailBus = selectedBus ?: allRoutes.firstOrNull()
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        RoutesScreen(
                                            repository = repository,
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = onToggleTheme,
                                            onSelectBus = { selectedBus = it },
                                            selectedBusNumber = activeDetailBus?.number,
                                            gridColumns = 1,
                                            showThemeButtonInHeader = false,
                                            contentBottomPadding = railContentBottomPadding,
                                            modifier = Modifier
                                                .weight(0.92f)
                                                .fillMaxHeight()
                                        )
                                        if (activeDetailBus != null) {
                                            RouteDetailScreen(
                                                bus = activeDetailBus,
                                                repository = repository,
                                                onBack = null,
                                                contentBottomPadding = railContentBottomPadding,
                                                modifier = Modifier
                                                    .weight(1.18f)
                                                    .fillMaxHeight()
                                                    .windowInsetsPadding(WindowInsets.statusBars)
                                            )
                                        }
                                    }
                                } else {
                                    // Medium (600-839dp): 2-column grid for foldables & small tablets
                                    RoutesScreen(
                                        repository = repository,
                                        isDarkTheme = isDarkTheme,
                                        onToggleTheme = onToggleTheme,
                                        onSelectBus = { selectedBus = it },
                                        selectedBusNumber = selectedBus?.number,
                                        gridColumns = 2,
                                        showThemeButtonInHeader = false,
                                        contentBottomPadding = railContentBottomPadding,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            MainTab.BOARD -> {
                                StopBoardScreen(
                                    repository = repository,
                                    onSelectBus = { bus ->
                                        selectedBus = bus
                                        if (isExpandedTablet) {
                                            currentTab = MainTab.ROUTES
                                        }
                                    },
                                    isExpandedScreen = isExpandedTablet,
                                    contentBottomPadding = railContentBottomPadding,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            MainTab.PLANNER -> {
                                TripPlannerScreen(
                                    repository = repository,
                                    onSelectBus = { bus ->
                                        selectedBus = bus
                                        if (isExpandedTablet) {
                                            currentTab = MainTab.ROUTES
                                        }
                                    },
                                    isExpandedScreen = isExpandedTablet,
                                    contentBottomPadding = railContentBottomPadding,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            MainTab.INFO -> {
                                InfoScreen(
                                    repository = repository,
                                    contentBottomPadding = railContentBottomPadding,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact (Phone) Layout with Floating Liquid Glass Bottom Bar
                val floatingBarClearance = PaddingValues(bottom = systemBottomInset + 88.dp)

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentTab) {
                        MainTab.ROUTES -> {
                            RoutesScreen(
                                repository = repository,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onSelectBus = { selectedBus = it },
                                gridColumns = 1,
                                showThemeButtonInHeader = true,
                                contentBottomPadding = floatingBarClearance,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        MainTab.BOARD -> {
                            StopBoardScreen(
                                repository = repository,
                                onSelectBus = { selectedBus = it },
                                isExpandedScreen = false,
                                contentBottomPadding = floatingBarClearance,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        MainTab.PLANNER -> {
                            TripPlannerScreen(
                                repository = repository,
                                onSelectBus = { selectedBus = it },
                                isExpandedScreen = false,
                                contentBottomPadding = floatingBarClearance,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        MainTab.INFO -> {
                            InfoScreen(
                                repository = repository,
                                contentBottomPadding = floatingBarClearance,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    LiquidGlassBottomBar(
                        items = navItems,
                        selectedId = currentTab.name,
                        onSelect = { id -> currentTab = MainTab.valueOf(id) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
