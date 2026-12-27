package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LotSizeEngine
import com.example.model.ForexSignal
import com.example.model.PairCatalog
import com.example.model.RiskProfile
import com.example.model.SignalDirection
import com.example.ui.components.DirectionPill
import com.example.ui.components.PairMonogramBadge
import com.example.ui.components.RiskRewardBarCanvas
import com.example.ui.components.SignalChartCanvas
import com.example.ui.components.StatusPill
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.floor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignalDetailScreen(
    signal: ForexSignal,
    riskProfile: RiskProfile,
    usdRates: Map<String, Double>,
    isBookmarked: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onOpenInCalculator: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val colors = LotWiseThemeTokens.colors
    val clipboardManager = LocalClipboardManager.current
    val pair = remember(signal.pairSymbol) { PairCatalog.find(signal.pairSymbol) }
    var testRiskPercent by remember(signal.id, riskProfile.riskPercent) {
        mutableDoubleStateOf(riskProfile.riskPercent)
    }

    val calc = remember(signal, riskProfile, usdRates, testRiskPercent) {
        LotSizeEngine.calculateForSignal(signal, riskProfile, usdRates, overrideRiskPercent = testRiskPercent)
    }
    val liveSpot = remember(pair, usdRates) { LotSizeEngine.spotRate(pair, usdRates) }
    val distancePips = remember(liveSpot, signal.entryPrice, pair) {
        LotSizeEngine.calculatePips(pair, liveSpot, signal.entryPrice)
    }

    val tp1Pips = LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.takeProfit1)
    val tp2Pips = LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.takeProfit2)
    val tp3Pips = LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.takeProfit3)

    val tp1Lots = floor(calc.recommendedLots * 0.50 * 100.0) / 100.0
    val tp2Lots = floor(calc.recommendedLots * 0.30 * 100.0) / 100.0
    val tp3Lots = (calc.recommendedLots - tp1Lots - tp2Lots).coerceAtLeast(0.0)

    val isBuy = signal.direction == SignalDirection.BUY
    val accent = if (isBuy) colors.buy else colors.sell

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("signal_detail_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Header Bar
        item(key = "detail_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to signals",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                PairMonogramBadge(pair = pair)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = signal.pairSymbol,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        DirectionPill(direction = signal.direction)
                    }
                    Text(
                        text = "${pair.displayName} · ${signal.timeframe.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
                IconButton(
                    onClick = onBookmarkToggle,
                    modifier = Modifier.testTag("detail_bookmark_button"),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Save signal",
                        tint = if (isBookmarked) colors.caution else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Status + Live Spot Context Row
        item(key = "spot_context") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(status = signal.status)
                    Surface(
                        color = colors.cardElevated,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "Grade ${signal.grade.label} · ${signal.grade.score}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.caution,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = "Ref ${LotSizeEngine.formatPrice(pair, liveSpot)} (${LotSizeEngine.formatPips(distancePips)}p)",
                    style = LotWiseMonoStyles.Micro,
                    color = colors.textTertiary,
                )
            }
        }

        // Visual Candlestick + Price Ladder Chart
        item(key = "price_chart") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TRADE STRUCTURE LADDER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textTertiary,
                        )
                        Text(
                            text = "Illustrative candle projection",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SignalChartCanvas(signal = signal, pair = pair)
                }
            }
        }

        // Personalized Right Lot Size Card
        item(key = "lot_size_card") {
            val lotAccent = if (calc.isBelowMinimum) colors.caution else accent
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, lotAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (calc.isBelowMinimum) "CALCULATED LOT SIZE" else "YOUR LOT SIZE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = lotAccent,
                            )
                            Text(
                                text = "${LotSizeEngine.formatDisplayLots(calc)} Lots",
                                style = LotWiseMonoStyles.HeroFigure,
                                color = if (calc.isBelowMinimum) colors.caution else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (calc.isBelowMinimum) {
                                    "Exact: ${LotSizeEngine.formatLots3(calc.calculatedLots3Dec)} lots (below 0.01 min)"
                                } else {
                                    "${calc.standardLots} Std · ${calc.miniLots} Mini · ${calc.microLots} Micro (${LotSizeEngine.formatUnits(calc.units)} units)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = lotAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = if (calc.isBelowMinimum) "MIN 0.01 RISK" else "ACTUAL RISK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lotAccent,
                                )
                                Text(
                                    text = LotSizeEngine.formatMoney(
                                        if (calc.isBelowMinimum) calc.minLotRiskAmount else calc.actualRiskAmount,
                                        riskProfile.accountCurrency,
                                    ),
                                    style = LotWiseMonoStyles.PriceMedium,
                                    color = lotAccent,
                                )
                                Text(
                                    text = if (calc.isBelowMinimum) {
                                        "${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(calc.minLotRiskPercent)}% of acct"
                                    } else {
                                        "${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(calc.actualRiskPercent)}% of acct"
                                    },
                                    style = LotWiseMonoStyles.Micro,
                                    color = colors.textTertiary,
                                )
                            }
                        }
                    }

                    if (calc.isBelowMinimum) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.cautionContainer)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Below minimum lot warning",
                                tint = colors.caution,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = LotSizeEngine.formatBelowMinimumMessage(calc, riskProfile.accountCurrency),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.caution,
                            )
                        }
                    } else if (calc.exceedsDailyLimit) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.sellContainer)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Risk warning",
                                tint = colors.sell,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Exceeds your ${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(riskProfile.maxDailyDrawdownPercent)}% daily drawdown cap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.sell,
                            )
                        }
                    }

                    // Quick Risk % Tester
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Test Risk:",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary,
                        )
                        listOf(0.5, 1.0, 1.5, 2.0).forEach { pct ->
                            val selected = kotlin.math.abs(testRiskPercent - pct) < 0.01
                            FilterChip(
                                selected = selected,
                                onClick = { testRiskPercent = pct },
                                label = {
                                    Text(
                                        text = "${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(pct)}%",
                                        style = LotWiseMonoStyles.Micro.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.buyContainer,
                                    selectedLabelColor = colors.buy,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.buy.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }

                    // Risk/Reward Ratio visual bar
                    calc.rewardAmount?.let { reward ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (calc.isBelowMinimum) {
                                        "Min 0.01 SL -${LotSizeEngine.formatMoney(calc.minLotRiskAmount, riskProfile.accountCurrency)}"
                                    } else {
                                        "SL -${LotSizeEngine.formatMoney(calc.actualRiskAmount, riskProfile.accountCurrency)}"
                                    },
                                    style = LotWiseMonoStyles.Micro,
                                    color = if (calc.isBelowMinimum) colors.caution else colors.sell,
                                )
                                Text(
                                    text = "R:R ${calc.riskRewardRatio?.let { LotSizeEngine.formatRR(it) } ?: "—"}",
                                    style = LotWiseMonoStyles.Micro.copy(fontWeight = FontWeight.Bold),
                                    color = colors.caution,
                                )
                                Text(
                                    text = "TP2 +${LotSizeEngine.formatMoney(reward, riskProfile.accountCurrency)}",
                                    style = LotWiseMonoStyles.Micro,
                                    color = colors.buy,
                                )
                            }
                            RiskRewardBarCanvas(riskAmount = calc.actualRiskAmount, rewardAmount = reward)
                        }
                    }

                    // Quick metrics strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DetailMetric("PIP VALUE / LOT", LotSizeEngine.formatMoney(calc.pipValuePerStandardLot, riskProfile.accountCurrency))
                        DetailMetric("EST. MARGIN", LotSizeEngine.formatMoney(calc.estimatedMargin, riskProfile.accountCurrency))
                        DetailMetric("LEVERAGE", "1:${riskProfile.leverage}")
                    }
                }
            }
        }

        // Split-Exit Order Levels Table
        item(key = "order_levels") {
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
                    Text(
                        text = "EXECUTION & SPLIT-EXIT PLAN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    OrderLevelRow(
                        label = "Entry Zone",
                        price = LotSizeEngine.formatPrice(pair, signal.entryPrice),
                        meta = "${signal.sessionTag} · ${signal.timeframe.label}",
                        lotSplit = if (calc.isBelowMinimum) "Calc ${LotSizeEngine.formatLots3(calc.calculatedLots3Dec)} lots" else "${LotSizeEngine.formatLots(calc.recommendedLots)} lots",
                        accentColor = colors.info,
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                    OrderLevelRow(
                        label = "Stop Loss",
                        price = LotSizeEngine.formatPrice(pair, signal.stopLoss),
                        meta = "-${LotSizeEngine.formatPips(calc.stopLossPips)} pips",
                        lotSplit = if (calc.isBelowMinimum) {
                            "Min 0.01: -${LotSizeEngine.formatMoney(calc.minLotRiskAmount, riskProfile.accountCurrency)}"
                        } else {
                            "-${LotSizeEngine.formatMoney(calc.actualRiskAmount, riskProfile.accountCurrency)}"
                        },
                        accentColor = colors.sell,
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                    OrderLevelRow(
                        label = "Take Profit 1 (50%)",
                        price = LotSizeEngine.formatPrice(pair, signal.takeProfit1),
                        meta = "+${LotSizeEngine.formatPips(tp1Pips)} pips · 1:${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(tp1Pips / calc.stopLossPips)}",
                        lotSplit = if (calc.isBelowMinimum) {
                            "Min 0.01: +${LotSizeEngine.formatMoney(tp1Pips * calc.pipValuePerStandardLot * 0.01, riskProfile.accountCurrency)}"
                        } else {
                            "${LotSizeEngine.formatLots(tp1Lots)} lots"
                        },
                        accentColor = colors.buy,
                    )
                    OrderLevelRow(
                        label = "Take Profit 2 (30%)",
                        price = LotSizeEngine.formatPrice(pair, signal.takeProfit2),
                        meta = "+${LotSizeEngine.formatPips(tp2Pips)} pips · 1:${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(tp2Pips / calc.stopLossPips)}",
                        lotSplit = if (calc.isBelowMinimum) {
                            "Min 0.01: +${LotSizeEngine.formatMoney(tp2Pips * calc.pipValuePerStandardLot * 0.01, riskProfile.accountCurrency)}"
                        } else {
                            "${LotSizeEngine.formatLots(tp2Lots)} lots"
                        },
                        accentColor = colors.buy,
                    )
                    OrderLevelRow(
                        label = "Take Profit 3 (20%)",
                        price = LotSizeEngine.formatPrice(pair, signal.takeProfit3),
                        meta = "+${LotSizeEngine.formatPips(tp3Pips)} pips · 1:${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(tp3Pips / calc.stopLossPips)}",
                        lotSplit = if (calc.isBelowMinimum) {
                            "Min 0.01: +${LotSizeEngine.formatMoney(tp3Pips * calc.pipValuePerStandardLot * 0.01, riskProfile.accountCurrency)}"
                        } else {
                            "${LotSizeEngine.formatLots(tp3Lots)} lots"
                        },
                        accentColor = colors.buy,
                    )
                }
            }
        }

        // Confluence & Trade Thesis
        item(key = "confluence_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "CONFLUENCE & ANALYST THESIS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        signal.confluences.forEach { tag ->
                            Surface(
                                color = colors.cardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.buy,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = signal.analystNote,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Action Buttons
        item(key = "detail_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val text = LotSizeEngine.formatTradePlanText(signal, calc, riskProfile.accountCurrency)
                        clipboardManager.setText(AnnotatedString(text))
                        onNotify("Trade plan copied to clipboard")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("copy_plan_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_copy_plan))
                }

                Button(
                    onClick = onOpenInCalculator,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buy,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("open_in_calculator_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_open_calculator),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LotWiseThemeTokens.colors.textTertiary,
        )
        Text(
            text = value,
            style = LotWiseMonoStyles.PriceSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun OrderLevelRow(
    label: String,
    price: String,
    meta: String,
    lotSplit: String,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = LotWiseThemeTokens.colors.textTertiary,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = price,
                style = LotWiseMonoStyles.PriceMedium,
                color = accentColor,
            )
            Text(
                text = lotSplit,
                style = LotWiseMonoStyles.Micro,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
