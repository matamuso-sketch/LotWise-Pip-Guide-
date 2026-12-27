package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.CalculationLogItem
import com.example.model.ForexSignal
import com.example.model.HistoryOutcome
import com.example.model.PairCatalog
import com.example.ui.components.DirectionPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.EquityCurveCanvas
import com.example.ui.components.PairMonogramBadge
import com.example.ui.state.HistoryOutcomeFilter
import com.example.ui.state.HistorySegment
import com.example.ui.state.LotWiseUiState
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: LotWiseUiState,
    onSelectSegment: (HistorySegment) -> Unit,
    onSelectOutcomeFilter: (HistoryOutcomeFilter) -> Unit,
    onSelectPairFilter: (String) -> Unit,
    onSignalClick: (String) -> Unit,
    onBookmarkToggle: (String) -> Unit,
    onReloadCalculation: (CalculationLogItem) -> Unit,
    onDeleteCalculation: (Long) -> Unit,
    onClearCalculations: () -> Unit,
    onJumpToSignals: () -> Unit,
    onJumpToCalculator: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "history_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Signal History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Transparent log calculated directly from recorded signal outcomes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                )
            }
        }

        item(key = "history_segments") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                HistorySegment.entries.forEachIndexed { index, segment ->
                    val label = when (segment) {
                        HistorySegment.PERFORMANCE -> "History"
                        HistorySegment.SAVED -> "Saved (${uiState.savedSignals.size})"
                        HistorySegment.CALC_LOG -> "Log (${uiState.calculationLog.size})"
                    }
                    SegmentedButton(
                        selected = uiState.historySegment == segment,
                        onClick = { onSelectSegment(segment) },
                        shape = SegmentedButtonDefaults.itemShape(index, HistorySegment.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.buyContainer,
                            activeContentColor = colors.buy,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = colors.buy.copy(alpha = 0.5f),
                            inactiveBorderColor = colors.border,
                        ),
                        modifier = Modifier.testTag("history_seg_${segment.name.lowercase(Locale.US)}"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }

        when (uiState.historySegment) {
            HistorySegment.PERFORMANCE -> {
                val summary = uiState.historySummary
                val filteredHistory = uiState.filteredHistorySignals
                val closedForCurve = uiState.allHistorySignals.filter {
                    it.historyOutcome == HistoryOutcome.WIN || it.historyOutcome == HistoryOutcome.LOSS
                }
                val equityPoints = buildList {
                    add(0.0)
                    var running = 0.0
                    closedForCurve.reversed().forEach { sig ->
                        running += sig.outcomeRR ?: 0.0
                        add(running)
                    }
                }

                // Real Summary Stats calculated strictly from actual history data
                item(key = "perf_stats_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTile(
                                label = "TOTAL SIGNALS",
                                value = "${summary.totalSignals}",
                                subtitle = "${summary.wins}W · ${summary.losses}L · ${summary.openCount} Open · ${summary.cancelledCount} Canc.",
                                accent = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "WIN RATE",
                                value = "${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(summary.winRatePercent)}%",
                                subtitle = "${summary.wins} of ${summary.wins + summary.losses} decided",
                                accent = if (summary.winRatePercent >= 50.0) colors.buy else colors.sell,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTile(
                                label = "TOTAL PIPS",
                                value = "${if (summary.totalPips >= 0) "+" else ""}${LotSizeEngine.formatPips(summary.totalPips)}",
                                subtitle = "Closed WIN/LOSS only",
                                accent = if (summary.totalPips >= 0) colors.buy else colors.sell,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "LAST 30 DAYS",
                                value = "${summary.last30DaysCount} signals",
                                subtitle = "${if (summary.last30DaysPips >= 0) "+" else ""}${LotSizeEngine.formatPips(summary.last30DaysPips)} pips net",
                                accent = colors.info,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (equityPoints.size >= 2) {
                    item(key = "equity_curve") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "CUMULATIVE R-MULTIPLE CURVE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textTertiary,
                                    )
                                    Text(
                                        text = "Decided outcomes only",
                                        style = LotWiseMonoStyles.Micro,
                                        color = colors.buy,
                                    )
                                }
                                EquityCurveCanvas(cumulativeR = equityPoints)
                            }
                        }
                    }
                }

                // Outcome Filter Chips: All, Wins, Losses, Open, Cancelled
                item(key = "outcome_filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HistoryOutcomeFilter.entries, key = { it.name }) { filter ->
                            val selected = uiState.historyOutcomeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectOutcomeFilter(filter) },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.buyContainer,
                                    selectedLabelColor = colors.buy,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.buy.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.testTag("history_outcome_${filter.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }

                // Pair Filter Chips
                item(key = "pair_filters") {
                    val pairOptions = remember(uiState.historyAvailablePairs) {
                        listOf("ALL") + uiState.historyAvailablePairs
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pairOptions, key = { it }) { pairOpt ->
                            val selected = uiState.historyPairFilter == pairOpt
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPairFilter(pairOpt) },
                                label = {
                                    Text(
                                        text = if (pairOpt == "ALL") "All Pairs" else pairOpt,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.infoContainer,
                                    selectedLabelColor = colors.info,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.info.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.testTag("history_pair_${pairOpt.replace("/", "_")}"),
                            )
                        }
                    }
                }

                if (filteredHistory.isEmpty()) {
                    item(key = "history_empty_filtered") {
                        EmptyStateView(
                            title = "No signals match filter",
                            subtitle = "Try selecting All outcomes or All Pairs to see the full signal log.",
                        )
                    }
                } else {
                    items(filteredHistory, key = { it.id }) { sig ->
                        val isLocked = !uiState.isSignalUnlocked(sig)
                        HistoryProofCard(
                            signal = sig,
                            isLocked = isLocked,
                            onClick = { onSignalClick(sig.id) },
                        )
                    }
                }

                item(key = "history_disclaimer") {
                    Text(
                        text = "Past signals do not guarantee future results. History summary is computed directly from the recorded signals listed above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
            }

            HistorySegment.SAVED -> {
                if (uiState.savedSignals.isEmpty()) {
                    item(key = "saved_empty") {
                        EmptyStateView(
                            title = "No saved signals",
                            subtitle = "Bookmark active or pending setups from the Signals tab to build your session watchlist.",
                            action = {
                                Button(
                                    onClick = onJumpToSignals,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.buy,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Browse Signals")
                                }
                            },
                        )
                    }
                } else {
                    items(uiState.savedSignals, key = { it.id }) { signal ->
                        SignalCard(
                            signal = signal,
                            riskProfile = uiState.riskProfile,
                            usdRates = uiState.fxRates.usdRates,
                            isBookmarked = true,
                            isLocked = !uiState.isSignalUnlocked(signal),
                            unlockHoursLeft = uiState.remainingUnlockHours(signal.id),
                            onClick = { onSignalClick(signal.id) },
                            onBookmarkToggle = { onBookmarkToggle(signal.id) },
                        )
                    }
                }
            }

            HistorySegment.CALC_LOG -> {
                if (uiState.calculationLog.isEmpty()) {
                    item(key = "log_empty") {
                        EmptyStateView(
                            title = "Your Calc Log is empty",
                            subtitle = "Save any lot size plan from the Calculator to compare setups or reload it in one tap.",
                            action = {
                                Button(
                                    onClick = onJumpToCalculator,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.buy,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Calculator")
                                }
                            },
                        )
                    }
                } else {
                    item(key = "log_clear_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent Sizing Runs",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            TextButton(onClick = onClearCalculations) {
                                Text("Clear All", color = colors.sell)
                            }
                        }
                    }
                    items(uiState.calculationLog, key = { it.id }) { item ->
                        CalcLogCard(
                            item = item,
                            onReload = { onReloadCalculation(item) },
                            onDelete = { onDeleteCalculation(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryProofCard(
    signal: ForexSignal,
    isLocked: Boolean,
    onClick: () -> Unit,
) {
    val colors = LotWiseThemeTokens.colors
    val pair = remember(signal.pairSymbol) { PairCatalog.find(signal.pairSymbol) }
    val outcome = signal.historyOutcome
    val (outcomeTint, outcomeBg) = when (outcome) {
        HistoryOutcome.WIN -> colors.buy to colors.buyContainer
        HistoryOutcome.LOSS -> colors.sell to colors.sellContainer
        HistoryOutcome.OPEN -> colors.info to colors.infoContainer
        HistoryOutcome.CANCELLED -> colors.textTertiary to colors.cardElevated
    }
    val pips = signal.outcomePips
    val pipsText = when (outcome) {
        HistoryOutcome.WIN -> if (pips != null) "+${LotSizeEngine.formatPips(pips)} pips" else "WIN"
        HistoryOutcome.LOSS -> if (pips != null) "${LotSizeEngine.formatPips(pips)} pips" else "LOSS"
        HistoryOutcome.OPEN -> if (pips != null && pips != 0.0) "+${LotSizeEngine.formatPips(pips)}p (running)" else "Active"
        HistoryOutcome.CANCELLED -> "0.0 pips"
    }

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${signal.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Row: Date/Time + Pair + BUY/SELL + Result Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PairMonogramBadge(pair = pair)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = signal.pairSymbol,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        DirectionPill(direction = signal.direction)
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked signal",
                                tint = colors.caution,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = signal.timestampLabel.ifBlank { signal.closedDateLabel ?: signal.publishedLabel },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        color = outcomeBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, outcomeTint.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = outcome.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = outcomeTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = pipsText,
                        style = LotWiseMonoStyles.Micro.copy(fontWeight = FontWeight.SemiBold),
                        color = outcomeTint,
                    )
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

            // Entry / SL / TP Levels Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HistoryLevel(
                    label = "ENTRY",
                    value = if (isLocked) "Locked" else LotSizeEngine.formatPrice(pair, signal.entryPrice),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HistoryLevel(
                    label = "STOP LOSS",
                    value = if (isLocked) "Locked" else LotSizeEngine.formatPrice(pair, signal.stopLoss),
                    color = colors.sell,
                )
                HistoryLevel(
                    label = "TP2 TARGET",
                    value = if (isLocked) "Locked" else LotSizeEngine.formatPrice(pair, signal.takeProfit2),
                    color = colors.buy,
                    alignment = Alignment.End,
                )
            }
        }
    }
}

@Composable
private fun HistoryLevel(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = LotWiseThemeTokens.colors.textTertiary,
        )
        Text(
            text = value,
            style = LotWiseMonoStyles.PriceSmall,
            color = color,
        )
    }
}

@Composable
private fun CalcLogCard(
    item: CalculationLogItem,
    onReload: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LotWiseThemeTokens.colors
    val pair = remember(item.pairSymbol) { PairCatalog.find(item.pairSymbol) }
    val currency = remember(item.accountCurrency) {
        AccountCurrency.entries.firstOrNull { it.code == item.accountCurrency } ?: AccountCurrency.USD
    }
    val dateLabel = remember(item.createdAtMillis) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(item.createdAtMillis))
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PairMonogramBadge(pair = pair)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.pairSymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val isBelowMin = item.recommendedLots > 0.0 && item.recommendedLots < 0.01
                    Text(
                        text = "${LotSizeEngine.formatDisplayLots(item.recommendedLots)} Lots",
                        style = LotWiseMonoStyles.PriceSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isBelowMin) colors.caution else colors.buy,
                    )
                }
                Text(
                    text = if (item.recommendedLots > 0.0 && item.recommendedLots < 0.01) {
                        "Below Minimum - Min 0.01 risks ${LotSizeEngine.formatMoney(item.riskAmount, currency)}"
                    } else {
                        "Risk ${LotSizeEngine.formatMoney(item.riskAmount, currency)} (${DecimalFormat("0.##", DecimalFormatSymbols(Locale.US)).format(item.riskPercent)}%) · SL ${LotSizeEngine.formatPips(item.stopLossPips)}p"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.recommendedLots > 0.0 && item.recommendedLots < 0.01) colors.caution else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = dateLabel + (item.riskRewardRatio?.let { " · R:R ${LotSizeEngine.formatRR(it)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }
            IconButton(onClick = onReload) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Reload into calculator",
                    tint = colors.info,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete log entry",
                    tint = colors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
            Text(
                text = value,
                style = LotWiseMonoStyles.PriceLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
