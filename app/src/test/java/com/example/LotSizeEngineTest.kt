package com.example

import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.PairCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LotSizeEngineTest {

    private val rates = PairCatalog.defaultUsdRates

    @Test
    fun eurUsdStandardSizingFloorsBelowRiskCap() {
        val pair = PairCatalog.find("EUR/USD")
        val result = LotSizeEngine.calculate(
            pair = pair,
            accountBalance = 10_000.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = 24.0,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
            takeProfitPips = 60.0,
        )
        // $100 / (24 * $10) = 0.4166... -> floored to 0.41 lots
        assertEquals(0.41, result.recommendedLots, 0.0001)
        assertEquals(41_000L, result.units)
        assertEquals(0, result.standardLots)
        assertEquals(4, result.miniLots)
        assertEquals(1, result.microLots)
        assertTrue(result.actualRiskAmount <= result.targetRiskAmount + 0.0001)
        assertEquals(2.5, result.riskRewardRatio ?: 0.0, 0.001)
    }

    @Test
    fun usdJpyPipValueConvertsCorrectlyToUsd() {
        val pair = PairCatalog.find("USD/JPY")
        val pipVal = LotSizeEngine.pipValuePerStandardLot(pair, AccountCurrency.USD, rates)
        // 100,000 * 0.01 = 1000 JPY; 1000 / 154.32 ≈ $6.48
        assertEquals(1000.0 / 154.32, pipVal, 0.05)
    }

    @Test
    fun xauUsdLotSizingUses100OzContract() {
        val pair = PairCatalog.find("XAU/USD")
        val pipVal = LotSizeEngine.pipValuePerStandardLot(pair, AccountCurrency.USD, rates)
        // 100 oz * $0.10 pip = $10.00 per standard lot
        assertEquals(10.0, pipVal, 0.001)

        val result = LotSizeEngine.calculate(
            pair = pair,
            accountBalance = 10_000.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = 95.0,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        // $100 / (95 * $10) = 0.1052 -> floored to 0.10
        assertEquals(0.10, result.recommendedLots, 0.0001)
    }

    @Test
    fun dailyDrawdownWarningTriggersWhenRiskExceedsLimit() {
        val pair = PairCatalog.find("GBP/USD")
        val result = LotSizeEngine.calculate(
            pair = pair,
            accountBalance = 5_000.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 3.5,
            stopLossPips = 20.0,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        assertTrue(result.exceedsDailyLimit)
    }
}
