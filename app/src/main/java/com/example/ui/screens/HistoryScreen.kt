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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.CalculationLogItem
import com.example.model.ForexSignal
import com.example.model.PairCatalog
import com.example.ui.components.DirectionPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.EquityCurveCanvas
import com.example.ui.components.PairMonogramBadge
import com.example.ui.components.StatusPill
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
                    text = "History & Stats",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Bookmarked setups, saved sizing runs, and illustrative closed results.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                )
            }
        }

        item(key = "history_segments") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                HistorySegment.entries.forEachIndexed { index, segment ->
                    val label = when (segment) {
                        HistorySegment.SAVED -> "Saved (${uiState.savedSignals.size})"
                        HistorySegment.CALC_LOG -> "Log (${uiState.calculationLog.size})"
                        HistorySegment.PERFORMANCE -> "Stats"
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

            HistorySegment.PERFORMANCE -> {
                val closed = uiState.closedSignals
                val winners = closed.count { (it.outcomeRR ?: 0.0) > 0.0 }
                val winRate = if (closed.isNotEmpty()) (winners.toDouble() / closed.size) * 100.0 else 0.0
                val totalR = closed.sumOf { it.outcomeRR ?: 0.0 }
                val totalPips = closed.sumOf { it.outcomePips ?: 0.0 }
                val avgWinR = closed.filter { (it.outcomeRR ?: 0.0) > 0 }.mapNotNull { it.outcomeRR }.average().let { if (it.isNaN()) 0.0 else it }

                val equityPoints = buildList {
                    add(0.0)
                    var running = 0.0
                    closed.reversed().forEach { sig ->
                        running += sig.outcomeRR ?: 0.0
                        add(running)
                    }
                }

                item(key = "perf_stats_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTile("WIN RATE", "${winRate.toInt()}%", "$winners / ${closed.size} setups", colors.buy, Modifier.weight(1f))
                            StatTile(
                                "NET RETURN",
                                "${if (totalR >= 0) "+" else ""}${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(totalR)}R",
                                "Illustrative model",
                                if (totalR >= 0) colors.buy else colors.sell,
                                Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTile(
                                "TOTAL PIPS",
                                "${if (totalPips >= 0) "+" else ""}${LotSizeEngine.formatPips(totalPips)}",
                                "Across ${closed.size} closed",
                                colors.info,
                                Modifier.weight(1f),
                            )
                            StatTile(
                                "AVG WINNER",
                                LotSizeEngine.formatRR(avgWinR),
                                "Strict -1R stop cap",
                                colors.caution,
                                Modifier.weight(1f),
                            )
                        }
                    }
                }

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
                                    text = "1R = ${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(uiState.riskProfile.riskPercent)}%",
                                    style = LotWiseMonoStyles.Micro,
                                    color = colors.buy,
                                )
                            }
                            EquityCurveCanvas(cumulativeR = equityPoints)
                        }
                    }
                }

                item(key = "closed_header") {
                    Text(
                        text = "Closed Model Setups",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(closed, key = { it.id }) { sig ->
                    ClosedSignalRow(sig = sig, onClick = { onSignalClick(sig.id) })
                }
            }
        }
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
                        "Below Minimum · Min 0.01 risks ${LotSizeEngine.formatMoney(item.riskAmount, currency)}"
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

@Composable
private fun ClosedSignalRow(
    sig: ForexSignal,
    onClick: () -> Unit,
) {
    val colors = LotWiseThemeTokens.colors
    val pair = remember(sig.pairSymbol) { PairCatalog.find(sig.pairSymbol) }
    val rr = sig.outcomeRR ?: 0.0
    val pips = sig.outcomePips ?: 0.0
    val isWin = rr > 0
    val outcomeColor = if (isWin) colors.buy else colors.sell

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = sig.pairSymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    DirectionPill(direction = sig.direction)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(status = sig.status)
                    Text(
                        text = sig.closedDateLabel ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isWin) "+" else ""}${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(rr)}R",
                    style = LotWiseMonoStyles.PriceMedium,
                    color = outcomeColor,
                )
                Text(
                    text = "${if (pips >= 0) "+" else ""}${LotSizeEngine.formatPips(pips)} pips",
                    style = LotWiseMonoStyles.Micro,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
