package com.example.data

import com.example.data.local.BookmarkedSignalEntity
import com.example.data.local.CachedFxRateEntity
import com.example.data.local.CalculationRecordEntity
import com.example.data.local.LotWiseDao
import com.example.data.local.RiskPreferencesDataStore
import com.example.data.remote.FrankfurterApi
import com.example.model.CalculationLogItem
import com.example.model.ForexSignal
import com.example.model.FxRatesSnapshot
import com.example.model.PairCatalog
import com.example.model.RiskProfile
import com.example.model.SignalCatalog
import com.example.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LotWiseRepository(
    private val dao: LotWiseDao,
    private val riskPrefs: RiskPreferencesDataStore,
    private val api: FrankfurterApi,
) {
    val riskProfile: Flow<RiskProfile> = riskPrefs.riskProfileFlow

    val disclaimerAccepted: Flow<Boolean?> = riskPrefs.disclaimerAcceptedFlow

    val unlockedSignals: Flow<Map<String, Long>> = riskPrefs.unlockedSignalsFlow

    val bookmarkedSignalIds: Flow<Set<String>> = dao.observeBookmarkedIds().map { it.toSet() }

    val calculationLog: Flow<List<CalculationLogItem>> = dao.observeCalculations().map { list ->
        list.map { entity ->
            CalculationLogItem(
                id = entity.id,
                pairSymbol = entity.pairSymbol,
                direction = entity.direction,
                accountBalance = entity.accountBalance,
                accountCurrency = entity.accountCurrency,
                riskPercent = entity.riskPercent,
                stopLossPips = entity.stopLossPips,
                entryPrice = entity.entryPrice,
                stopLossPrice = entity.stopLossPrice,
                takeProfitPrice = entity.takeProfitPrice,
                recommendedLots = entity.recommendedLots,
                riskAmount = entity.riskAmount,
                riskRewardRatio = entity.riskRewardRatio,
                createdAtMillis = entity.createdAtMillis,
            )
        }
    }

    val fxRates: Flow<FxRatesSnapshot> = dao.observeFxRates().map { entities ->
        if (entities.isEmpty()) {
            FxRatesSnapshot(
                usdRates = PairCatalog.defaultUsdRates,
                updatedAtMillis = 0L,
                source = "Default Reference",
                isLive = false,
            )
        } else {
            val map = PairCatalog.defaultUsdRates.toMutableMap()
            var latestTime = 0L
            var sourceLabel = "Cached Reference"
            entities.forEach { e ->
                map[e.currencyCode] = e.rateFromUsd
                if (e.updatedAtMillis > latestTime) latestTime = e.updatedAtMillis
                sourceLabel = e.source
            }
            map["USD"] = 1.0
            FxRatesSnapshot(
                usdRates = map,
                updatedAtMillis = latestTime,
                source = sourceLabel,
                isLive = sourceLabel.contains("Live"),
            )
        }
    }

    fun getActiveSignals(): List<ForexSignal> = SignalCatalog.activeSignals

    fun getClosedSignals(): List<ForexSignal> = SignalCatalog.closedSignals

    fun getAllHistorySignals(): List<ForexSignal> = SignalCatalog.allHistorySignals

    suspend fun acceptDisclaimer() {
        riskPrefs.acceptDisclaimer()
    }

    suspend fun unlockSignalFor24Hours(signalId: String) {
        riskPrefs.unlockSignalFor24Hours(
            signalId = signalId,
            nowMillis = System.currentTimeMillis(),
            durationMillis = com.example.ads.AdMobConfig.REWARD_UNLOCK_DURATION_MILLIS,
        )
    }

    suspend fun refreshLiveFxRates(): Result<FxRatesSnapshot> = withContext(Dispatchers.IO) {
        try {
            val response = api.getLatestRates(
                base = "USD",
                symbols = "EUR,GBP,JPY,CHF,AUD,CAD,NZD",
            )
            val now = System.currentTimeMillis()
            val entities = buildList {
                add(CachedFxRateEntity("USD", 1.0, now, "Frankfurter Live (${response.date})"))
                response.rates.forEach { (code, value) ->
                    if (value > 0.0) {
                        add(CachedFxRateEntity(code, value, now, "Frankfurter Live (${response.date})"))
                    }
                }
            }
            dao.upsertFxRates(entities)

            val merged = PairCatalog.defaultUsdRates.toMutableMap().apply {
                putAll(response.rates.filterValues { it > 0.0 })
                put("USD", 1.0)
            }
            Result.success(
                FxRatesSnapshot(
                    usdRates = merged,
                    updatedAtMillis = now,
                    source = "Frankfurter Live (${response.date})",
                    isLive = true,
                ),
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun toggleBookmark(signalId: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            dao.deleteBookmark(signalId)
        } else {
            dao.insertBookmark(BookmarkedSignalEntity(signalId = signalId))
        }
    }

    suspend fun saveCalculation(record: CalculationRecordEntity) {
        dao.insertCalculation(record)
    }

    suspend fun deleteCalculation(id: Long) {
        dao.deleteCalculation(id)
    }

    suspend fun clearCalculations() {
        dao.clearCalculations()
    }

    suspend fun updateRiskProfile(profile: RiskProfile) {
        riskPrefs.updateRiskProfile(profile)
    }

    suspend fun updateBalanceAndRisk(balance: Double, riskPercent: Double) {
        riskPrefs.updateBalanceAndRisk(balance, riskPercent)
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        riskPrefs.updateThemeMode(mode)
    }
}
