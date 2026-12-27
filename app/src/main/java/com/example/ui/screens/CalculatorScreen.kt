package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LotSizeEngine
import com.example.model.PairCatalog
import com.example.ui.components.DirectionPill
import com.example.ui.components.PairMonogramBadge
import com.example.ui.components.RiskRewardBarCanvas
import com.example.ui.components.TerminalHeroBackdrop
import com.example.ui.state.LotWiseUiState
import com.example.ui.state.StopLossInputMode
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    uiState: LotWiseUiState,
    onPairSelected: (String) -> Unit,
    onBalanceChange: (String) -> Unit,
    onRiskChange: (Double) -> Unit,
    onModeChange: (StopLossInputMode) -> Unit,
    onStopLossPipsChange: (String) -> Unit,
    onTakeProfitPipsChange: (String) -> Unit,
    onEntryPriceChange: (String) -> Unit,
    onStopLossPriceChange: (String) -> Unit,
    onTakeProfitPriceChange: (String) -> Unit,
    onSaveCalculation: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val calc = uiState.calculator
    val result = uiState.calculatorResult
    val pair = uiState.selectedCalculatorPair
    val currency = uiState.riskProfile.accountCurrency

    var showPairPicker by remember { mutableStateOf(false) }

    val riskGuardColor = when {
        calc.riskPercent > uiState.riskProfile.maxDailyDrawdownPercent -> colors.sell
        calc.riskPercent > 1.5 -> colors.caution
        else -> colors.buy
    }
    val riskGuardLabel = when {
        calc.riskPercent > uiState.riskProfile.maxDailyDrawdownPercent -> "OVER DAILY LIMIT"
        calc.riskPercent > 2.0 -> "AGGRESSIVE"
        calc.riskPercent > 1.5 -> "MODERATE"
        else -> "DISCIPLINED"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calculator_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "calc_header") {
            Column {
                Text(
                    text = "Lot Size Calculator",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Exact position sizing rounded down to protect your risk cap.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                )
            }
        }

        // Hero Output Card
        item(key = "calc_result_hero") {
            val heroAccent = if (result.isBelowMinimum) colors.caution else colors.buy
            TerminalHeroBackdrop(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (result.isBelowMinimum) "CALCULATED LOT SIZE" else "RECOMMENDED POSITION",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = heroAccent,
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = LotSizeEngine.formatDisplayLots(result),
                                    style = LotWiseMonoStyles.HeroFigure,
                                    color = if (result.isBelowMinimum) colors.caution else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag("calc_result_lots"),
                                )
                                Text(
                                    text = "Lots",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textTertiary,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                            Text(
                                text = if (result.isBelowMinimum) {
                                    "Exact: ${LotSizeEngine.formatLots3(result.calculatedLots3Dec)} lots (below 0.01 min)"
                                } else {
                                    "${result.standardLots} Std · ${result.miniLots} Mini · ${result.microLots} Micro (${LotSizeEngine.formatUnits(result.units)} units)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            result.direction?.let { DirectionPill(direction = it) }
                            val badgeColor = if (result.isBelowMinimum) colors.caution else riskGuardColor
                            val badgeLabel = if (result.isBelowMinimum) "BELOW MIN" else riskGuardLabel
                            Surface(
                                color = badgeColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Key Metrics Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HeroMetric(
                            label = if (result.isBelowMinimum) "MIN 0.01 RISK" else "RISK AMOUNT",
                            value = LotSizeEngine.formatMoney(
                                if (result.isBelowMinimum) result.minLotRiskAmount else result.actualRiskAmount,
                                currency,
                            ),
                            color = if (result.isBelowMinimum) colors.caution else colors.sell,
                        )
                        HeroMetric(
                            label = "PIP VALUE / LOT",
                            value = LotSizeEngine.formatMoney(result.pipValuePerStandardLot, currency),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        HeroMetric(
                            label = if (result.isBelowMinimum) "MIN 0.01 MARGIN" else "EST. MARGIN",
                            value = LotSizeEngine.formatMoney(result.estimatedMargin, currency),
                            color = colors.info,
                        )
                    }

                    // Risk / Reward Proportion Bar
                    if (result.rewardAmount != null && result.riskRewardRatio != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (result.isBelowMinimum) {
                                        "Min 0.01 SL ${LotSizeEngine.formatPips(result.stopLossPips)}p (-${LotSizeEngine.formatMoney(result.minLotRiskAmount, currency)})"
                                    } else {
                                        "Risk ${LotSizeEngine.formatPips(result.stopLossPips)}p (-${LotSizeEngine.formatMoney(result.actualRiskAmount, currency)})"
                                    },
                                    style = LotWiseMonoStyles.Micro,
                                    color = if (result.isBelowMinimum) colors.caution else colors.sell,
                                )
                                Text(
                                    text = LotSizeEngine.formatRR(result.riskRewardRatio),
                                    style = LotWiseMonoStyles.Micro.copy(fontWeight = FontWeight.Bold),
                                    color = colors.caution,
                                )
                                Text(
                                    text = "TP ${LotSizeEngine.formatPips(result.takeProfitPips ?: 0.0)}p (+${LotSizeEngine.formatMoney(result.rewardAmount, currency)})",
                                    style = LotWiseMonoStyles.Micro,
                                    color = colors.buy,
                                )
                            }
                            RiskRewardBarCanvas(
                                riskAmount = result.actualRiskAmount,
                                rewardAmount = result.rewardAmount,
                            )
                        }
                    }

                    if (result.isBelowMinimum) {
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
                                text = LotSizeEngine.formatBelowMinimumMessage(result, currency),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.caution,
                            )
                        }
                    } else if (result.exceedsDailyLimit) {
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
                                text = "Above your ${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(uiState.riskProfile.maxDailyDrawdownPercent)}% daily drawdown guard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.sell,
                            )
                        }
                    }
                }
            }
        }

        // Pair Picker Row
        item(key = "pair_selector") {
            Surface(
                onClick = { showPairPicker = true },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pair_selector_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PairMonogramBadge(pair = pair)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pair.symbol,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${pair.displayName} · Ref ${LotSizeEngine.formatPrice(pair, LotSizeEngine.spotRate(pair, uiState.fxRates.usdRates))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose currency pair",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Account Balance & Risk % Card
        item(key = "risk_inputs") {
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
                    OutlinedTextField(
                        value = calc.balanceInput,
                        onValueChange = onBalanceChange,
                        label = { Text("Account Balance (${currency.code})") },
                        prefix = { Text("${currency.symbol} ", style = LotWiseMonoStyles.PriceMedium) },
                        textStyle = LotWiseMonoStyles.PriceMedium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.buy,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_balance_input"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("1000" to "1k", "5000" to "5k", "10000" to "10k", "25000" to "25k", "50000" to "50k", "100000" to "100k").forEach { (raw, label) ->
                            val isSelected = calc.balanceInput == raw
                            FilterChip(
                                selected = isSelected,
                                onClick = { onBalanceChange(raw) },
                                label = { Text("${currency.symbol}$label", style = LotWiseMonoStyles.Micro) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.buyContainer,
                                    selectedLabelColor = colors.buy,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.buy.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Risk per Trade",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(calc.riskPercent)}%  (${LotSizeEngine.formatMoney(result.targetRiskAmount, currency)})",
                            style = LotWiseMonoStyles.PriceSmall,
                            color = riskGuardColor,
                        )
                    }

                    Slider(
                        value = calc.riskPercent.toFloat().coerceIn(0.25f, 5.0f),
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20.0
                            onRiskChange(snapped)
                        },
                        valueRange = 0.25f..5.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = riskGuardColor,
                            activeTrackColor = riskGuardColor,
                            inactiveTrackColor = colors.border,
                        ),
                        modifier = Modifier.testTag("calc_risk_slider"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0.5, 1.0, 1.5, 2.0, 3.0).forEach { pct ->
                            val selected = abs(calc.riskPercent - pct) < 0.01
                            FilterChip(
                                selected = selected,
                                onClick = { onRiskChange(pct) },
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
                }
            }
        }

        // Stop Loss Mode & Level Inputs Card
        item(key = "sl_tp_inputs") {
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
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        StopLossInputMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = calc.mode == mode,
                                onClick = { onModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = StopLossInputMode.entries.size,
                                ),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.buyContainer,
                                    activeContentColor = colors.buy,
                                    inactiveContainerColor = colors.cardElevated,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    activeBorderColor = colors.buy.copy(alpha = 0.5f),
                                    inactiveBorderColor = colors.border,
                                ),
                                modifier = Modifier.testTag("calc_mode_${mode.name.lowercase(Locale.US)}"),
                            ) {
                                Text(mode.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (calc.mode == StopLossInputMode.BY_PIPS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = calc.stopLossPipsInput,
                                onValueChange = onStopLossPipsChange,
                                label = { Text("Stop Loss (pips)") },
                                textStyle = LotWiseMonoStyles.PriceMedium.copy(color = colors.sell),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_sl_pips_input"),
                            )
                            OutlinedTextField(
                                value = calc.takeProfitPipsInput,
                                onValueChange = onTakeProfitPipsChange,
                                label = { Text("Take Profit (pips)") },
                                textStyle = LotWiseMonoStyles.PriceMedium.copy(color = colors.buy),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_tp_pips_input"),
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = calc.entryPriceInput,
                            onValueChange = onEntryPriceChange,
                            label = { Text("Entry Price (${pair.symbol})") },
                            textStyle = LotWiseMonoStyles.PriceMedium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calc_entry_price_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = calc.stopLossPriceInput,
                                onValueChange = onStopLossPriceChange,
                                label = { Text("Stop Loss Price") },
                                textStyle = LotWiseMonoStyles.PriceMedium.copy(color = colors.sell),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_sl_price_input"),
                            )
                            OutlinedTextField(
                                value = calc.takeProfitPriceInput,
                                onValueChange = onTakeProfitPriceChange,
                                label = { Text("Take Profit (opt)") },
                                textStyle = LotWiseMonoStyles.PriceMedium.copy(color = colors.buy),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_tp_price_input"),
                            )
                        }
                    }

                    Text(
                        text = "Tip: LotWise floors lot size to the nearest 0.01 micro-lot so actual risk stays at or below your target cap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            }
        }

        // Actions
        item(key = "calc_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val copyText = buildString {
                            appendLine("LotWise Sizing Plan — ${pair.symbol}")
                            if (result.isBelowMinimum) {
                                appendLine("Calculated Lots: ${LotSizeEngine.formatLots3(result.calculatedLots3Dec)} Lots")
                                appendLine(LotSizeEngine.formatBelowMinimumMessage(result, currency))
                            } else {
                                appendLine("Recommended Lots: ${LotSizeEngine.formatLots(result.recommendedLots)} (${LotSizeEngine.formatUnits(result.units)} units)")
                                appendLine("Risk: ${LotSizeEngine.formatMoney(result.actualRiskAmount, currency)} (${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(result.actualRiskPercent)}%)")
                            }
                            appendLine("Stop Loss: ${LotSizeEngine.formatPips(result.stopLossPips)} pips")
                            result.riskRewardRatio?.let { appendLine("R:R: ${LotSizeEngine.formatRR(it)}") }
                            appendLine("Est. Margin (1:${uiState.riskProfile.leverage}): ${LotSizeEngine.formatMoney(result.estimatedMargin, currency)}")
                        }
                        clipboard.setText(AnnotatedString(copyText))
                        onNotify("Sizing plan copied to clipboard")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("calc_copy_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_copy_plan))
                }
                Button(
                    onClick = onSaveCalculation,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buy,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("calc_save_button"),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save_calculation))
                }
            }
        }
    }

    if (showPairPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPairPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Select Instrument",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(420.dp),
                ) {
                    items(PairCatalog.all, key = { it.symbol }) { item ->
                        val isCurrent = item.symbol == calc.pairSymbol
                        val spot = LotSizeEngine.spotRate(item, uiState.fxRates.usdRates)
                        Surface(
                            color = if (isCurrent) colors.buyContainer else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isCurrent) colors.buy else colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPairSelected(item.symbol)
                                    showPairPicker = false
                                }
                                .testTag("pick_pair_${item.symbol}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PairMonogramBadge(pair = item)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.symbol,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) colors.buy else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${item.displayName} · ${item.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = LotSizeEngine.formatPrice(item, spot),
                                        style = LotWiseMonoStyles.PriceSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "pip ${LotSizeEngine.formatMoney(LotSizeEngine.pipValuePerStandardLot(item, currency, uiState.fxRates.usdRates), currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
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

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LotWiseThemeTokens.colors.textTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LotWiseMonoStyles.PriceMedium,
            color = color,
        )
    }
}
