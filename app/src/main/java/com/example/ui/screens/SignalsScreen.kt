package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.LotSizeEngine
import com.example.model.ForexSignal
import com.example.model.PairCatalog
import com.example.model.RiskProfile
import com.example.model.SignalDirection
import com.example.ui.components.DirectionPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MiniPriceLadder
import com.example.ui.components.PairMonogramBadge
import com.example.ui.components.SessionStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalHeroBackdrop
import com.example.ui.state.LotWiseUiState
import com.example.ui.state.SignalFilter
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun SignalsScreen(
    uiState: LotWiseUiState,
    onSelectFilter: (SignalFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onSignalClick: (String) -> Unit,
    onBookmarkToggle: (String) -> Unit,
    onRefreshRates: () -> Unit,
    onOpenRiskSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val sessionBanner = remember { LotSizeEngine.activeSessionBanner() }
    val signals = uiState.filteredSignals
    val riskAmount = uiState.riskProfile.accountBalance * (uiState.riskProfile.riskPercent / 100.0)

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("signals_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // Brand Hero Header
        item(key = "hero_header") {
            TerminalHeroBackdrop(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.buy,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        IconButton(
                            onClick = onRefreshRates,
                            modifier = Modifier.testTag("refresh_rates_button"),
                        ) {
                            if (uiState.isRefreshingRates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.buy,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh_rates),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SessionStatusPill(label = sessionBanner)
                        Surface(
                            color = colors.cautionContainer.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.caution.copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "MODEL SETUPS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.caution,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Active Sizing Context Strip (tappable -> Risk settings)
                    Surface(
                        onClick = onOpenRiskSettings,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("risk_summary_pill"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SIZING BASIS · ${uiState.fxRates.source.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${LotSizeEngine.formatMoney(uiState.riskProfile.accountBalance, uiState.riskProfile.accountCurrency)}  ·  ${
                                        DecimalFormat("0.##", DecimalFormatSymbols(Locale.US)).format(uiState.riskProfile.riskPercent)
                                    }% Risk (${LotSizeEngine.formatMoney(riskAmount, uiState.riskProfile.accountCurrency)})",
                                    style = LotWiseMonoStyles.PriceSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.buy,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Edit risk profile",
                                    tint = colors.buy,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live FX Reference Ticker Strip
        item(key = "ticker_strip") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(PairCatalog.tickerPairs, key = { it }) { symbol ->
                    val pair = PairCatalog.find(symbol)
                    val rate = LotSizeEngine.spotRate(pair, uiState.fxRates.usdRates)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.clickable { onSearchChange(symbol) },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = symbol,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textTertiary,
                            )
                            Text(
                                text = LotSizeEngine.formatPrice(pair, rate),
                                style = LotWiseMonoStyles.PriceSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Search Box
        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search pair (EUR/USD, GBP/JPY, Gold...)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search pairs",
                        tint = colors.textTertiary,
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.buy,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signals_search_input"),
            )
        }

        // Filter Chips
        item(key = "filter_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SignalFilter.entries, key = { it.name }) { filter ->
                    val selected = uiState.signalFilter == filter
                    val count = if (filter == SignalFilter.SAVED) uiState.bookmarkedIds.size else null
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = if (count != null && count > 0) "${filter.label} ($count)" else filter.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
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
                        modifier = Modifier.testTag("filter_${filter.name.lowercase(Locale.US)}"),
                    )
                }
            }
        }

        // Section Label
        item(key = "list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${signals.size} ${if (signals.size == 1) "Setup" else "Setups"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Lot sizes live-calculated",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }
        }

        if (signals.isEmpty()) {
            item(key = "empty_signals") {
                EmptyStateView(
                    title = if (uiState.signalFilter == SignalFilter.SAVED) "No saved signals yet" else "No matching setups",
                    subtitle = if (uiState.signalFilter == SignalFilter.SAVED) {
                        "Tap the bookmark icon on any setup to keep it handy for London or NY execution."
                    } else {
                        "Try clearing your pair search or switching back to the All filter."
                    },
                )
            }
        } else {
            items(signals, key = { it.id }) { signal ->
                SignalCard(
                    signal = signal,
                    riskProfile = uiState.riskProfile,
                    usdRates = uiState.fxRates.usdRates,
                    isBookmarked = uiState.bookmarkedIds.contains(signal.id),
                    isSelected = uiState.selectedSignalId == signal.id,
                    isLocked = !uiState.isSignalUnlocked(signal),
                    unlockHoursLeft = uiState.remainingUnlockHours(signal.id),
                    onClick = { onSignalClick(signal.id) },
                    onBookmarkToggle = { onBookmarkToggle(signal.id) },
                )
            }
        }

        // Short Risk Disclaimer Footer
        item(key = "disclaimer_footer") {
            Text(
                text = stringResource(R.string.disclaimer_short),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            )
        }
        }

        // Anchored AdMob Banner (strictly above bottom nav, never overlapping cards or buttons)
        com.example.ads.AdMobBannerSlot()
    }
}

@Composable
fun SignalCard(
    signal: ForexSignal,
    riskProfile: RiskProfile,
    usdRates: Map<String, Double>,
    isBookmarked: Boolean,
    isSelected: Boolean = false,
    isLocked: Boolean = false,
    unlockHoursLeft: Int = 0,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val pair = remember(signal.pairSymbol) { PairCatalog.find(signal.pairSymbol) }
    val calc = remember(signal, riskProfile, usdRates) {
        LotSizeEngine.calculateForSignal(signal, riskProfile, usdRates)
    }
    val tp1Pips = remember(signal) { LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.takeProfit1) }
    val accentColor = if (signal.direction == SignalDirection.BUY) colors.buy else colors.sell

    Surface(
        onClick = onClick,
        color = if (isSelected) colors.cardElevated else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) colors.buy else colors.border,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("signal_card_${signal.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Pair, Direction, Bookmark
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
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        DirectionPill(direction = signal.direction)
                        if (isLocked) {
                            Surface(
                                color = colors.cautionContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, colors.caution.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = colors.caution,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = colors.caution,
                                    )
                                }
                            }
                        } else if (signal.isLockedForFree && unlockHoursLeft > 0) {
                            Surface(
                                color = colors.buyContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = "Unlocked",
                                        tint = colors.buy,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "${unlockHoursLeft}h",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = colors.buy,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(status = signal.status)
                        Text(
                            text = "${signal.timeframe.label} · Grade ${signal.grade.label} · ${signal.publishedLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onBookmarkToggle,
                    modifier = Modifier.testTag("bookmark_${signal.id}"),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark signal",
                        tint = if (isBookmarked) colors.caution else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isLocked) {
                Surface(
                    color = colors.cautionContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.caution.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked signal",
                                tint = colors.caution,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Entry, SL, TP & Lot Size Locked",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.caution,
                                )
                                Text(
                                    text = "Tap to watch a short ad (24h unlock) or Go Premium",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "Unlock",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.caution,
                        )
                    }
                }
            } else {
                // Levels Row: Entry / SL / TP1 / TP2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LevelColumn(
                        label = "ENTRY",
                        value = LotSizeEngine.formatPrice(pair, signal.entryPrice),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        sub = signal.sessionTag,
                    )
                    LevelColumn(
                        label = "STOP LOSS",
                        value = LotSizeEngine.formatPrice(pair, signal.stopLoss),
                        valueColor = colors.sell,
                        sub = "-${LotSizeEngine.formatPips(calc.stopLossPips)} pips",
                    )
                    LevelColumn(
                        label = "TP1",
                        value = LotSizeEngine.formatPrice(pair, signal.takeProfit1),
                        valueColor = colors.buy,
                        sub = "+${LotSizeEngine.formatPips(tp1Pips)} pips",
                    )
                    LevelColumn(
                        label = "R:R (TP2)",
                        value = calc.riskRewardRatio?.let { LotSizeEngine.formatRR(it) } ?: "—",
                        valueColor = colors.caution,
                        sub = "Score ${signal.grade.score}%",
                        alignment = Alignment.End,
                    )
                }

                // Mini Price Ladder Visual Bar
                MiniPriceLadder(signal = signal)

                // Signature LotWise Highlight Strip: Right Lot Size!
                val stripAccent = if (calc.isBelowMinimum) colors.caution else accentColor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(stripAccent.copy(alpha = if (calc.isBelowMinimum) 0.14f else 0.10f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(stripAccent),
                        )
                        Column {
                            Text(
                                text = if (calc.isBelowMinimum) "CALCULATED LOT SIZE" else "RECOMMENDED LOT SIZE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = stripAccent,
                            )
                            Text(
                                text = if (calc.isBelowMinimum) {
                                    LotSizeEngine.formatBelowMinimumMessage(calc, riskProfile.accountCurrency)
                                } else {
                                    "Risk ${LotSizeEngine.formatMoney(calc.actualRiskAmount, riskProfile.accountCurrency)} · ${LotSizeEngine.formatUnits(calc.units)} units"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (calc.isBelowMinimum) FontWeight.Medium else FontWeight.Normal,
                                ),
                                color = if (calc.isBelowMinimum) colors.caution else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${LotSizeEngine.formatDisplayLots(calc)} Lots",
                        style = LotWiseMonoStyles.PriceLarge,
                        color = stripAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    sub: String,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    val colors = LotWiseThemeTokens.colors
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = colors.textTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LotWiseMonoStyles.PriceSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}
