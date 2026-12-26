package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RiskSettingsScreen
import com.example.ui.screens.SignalDetailScreen
import com.example.ui.screens.SignalsScreen
import com.example.ui.state.LotWiseUiState
import com.example.ui.state.LotWiseViewModel
import com.example.ui.state.MainTab
import com.example.ui.theme.LotWiseThemeTokens
import java.util.Locale

private data class NavDestinationMeta(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NavItems = listOf(
    NavDestinationMeta(MainTab.SIGNALS, Icons.Rounded.CandlestickChart, Icons.Outlined.CandlestickChart),
    NavDestinationMeta(MainTab.CALCULATOR, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavDestinationMeta(MainTab.HISTORY, Icons.Rounded.History, Icons.Outlined.History),
    NavDestinationMeta(MainTab.RISK, Icons.Rounded.Shield, Icons.Outlined.Shield),
)

@Composable
fun LotWiseApp(
    viewModel: LotWiseViewModel,
    uiState: LotWiseUiState,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = LotWiseThemeTokens.colors

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val isTwoPaneSignals = maxWidth >= 840.dp
        val showingFullScreenDetail = uiState.selectedSignal != null && !isTwoPaneSignals

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWide && !showingFullScreenDetail) {
                    ColumnNavDividerAndBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        NavItems.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label,
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.buy,
                                    selectedTextColor = colors.buy,
                                    indicatorColor = colors.buyContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                    VerticalDivider(color = colors.border)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val activeSignal = uiState.selectedSignal
                    when {
                        showingFullScreenDetail && activeSignal != null -> {
                            SignalDetailScreen(
                                signal = activeSignal,
                                riskProfile = uiState.riskProfile,
                                usdRates = uiState.fxRates.usdRates,
                                isBookmarked = uiState.bookmarkedIds.contains(activeSignal.id),
                                showBackButton = true,
                                onBack = viewModel::closeSignalDetail,
                                onBookmarkToggle = { viewModel.toggleBookmark(activeSignal.id) },
                                onOpenInCalculator = { viewModel.openSignalInCalculator(activeSignal) },
                                onNotify = viewModel::notifyMessage,
                                modifier = Modifier.widthIn(max = 680.dp),
                            )
                        }

                        uiState.activeTab == MainTab.SIGNALS && isTwoPaneSignals -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                SignalsScreen(
                                    uiState = uiState,
                                    onSelectFilter = viewModel::selectFilter,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onSignalClick = viewModel::openSignalDetail,
                                    onBookmarkToggle = viewModel::toggleBookmark,
                                    onRefreshRates = { viewModel.refreshFxRates(silent = false) },
                                    onOpenRiskSettings = { viewModel.selectTab(MainTab.RISK) },
                                    modifier = Modifier.weight(1f),
                                )
                                VerticalDivider(color = colors.border)
                                val paneSignal = activeSignal ?: uiState.filteredSignals.firstOrNull() ?: uiState.activeSignals.firstOrNull()
                                if (paneSignal != null) {
                                    SignalDetailScreen(
                                        signal = paneSignal,
                                        riskProfile = uiState.riskProfile,
                                        usdRates = uiState.fxRates.usdRates,
                                        isBookmarked = uiState.bookmarkedIds.contains(paneSignal.id),
                                        showBackButton = false,
                                        onBack = {},
                                        onBookmarkToggle = { viewModel.toggleBookmark(paneSignal.id) },
                                        onOpenInCalculator = { viewModel.openSignalInCalculator(paneSignal) },
                                        onNotify = viewModel::notifyMessage,
                                        modifier = Modifier.width(420.dp),
                                    )
                                }
                            }
                        }

                        uiState.activeTab == MainTab.SIGNALS -> {
                            SignalsScreen(
                                uiState = uiState,
                                onSelectFilter = viewModel::selectFilter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSignalClick = viewModel::openSignalDetail,
                                onBookmarkToggle = viewModel::toggleBookmark,
                                onRefreshRates = { viewModel.refreshFxRates(silent = false) },
                                onOpenRiskSettings = { viewModel.selectTab(MainTab.RISK) },
                                modifier = Modifier.widthIn(max = 640.dp),
                            )
                        }

                        uiState.activeTab == MainTab.CALCULATOR -> {
                            CalculatorScreen(
                                uiState = uiState,
                                onPairSelected = viewModel::updateCalculatorPair,
                                onBalanceChange = viewModel::updateCalculatorBalance,
                                onRiskChange = viewModel::updateCalculatorRisk,
                                onModeChange = viewModel::updateCalculatorMode,
                                onStopLossPipsChange = viewModel::updateStopLossPips,
                                onTakeProfitPipsChange = viewModel::updateTakeProfitPips,
                                onEntryPriceChange = viewModel::updateEntryPrice,
                                onStopLossPriceChange = viewModel::updateStopLossPrice,
                                onTakeProfitPriceChange = viewModel::updateTakeProfitPrice,
                                onSaveCalculation = viewModel::saveCurrentCalculation,
                                onNotify = viewModel::notifyMessage,
                                modifier = Modifier.widthIn(max = 640.dp),
                            )
                        }

                        uiState.activeTab == MainTab.HISTORY -> {
                            HistoryScreen(
                                uiState = uiState,
                                onSelectSegment = viewModel::selectHistorySegment,
                                onSignalClick = { id ->
                                    viewModel.selectTab(MainTab.SIGNALS)
                                    viewModel.openSignalDetail(id)
                                },
                                onBookmarkToggle = viewModel::toggleBookmark,
                                onReloadCalculation = viewModel::loadCalculationIntoCalculator,
                                onDeleteCalculation = viewModel::deleteCalculation,
                                onClearCalculations = viewModel::clearCalculationLog,
                                onJumpToSignals = { viewModel.selectTab(MainTab.SIGNALS) },
                                onJumpToCalculator = { viewModel.selectTab(MainTab.CALCULATOR) },
                                modifier = Modifier.widthIn(max = 640.dp),
                            )
                        }

                        uiState.activeTab == MainTab.RISK -> {
                            RiskSettingsScreen(
                                uiState = uiState,
                                onSaveBalanceAndRisk = viewModel::updateQuickBalanceAndRisk,
                                onCurrencyChange = viewModel::updateAccountCurrency,
                                onLeverageChange = viewModel::updateLeverage,
                                onMaxDailyDrawdownChange = viewModel::updateMaxDailyDrawdown,
                                onThemeModeChange = viewModel::updateThemeMode,
                                onRefreshRates = { viewModel.refreshFxRates(silent = false) },
                                modifier = Modifier.widthIn(max = 640.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnNavDividerAndBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    val colors = LotWiseThemeTokens.colors
    androidx.compose.foundation.layout.Column {
        HorizontalDivider(color = colors.border, thickness = 1.dp)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            NavItems.forEach { item ->
                val selected = activeTab == item.tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(item.tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.tab.label,
                        )
                    },
                    label = {
                        Text(
                            text = item.tab.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.buy,
                        selectedTextColor = colors.buy,
                        indicatorColor = colors.buyContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase(Locale.US)}"),
                )
            }
        }
    }
}
