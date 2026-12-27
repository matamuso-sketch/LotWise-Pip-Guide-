package com.example

import com.example.domain.LotSizeEngine
import com.example.model.AccountCurrency
import com.example.model.PairCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LotSizeEngineTest {

    private val rates = PairCatalog.defaultUsdRates

    @Test
    fun eurUsd100Account1PercentShowsBelowMinimumAnd3Decimals() {
        val pair = PairCatalog.find("EUR/USD")
        val slPips = LotSizeEngine.calculatePips(pair, 1.08350, 1.08110)
        assertEquals(24.0, slPips, 0.0001)

        val result = LotSizeEngine.calculate(
            pair = pair,
            accountBalance = 100.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = slPips,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        // $1.00 / (24 * $10) = 0.004166... -> 0.004 Lots, Below Minimum - Min 0.01 risks $2.40 (2.4%)
        assertTrue(result.isBelowMinimum)
        assertEquals(0.004, result.calculatedLots3Dec, 0.0001)
        assertEquals("0.004", LotSizeEngine.formatDisplayLots(result))
        assertEquals(2.40, result.minLotRiskAmount, 0.001)
        assertEquals(2.4, result.minLotRiskPercent, 0.01)
        assertEquals(
            "Below Minimum - Min 0.01 risks $2.40 (2.4%)",
            LotSizeEngine.formatBelowMinimumMessage(result, AccountCurrency.USD),
        )
    }

    @Test
    fun eurUsd1000Account1PercentShows004LotsAnd960Risk() {
        val pair = PairCatalog.find("EUR/USD")
        val result = LotSizeEngine.calculate(
            pair = pair,
            accountBalance = 1_000.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = 24.0,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        // $10.00 / (24 * $10) = 0.04166... -> floored to 0.04 Lots, Risk $9.60, 4,000 units
        assertFalse(result.isBelowMinimum)
        assertEquals(0.04, result.recommendedLots, 0.0001)
        assertEquals("0.04", LotSizeEngine.formatDisplayLots(result))
        assertEquals(9.60, result.actualRiskAmount, 0.001)
        assertEquals(4_000L, result.units)
        assertTrue(result.actualRiskAmount <= result.targetRiskAmount + 0.0001)
    }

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
        assertFalse(result.isBelowMinimum)
        assertEquals(0.41, result.recommendedLots, 0.0001)
        assertEquals(41_000L, result.units)
        assertEquals(0, result.standardLots)
        assertEquals(4, result.miniLots)
        assertEquals(1, result.microLots)
        assertTrue(result.actualRiskAmount <= result.targetRiskAmount + 0.0001)
        assertEquals(2.5, result.riskRewardRatio ?: 0.0, 0.001)
    }

    @Test
    fun usdJpyAndGbpJpyPipValueAndBelowMinWorkCorrectly() {
        val gbpJpy = PairCatalog.find("GBP/JPY")
        val pipVal = LotSizeEngine.pipValuePerStandardLot(gbpJpy, AccountCurrency.USD, rates)
        // 100,000 * 0.01 = 1000 JPY; 1000 / 154.32 ≈ $6.48
        assertEquals(1000.0 / 154.32, pipVal, 0.05)

        val slPips = LotSizeEngine.calculatePips(gbpJpy, 195.880, 196.260) // 38 pips
        assertEquals(38.0, slPips, 0.001)

        val smallAcct = LotSizeEngine.calculate(
            pair = gbpJpy,
            accountBalance = 100.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = slPips,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        assertTrue(smallAcct.isBelowMinimum)
        assertEquals(0.004, smallAcct.calculatedLots3Dec, 0.0001)
        assertEquals(0.01 * slPips * pipVal, smallAcct.minLotRiskAmount, 0.01)
    }

    @Test
    fun xauUsdGoldPipValueAndSizingMatchContractSpec() {
        val gold = PairCatalog.find("XAU/USD")
        val pipValPerLot = LotSizeEngine.pipValuePerStandardLot(gold, AccountCurrency.USD, rates)
        // 100 oz * $0.10 pip = $10.00 per standard lot
        assertEquals(10.0, pipValPerLot, 0.001)

        // Check: 0.01 lot with $1.00 price move (10 pips) = $1.00 risk
        val oneDollarMovePips = LotSizeEngine.calculatePips(gold, 2650.00, 2649.00)
        assertEquals(10.0, oneDollarMovePips, 0.001)
        val oneDollarCheck = LotSizeEngine.calculate(
            pair = gold,
            accountBalance = 100.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = oneDollarMovePips,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        assertFalse(oneDollarCheck.isBelowMinimum)
        assertEquals(0.01, oneDollarCheck.recommendedLots, 0.0001)
        assertEquals(1.00, oneDollarCheck.actualRiskAmount, 0.001)

        // $100 account, 1% risk on 95-pip ($9.50) stop -> below minimum, Min 0.01 risks $9.50
        val smallGold = LotSizeEngine.calculate(
            pair = gold,
            accountBalance = 100.0,
            accountCurrency = AccountCurrency.USD,
            riskPercent = 1.0,
            stopLossPips = 95.0,
            leverage = 100,
            maxDailyDrawdownPercent = 3.0,
            usdRates = rates,
        )
        assertTrue(smallGold.isBelowMinimum)
        assertEquals(0.001, smallGold.calculatedLots3Dec, 0.0001)
        assertEquals(9.50, smallGold.minLotRiskAmount, 0.001)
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

    @Test
    fun historySummaryMatchesRealRecordsOnly() {
        val all = com.example.model.SignalCatalog.allHistorySignals
        val summary = com.example.model.SignalCatalog.computeHistorySummary(all)
        val expectedWins = all.count { it.historyOutcome == com.example.model.HistoryOutcome.WIN }
        val expectedLosses = all.count { it.historyOutcome == com.example.model.HistoryOutcome.LOSS }
        val expectedOpen = all.count { it.historyOutcome == com.example.model.HistoryOutcome.OPEN }
        val expectedCancelled = all.count { it.historyOutcome == com.example.model.HistoryOutcome.CANCELLED }

        assertEquals(all.size, summary.totalSignals)
        assertEquals(expectedWins, summary.wins)
        assertEquals(expectedLosses, summary.losses)
        assertEquals(expectedOpen, summary.openCount)
        assertEquals(expectedCancelled, summary.cancelledCount)
        assertTrue(expectedCancelled >= 1)
        val expectedWinRate = (expectedWins.toDouble() / (expectedWins + expectedLosses)) * 100.0
        assertEquals(expectedWinRate, summary.winRatePercent, 0.001)
    }
}
