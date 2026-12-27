package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LotWiseRepository
import com.example.data.local.CalculationRecordEntity
import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.CalculationLogItem
import com.example.model.CurrencyPair
import com.example.model.ForexSignal
import com.example.model.FxRatesSnapshot
import com.example.model.HistoryOutcome
import com.example.model.LotCalculationResult
import com.example.model.PairCatalog
import com.example.model.RiskProfile
import com.example.model.SignalCatalog
import com.example.model.SignalDirection
import com.example.model.SignalHistorySummary
import com.example.model.SignalStatus
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class MainTab(val label: String) {
    SIGNALS("Signals"),
    CALCULATOR("Calculator"),
    HISTORY("History"),
    RISK("Risk"),
}

enum class SignalFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    BUY("Buy"),
    SELL("Sell"),
    PENDING("Pending"),
    SAVED("Saved"),
}

enum class HistorySegment(val label: String) {
    PERFORMANCE("History"),
    SAVED("Saved"),
    CALC_LOG("Calc Log"),
}

enum class HistoryOutcomeFilter(val label: String) {
    ALL("All"),
    WINS("Wins"),
    LOSSES("Losses"),
    OPEN("Open"),
    CANCELLED("Cancelled"),
}

enum class StopLossInputMode(val label: String) {
    BY_PIPS("By Pips"),
    BY_PRICE("By Price"),
}

data class CalculatorState(
    val pairSymbol: String = "EUR/USD",
    val balanceInput: String = "10000",
    val riskPercent: Double = 1.0,
    val mode: StopLossInputMode = StopLossInputMode.BY_PIPS,
    val stopLossPipsInput: String = "24",
    val takeProfitPipsInput: String = "59",
    val entryPriceInput: String = "1.08350",
    val stopLossPriceInput: String = "1.08110",
    val takeProfitPriceInput: String = "1.08940",
    val hasSyncedProfileBalance: Boolean = false,
)

data class LotWiseUiState(
    val activeTab: MainTab = MainTab.SIGNALS,
    val selectedSignalId: String? = null,
    val signalFilter: SignalFilter = SignalFilter.ALL,
    val searchQuery: String = "",
    val historySegment: HistorySegment = HistorySegment.PERFORMANCE,
    val historyOutcomeFilter: HistoryOutcomeFilter = HistoryOutcomeFilter.ALL,
    val historyPairFilter: String = "ALL",
    val disclaimerAccepted: Boolean? = null, // null = loading from DataStore
    val unlockedSignals: Map<String, Long> = emptyMap(),
    val pendingUnlockSignalId: String? = null,
    val showPremiumDialog: Boolean = false,
    val riskProfile: RiskProfile = RiskProfile(),
    val fxRates: FxRatesSnapshot = FxRatesSnapshot(
        usdRates = PairCatalog.defaultUsdRates,
        updatedAtMillis = 0L,
        source = "Default Reference",
        isLive = false,
    ),
    val isRefreshingRates: Boolean = false,
    val activeSignals: List<ForexSignal> = emptyList(),
    val closedSignals: List<ForexSignal> = emptyList(),
    val allHistorySignals: List<ForexSignal> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val calculationLog: List<CalculationLogItem> = emptyList(),
    val calculator: CalculatorState = CalculatorState(),
) {
    val selectedSignal: ForexSignal?
        get() = selectedSignalId?.let { id ->
            activeSignals.firstOrNull { it.id == id } ?: closedSignals.firstOrNull { it.id == id }
        }

    val pendingUnlockSignal: ForexSignal?
        get() = pendingUnlockSignalId?.let { id ->
            activeSignals.firstOrNull { it.id == id } ?: closedSignals.firstOrNull { it.id == id }
        }

    fun isSignalUnlocked(signal: ForexSignal, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!signal.isLockedForFree) return true
        val expiry = unlockedSignals[signal.id] ?: return false
        return expiry > nowMillis
    }

    fun remainingUnlockHours(signalId: String, nowMillis: Long = System.currentTimeMillis()): Int {
        val expiry = unlockedSignals[signalId] ?: return 0
        val diff = expiry - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }

    val historySummary: SignalHistorySummary
        get() = SignalCatalog.computeHistorySummary(allHistorySignals)

    val historyAvailablePairs: List<String>
        get() = allHistorySignals.map { it.pairSymbol }.distinct().sorted()

    val filteredHistorySignals: List<ForexSignal>
        get() = allHistorySignals.filter { sig ->
            val matchesOutcome = when (historyOutcomeFilter) {
                HistoryOutcomeFilter.ALL -> true
                HistoryOutcomeFilter.WINS -> sig.historyOutcome == HistoryOutcome.WIN
                HistoryOutcomeFilter.LOSSES -> sig.historyOutcome == HistoryOutcome.LOSS
                HistoryOutcomeFilter.OPEN -> sig.historyOutcome == HistoryOutcome.OPEN
                HistoryOutcomeFilter.CANCELLED -> sig.historyOutcome == HistoryOutcome.CANCELLED
            }
            val matchesPair = historyPairFilter == "ALL" || sig.pairSymbol == historyPairFilter
            matchesOutcome && matchesPair
        }

    val filteredSignals: List<ForexSignal>
        get() = activeSignals.filter { signal ->
            val matchesSearch = searchQuery.isBlank() ||
                signal.pairSymbol.contains(searchQuery.trim(), ignoreCase = true) ||
                PairCatalog.find(signal.pairSymbol).displayName.contains(searchQuery.trim(), ignoreCase = true)
            val matchesFilter = when (signalFilter) {
                SignalFilter.ALL -> true
                SignalFilter.ACTIVE -> signal.status == SignalStatus.ACTIVE || signal.status == SignalStatus.HIT_TP1
                SignalFilter.BUY -> signal.direction == SignalDirection.BUY
                SignalFilter.SELL -> signal.direction == SignalDirection.SELL
                SignalFilter.PENDING -> signal.status == SignalStatus.PENDING
                SignalFilter.SAVED -> bookmarkedIds.contains(signal.id)
            }
            matchesSearch && matchesFilter
        }

    val savedSignals: List<ForexSignal>
        get() = (activeSignals + closedSignals).filter { bookmarkedIds.contains(it.id) }

    val selectedCalculatorPair: CurrencyPair
        get() = PairCatalog.find(calculator.pairSymbol)

    val calculatorResult: LotCalculationResult
        get() {
            val pair = selectedCalculatorPair
            val balance = calculator.balanceInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: riskProfile.accountBalance
            return if (calculator.mode == StopLossInputMode.BY_PIPS) {
                val slPips = (calculator.stopLossPipsInput.toDoubleOrNull() ?: 20.0).coerceAtLeast(0.5)
                val tpPips = calculator.takeProfitPipsInput.toDoubleOrNull()?.takeIf { it > 0.0 }
                LotSizeEngine.calculate(
                    pair = pair,
                    accountBalance = balance,
                    accountCurrency = riskProfile.accountCurrency,
                    riskPercent = calculator.riskPercent,
                    stopLossPips = slPips,
                    leverage = riskProfile.leverage,
                    maxDailyDrawdownPercent = riskProfile.maxDailyDrawdownPercent,
                    usdRates = fxRates.usdRates,
                    takeProfitPips = tpPips,
                )
            } else {
                val entry = calculator.entryPriceInput.toDoubleOrNull() ?: LotSizeEngine.spotRate(pair, fxRates.usdRates)
                val slPrice = calculator.stopLossPriceInput.toDoubleOrNull() ?: (entry - 20 * pair.pipSize)
                val tpPrice = calculator.takeProfitPriceInput.toDoubleOrNull()
                val direction = if (slPrice < entry) SignalDirection.BUY else SignalDirection.SELL
                val slPips = LotSizeEngine.calculatePips(pair, entry, slPrice).coerceAtLeast(0.5)
                val tpPips = tpPrice?.let { LotSizeEngine.calculatePips(pair, entry, it) }?.takeIf { it > 0.0 }
                LotSizeEngine.calculate(
                    pair = pair,
                    accountBalance = balance,
                    accountCurrency = riskProfile.accountCurrency,
                    riskPercent = calculator.riskPercent,
                    stopLossPips = slPips,
                    leverage = riskProfile.leverage,
                    maxDailyDrawdownPercent = riskProfile.maxDailyDrawdownPercent,
                    usdRates = fxRates.usdRates,
                    takeProfitPips = tpPips,
                    direction = direction,
                    entryPrice = entry,
                )
            }
        }
}

class LotWiseViewModel(private val repository: LotWiseRepository) : ViewModel() {

    private val _activeTab = MutableStateFlow(MainTab.SIGNALS)
    private val _selectedSignalId = MutableStateFlow<String?>(null)
    private val _signalFilter = MutableStateFlow(SignalFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _historySegment = MutableStateFlow(HistorySegment.PERFORMANCE)
    private val _historyOutcomeFilter = MutableStateFlow(HistoryOutcomeFilter.ALL)
    private val _historyPairFilter = MutableStateFlow("ALL")
    private val _pendingUnlockSignalId = MutableStateFlow<String?>(null)
    private val _showPremiumDialog = MutableStateFlow(false)
    private val _isRefreshingRates = MutableStateFlow(false)
    private val _calculator = MutableStateFlow(CalculatorState())

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val activeSignals = repository.getActiveSignals()
    private val closedSignals = repository.getClosedSignals()
    private val allHistorySignals = repository.getAllHistorySignals()

    private data class NavFilterTuple(
        val tab: MainTab,
        val selectedSignalId: String?,
        val filter: SignalFilter,
        val search: String,
        val historySeg: HistorySegment,
    )

    private val navFilterFlow = combine(
        _activeTab,
        _selectedSignalId,
        _signalFilter,
        _searchQuery,
        _historySegment,
    ) { tab, sigId, filter, search, hist ->
        NavFilterTuple(tab, sigId, filter, search, hist)
    }

    private data class HistoryGateTuple(
        val outcomeFilter: HistoryOutcomeFilter,
        val pairFilter: String,
        val pendingUnlockId: String?,
        val showPremium: Boolean,
        val disclaimerAccepted: Boolean?,
    )

    private val historyGateFlow = combine(
        _historyOutcomeFilter,
        _historyPairFilter,
        _pendingUnlockSignalId,
        _showPremiumDialog,
        repository.disclaimerAccepted,
    ) { outcome, pair, pendingId, showPrem, accepted ->
        HistoryGateTuple(outcome, pair, pendingId, showPrem, accepted)
    }

    private data class DataTuple(
        val profile: RiskProfile,
        val fx: FxRatesSnapshot,
        val bookmarks: Set<String>,
        val logs: List<CalculationLogItem>,
        val unlocked: Map<String, Long>,
    )

    private val dataFlow = combine(
        repository.riskProfile,
        repository.fxRates,
        repository.bookmarkedSignalIds,
        repository.calculationLog,
        repository.unlockedSignals,
    ) { profile, fx, bookmarks, logs, unlocked ->
        DataTuple(profile, fx, bookmarks, logs, unlocked)
    }

    val uiState: StateFlow<LotWiseUiState> = combine(
        navFilterFlow,
        historyGateFlow,
        dataFlow,
        _isRefreshingRates,
        _calculator,
    ) { nav, gate, data, refreshing, calc ->
        LotWiseUiState(
            activeTab = nav.tab,
            selectedSignalId = nav.selectedSignalId,
            signalFilter = nav.filter,
            searchQuery = nav.search,
            historySegment = nav.historySeg,
            historyOutcomeFilter = gate.outcomeFilter,
            historyPairFilter = gate.pairFilter,
            disclaimerAccepted = gate.disclaimerAccepted,
            unlockedSignals = data.unlocked,
            pendingUnlockSignalId = gate.pendingUnlockId,
            showPremiumDialog = gate.showPremium,
            riskProfile = data.profile,
            fxRates = data.fx,
            isRefreshingRates = refreshing,
            activeSignals = activeSignals,
            closedSignals = closedSignals,
            allHistorySignals = allHistorySignals,
            bookmarkedIds = data.bookmarks,
            calculationLog = data.logs,
            calculator = calc,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LotWiseUiState(
            activeSignals = activeSignals,
            closedSignals = closedSignals,
            allHistorySignals = allHistorySignals,
        ),
    )

    init {
        refreshFxRates(silent = true)
        viewModelScope.launch {
            repository.riskProfile.collect { profile ->
                _calculator.update { current ->
                    if (!current.hasSyncedProfileBalance) {
                        current.copy(
                            balanceInput = formatCleanNumber(profile.accountBalance),
                            riskPercent = profile.riskPercent,
                            hasSyncedProfileBalance = true,
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        if (tab != MainTab.SIGNALS) {
            _selectedSignalId.value = null
        }
    }

    fun openSignalDetail(signalId: String) {
        _selectedSignalId.value = signalId
    }

    fun closeSignalDetail() {
        _selectedSignalId.value = null
    }

    fun selectFilter(filter: SignalFilter) {
        _signalFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            repository.acceptDisclaimer()
        }
    }

    fun selectHistorySegment(segment: HistorySegment) {
        _historySegment.value = segment
    }

    fun selectHistoryOutcomeFilter(filter: HistoryOutcomeFilter) {
        _historyOutcomeFilter.value = filter
    }

    fun selectHistoryPairFilter(pairSymbol: String) {
        _historyPairFilter.value = pairSymbol
    }

    fun onSignalCardClicked(signalId: String) {
        val state = uiState.value
        val signal = state.activeSignals.firstOrNull { it.id == signalId }
            ?: state.closedSignals.firstOrNull { it.id == signalId }
            ?: return
        if (state.isSignalUnlocked(signal)) {
            _selectedSignalId.value = signalId
        } else {
            _pendingUnlockSignalId.value = signalId
        }
    }

    fun dismissUnlockDialog() {
        _pendingUnlockSignalId.value = null
    }

    fun openPremiumDialog() {
        _pendingUnlockSignalId.value = null
        _showPremiumDialog.value = true
    }

    fun dismissPremiumDialog() {
        _showPremiumDialog.value = false
    }

    fun unlockSignalAfterReward(signalId: String) {
        _pendingUnlockSignalId.value = null
        viewModelScope.launch {
            repository.unlockSignalFor24Hours(signalId)
            _selectedSignalId.value = signalId
            _snackbarEvents.emit("Signal unlocked for 24 hours")
        }
    }

    fun toggleBookmark(signalId: String) {
        val isSaved = uiState.value.bookmarkedIds.contains(signalId)
        viewModelScope.launch {
            repository.toggleBookmark(signalId, isSaved)
            _snackbarEvents.emit(if (isSaved) "Removed from Saved Signals" else "Saved signal for quick review")
        }
    }

    fun refreshFxRates(silent: Boolean = false) {
        if (_isRefreshingRates.value) return
        viewModelScope.launch {
            _isRefreshingRates.value = true
            val result = repository.refreshLiveFxRates()
            _isRefreshingRates.value = false
            if (!silent) {
                result.fold(
                    onSuccess = { _snackbarEvents.emit("Rates synced · ${it.source}") },
                    onFailure = { _snackbarEvents.emit("Offline — using cached reference rates") },
                )
            }
        }
    }

    fun openSignalInCalculator(signal: ForexSignal) {
        val pair = PairCatalog.find(signal.pairSymbol)
        val slPips = LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.stopLoss)
        val tpPips = LotSizeEngine.calculatePips(pair, signal.entryPrice, signal.takeProfit2)
        val profile = uiState.value.riskProfile
        _calculator.value = CalculatorState(
            pairSymbol = signal.pairSymbol,
            balanceInput = formatCleanNumber(profile.accountBalance),
            riskPercent = profile.riskPercent,
            mode = StopLossInputMode.BY_PRICE,
            stopLossPipsInput = LotSizeEngine.formatPips(slPips),
            takeProfitPipsInput = LotSizeEngine.formatPips(tpPips),
            entryPriceInput = LotSizeEngine.formatPrice(pair, signal.entryPrice),
            stopLossPriceInput = LotSizeEngine.formatPrice(pair, signal.stopLoss),
            takeProfitPriceInput = LotSizeEngine.formatPrice(pair, signal.takeProfit2),
            hasSyncedProfileBalance = true,
        )
        _selectedSignalId.value = null
        _activeTab.value = MainTab.CALCULATOR
    }

    fun loadCalculationIntoCalculator(item: CalculationLogItem) {
        val pair = PairCatalog.find(item.pairSymbol)
        val hasPrices = item.entryPrice != null && item.stopLossPrice != null
        _calculator.value = CalculatorState(
            pairSymbol = item.pairSymbol,
            balanceInput = formatCleanNumber(item.accountBalance),
            riskPercent = item.riskPercent,
            mode = if (hasPrices) StopLossInputMode.BY_PRICE else StopLossInputMode.BY_PIPS,
            stopLossPipsInput = LotSizeEngine.formatPips(item.stopLossPips),
            takeProfitPipsInput = item.riskRewardRatio?.let { LotSizeEngine.formatPips(item.stopLossPips * it) } ?: "",
            entryPriceInput = item.entryPrice?.let { LotSizeEngine.formatPrice(pair, it) } ?: LotSizeEngine.formatPrice(pair, pair.defaultRate),
            stopLossPriceInput = item.stopLossPrice?.let { LotSizeEngine.formatPrice(pair, it) } ?: "",
            takeProfitPriceInput = item.takeProfitPrice?.let { LotSizeEngine.formatPrice(pair, it) } ?: "",
            hasSyncedProfileBalance = true,
        )
        _activeTab.value = MainTab.CALCULATOR
    }

    fun updateCalculatorPair(pairSymbol: String) {
        val pair = PairCatalog.find(pairSymbol)
        val spot = LotSizeEngine.spotRate(pair, uiState.value.fxRates.usdRates)
        val defaultSlPips = if (pair.base == "XAU") 80.0 else 25.0
        val defaultTpPips = defaultSlPips * 2.5
        _calculator.update {
            it.copy(
                pairSymbol = pairSymbol,
                stopLossPipsInput = LotSizeEngine.formatPips(defaultSlPips),
                takeProfitPipsInput = LotSizeEngine.formatPips(defaultTpPips),
                entryPriceInput = LotSizeEngine.formatPrice(pair, spot),
                stopLossPriceInput = LotSizeEngine.formatPrice(pair, spot - defaultSlPips * pair.pipSize),
                takeProfitPriceInput = LotSizeEngine.formatPrice(pair, spot + defaultTpPips * pair.pipSize),
            )
        }
    }

    fun updateCalculatorBalance(input: String) {
        val filtered = input.filter { it.isDigit() || it == '.' }
        _calculator.update { it.copy(balanceInput = filtered) }
    }

    fun updateCalculatorRisk(riskPercent: Double) {
        _calculator.update { it.copy(riskPercent = riskPercent.coerceIn(0.1, 10.0)) }
    }

    fun updateCalculatorMode(mode: StopLossInputMode) {
        _calculator.update { current ->
            val pair = PairCatalog.find(current.pairSymbol)
            if (mode == StopLossInputMode.BY_PRICE) {
                val spot = current.entryPriceInput.toDoubleOrNull()
                    ?: LotSizeEngine.spotRate(pair, uiState.value.fxRates.usdRates)
                val slPips = current.stopLossPipsInput.toDoubleOrNull() ?: 25.0
                val tpPips = current.takeProfitPipsInput.toDoubleOrNull() ?: 60.0
                current.copy(
                    mode = mode,
                    entryPriceInput = LotSizeEngine.formatPrice(pair, spot),
                    stopLossPriceInput = LotSizeEngine.formatPrice(pair, spot - slPips * pair.pipSize),
                    takeProfitPriceInput = LotSizeEngine.formatPrice(pair, spot + tpPips * pair.pipSize),
                )
            } else {
                val entry = current.entryPriceInput.toDoubleOrNull() ?: pair.defaultRate
                val sl = current.stopLossPriceInput.toDoubleOrNull() ?: (entry - 25 * pair.pipSize)
                val tp = current.takeProfitPriceInput.toDoubleOrNull()
                val slPips = LotSizeEngine.calculatePips(pair, entry, sl).coerceAtLeast(1.0)
                val tpPips = tp?.let { LotSizeEngine.calculatePips(pair, entry, it) }
                current.copy(
                    mode = mode,
                    stopLossPipsInput = LotSizeEngine.formatPips(slPips),
                    takeProfitPipsInput = tpPips?.let { LotSizeEngine.formatPips(it) } ?: "",
                )
            }
        }
    }

    fun updateStopLossPips(value: String) {
        _calculator.update { it.copy(stopLossPipsInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun updateTakeProfitPips(value: String) {
        _calculator.update { it.copy(takeProfitPipsInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun updateEntryPrice(value: String) {
        _calculator.update { it.copy(entryPriceInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun updateStopLossPrice(value: String) {
        _calculator.update { it.copy(stopLossPriceInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun updateTakeProfitPrice(value: String) {
        _calculator.update { it.copy(takeProfitPriceInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun saveCurrentCalculation() {
        val state = uiState.value
        val calc = state.calculator
        val result = state.calculatorResult
        val balance = calc.balanceInput.toDoubleOrNull() ?: state.riskProfile.accountBalance
        val savedLots = if (result.isBelowMinimum) result.calculatedLots3Dec else result.recommendedLots
        val record = CalculationRecordEntity(
            pairSymbol = calc.pairSymbol,
            direction = result.direction?.label ?: "SIZE",
            accountBalance = balance,
            accountCurrency = state.riskProfile.accountCurrency.code,
            riskPercent = calc.riskPercent,
            stopLossPips = result.stopLossPips,
            entryPrice = if (calc.mode == StopLossInputMode.BY_PRICE) calc.entryPriceInput.toDoubleOrNull() else null,
            stopLossPrice = if (calc.mode == StopLossInputMode.BY_PRICE) calc.stopLossPriceInput.toDoubleOrNull() else null,
            takeProfitPrice = if (calc.mode == StopLossInputMode.BY_PRICE) calc.takeProfitPriceInput.toDoubleOrNull() else null,
            recommendedLots = savedLots,
            riskAmount = result.actualRiskAmount,
            riskRewardRatio = result.riskRewardRatio,
        )
        viewModelScope.launch {
            repository.saveCalculation(record)
            _snackbarEvents.emit("Saved ${LotSizeEngine.formatDisplayLots(result)} lot plan to Calc Log")
        }
    }

    fun deleteCalculation(id: Long) {
        viewModelScope.launch {
            repository.deleteCalculation(id)
        }
    }

    fun clearCalculationLog() {
        viewModelScope.launch {
            repository.clearCalculations()
            _snackbarEvents.emit("Cleared calculation log")
        }
    }

    fun updateQuickBalanceAndRisk(balance: Double, riskPercent: Double) {
        viewModelScope.launch {
            repository.updateBalanceAndRisk(balance, riskPercent)
            _calculator.update {
                it.copy(
                    balanceInput = formatCleanNumber(balance),
                    riskPercent = riskPercent,
                    hasSyncedProfileBalance = true,
                )
            }
            _snackbarEvents.emit("Risk profile updated · All lot sizes recalculated")
        }
    }

    fun updateRiskProfile(profile: RiskProfile) {
        viewModelScope.launch {
            repository.updateRiskProfile(profile)
            _calculator.update {
                it.copy(
                    balanceInput = formatCleanNumber(profile.accountBalance),
                    riskPercent = profile.riskPercent,
                    hasSyncedProfileBalance = true,
                )
            }
        }
    }

    fun updateAccountCurrency(currency: AccountCurrency) {
        updateRiskProfile(uiState.value.riskProfile.copy(accountCurrency = currency))
    }

    fun updateLeverage(leverage: Int) {
        updateRiskProfile(uiState.value.riskProfile.copy(leverage = leverage))
    }

    fun updateMaxDailyDrawdown(percent: Double) {
        updateRiskProfile(uiState.value.riskProfile.copy(maxDailyDrawdownPercent = percent))
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(message)
        }
    }

    private fun formatCleanNumber(value: Double): String {
        val df = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))
        return df.format(value)
    }

    class Factory(private val repository: LotWiseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LotWiseViewModel(repository) as T
        }
    }
}
