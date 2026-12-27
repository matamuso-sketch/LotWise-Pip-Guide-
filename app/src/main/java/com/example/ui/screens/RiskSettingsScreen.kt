package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.ThemeMode
import com.example.ui.state.LotWiseUiState
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiskSettingsScreen(
    uiState: LotWiseUiState,
    onSaveBalanceAndRisk: (Double, Double) -> Unit,
    onCurrencyChange: (AccountCurrency) -> Unit,
    onLeverageChange: (Int) -> Unit,
    onMaxDailyDrawdownChange: (Double) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRefreshRates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val profile = uiState.riskProfile
    var balanceDraft by remember(profile.accountBalance) {
        mutableStateOf(DecimalFormat("0.##", DecimalFormatSymbols(Locale.US)).format(profile.accountBalance))
    }
    var riskDraft by remember(profile.riskPercent) {
        mutableDoubleStateOf(profile.riskPercent)
    }

    val riskDollars = (balanceDraft.toDoubleOrNull() ?: profile.accountBalance) * (riskDraft / 100.0)
    val sessions = remember { LotSizeEngine.currentMarketSessions() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("risk_settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "risk_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Risk Profile",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Every signal card and lot calculation updates instantly from these defaults.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                )
            }
        }

        // Account & Default Risk Card
        item(key = "account_card") {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.buy,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "ACCOUNT SIZING DEFAULTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.buy,
                        )
                    }

                    OutlinedTextField(
                        value = balanceDraft,
                        onValueChange = { raw -> balanceDraft = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text("Account Balance (${profile.accountCurrency.code})") },
                        prefix = { Text("${profile.accountCurrency.symbol} ", style = LotWiseMonoStyles.PriceMedium) },
                        textStyle = LotWiseMonoStyles.PriceMedium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("risk_balance_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Default Risk / Trade",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(riskDraft)}% (${LotSizeEngine.formatMoney(riskDollars, profile.accountCurrency)})",
                            style = LotWiseMonoStyles.PriceSmall,
                            color = if (riskDraft > profile.maxDailyDrawdownPercent) colors.sell else colors.buy,
                        )
                    }

                    Slider(
                        value = riskDraft.toFloat().coerceIn(0.25f, 5.0f),
                        onValueChange = { raw -> riskDraft = (raw * 20f).roundToInt() / 20.0 },
                        valueRange = 0.25f..5.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.buy,
                            activeTrackColor = colors.buy,
                            inactiveTrackColor = colors.border,
                        ),
                    )

                    Button(
                        onClick = {
                            val parsed = balanceDraft.toDoubleOrNull()?.coerceIn(50.0, 10_000_000.0) ?: profile.accountBalance
                            onSaveBalanceAndRisk(parsed, riskDraft)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.buy,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_risk_defaults_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply to All Signals")
                    }
                }
            }
        }

        // Base Currency & Leverage Card
        item(key = "currency_leverage_card") {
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
                        text = "BASE ACCOUNT CURRENCY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AccountCurrency.entries.forEach { currency ->
                            val selected = profile.accountCurrency == currency
                            FilterChip(
                                selected = selected,
                                onClick = { onCurrencyChange(currency) },
                                label = {
                                    Text("${currency.symbol} ${currency.code}", style = LotWiseMonoStyles.Micro)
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

                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                    Text(
                        text = "ACCOUNT LEVERAGE (FOR MARGIN ESTIMATE)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(30, 50, 100, 200, 500).forEach { lev ->
                            val selected = profile.leverage == lev
                            FilterChip(
                                selected = selected,
                                onClick = { onLeverageChange(lev) },
                                label = { Text("1:$lev", style = LotWiseMonoStyles.Micro) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.infoContainer,
                                    selectedLabelColor = colors.info,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.info.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                    Text(
                        text = "DAILY MAX DRAWDOWN WARNING",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(2.0, 3.0, 4.0, 5.0).forEach { dd ->
                            val selected = kotlin.math.abs(profile.maxDailyDrawdownPercent - dd) < 0.01
                            FilterChip(
                                selected = selected,
                                onClick = { onMaxDailyDrawdownChange(dd) },
                                label = { Text("${dd.toInt()}% Max", style = LotWiseMonoStyles.Micro) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.cautionContainer,
                                    selectedLabelColor = colors.caution,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.caution.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Global Forex Market Sessions Card
        item(key = "sessions_card") {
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
                        text = "GLOBAL FX SESSIONS (UTC)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    sessions.forEach { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (s.isOpen) colors.buy else colors.textTertiary.copy(alpha = 0.4f)),
                                )
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = s.hoursUtc,
                                    style = LotWiseMonoStyles.Micro,
                                    color = colors.textTertiary,
                                )
                                Text(
                                    text = if (s.isOpen) "OPEN" else "CLOSED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (s.isOpen) colors.buy else colors.textTertiary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Appearance & Live FX Sync Card
        item(key = "theme_and_sync_card") {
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
                        text = "DISPLAY THEME",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = profile.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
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

                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                    Text(
                        text = "LIVE FX RATE SOURCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                    )
                    val syncTime = if (uiState.fxRates.updatedAtMillis > 0L) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(uiState.fxRates.updatedAtMillis))
                    } else {
                        "Using bundled defaults"
                    }
                    Text(
                        text = "${uiState.fxRates.source} · $syncTime",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRefreshRates,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_refresh_rates"),
                    ) {
                        if (uiState.isRefreshingRates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.buy,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_refresh_rates))
                    }
                }
            }
        }

        item(key = "risk_about_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_about_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "ABOUT & RISK DISCLAIMER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.caution,
                    )
                    Text(
                        text = "${stringResource(R.string.app_name)} v${com.example.BuildConfig.VERSION_NAME} (${com.example.BuildConfig.VERSION_CODE}) · ${stringResource(R.string.app_tagline)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.disclaimer_full),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Reference FX spot rates via Frankfurter. Ad slots currently use Google test ad units.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                }
            }
        }
    }
}
