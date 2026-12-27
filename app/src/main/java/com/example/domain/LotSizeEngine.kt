package com.example.domain

import com.example.model.AccountCurrency
import com.example.model.CurrencyPair
import com.example.model.ForexSignal
import com.example.model.LotCalculationResult
import com.example.model.MarketSessionInfo
import com.example.model.PairCatalog
import com.example.model.RiskProfile
import com.example.model.SignalDirection
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

object LotSizeEngine {

    /**
     * Converts 1 unit of [fromCurrency] into [toCurrency] using USD-base rate map.
     * usdRates maps currency code -> units of currency per 1 USD (e.g. EUR -> 0.9223).
     */
    fun convert(amount: Double, fromCurrency: String, toCurrency: String, usdRates: Map<String, Double>): Double {
        if (fromCurrency == toCurrency) return amount
        val fromRate = usdRates[fromCurrency] ?: PairCatalog.defaultUsdRates[fromCurrency] ?: 1.0
        val toRate = usdRates[toCurrency] ?: PairCatalog.defaultUsdRates[toCurrency] ?: 1.0
        if (fromRate <= 0.0) return amount
        val inUsd = amount / fromRate
        return inUsd * toRate
    }

    /**
     * Computes live cross spot rate for any [CurrencyPair] (e.g. EUR/USD -> how many USD per 1 EUR).
     */
    fun spotRate(pair: CurrencyPair, usdRates: Map<String, Double>): Double {
        if (pair.base == "XAU") {
            return pair.defaultRate
        }
        val converted = convert(1.0, pair.base, pair.quote, usdRates)
        return if (converted > 0.0) converted else pair.defaultRate
    }

    /**
     * Exact value of 1 pip for 1 standard lot, expressed in [accountCurrency].
     */
    fun pipValuePerStandardLot(
        pair: CurrencyPair,
        accountCurrency: AccountCurrency,
        usdRates: Map<String, Double>,
    ): Double {
        val pipValueInQuote = pair.contractSize * pair.pipSize
        return convert(pipValueInQuote, pair.quote, accountCurrency.code, usdRates)
    }

    fun calculatePips(pair: CurrencyPair, priceA: Double, priceB: Double): Double {
        return abs(priceA - priceB) / pair.pipSize
    }

    fun calculateForSignal(
        signal: ForexSignal,
        profile: RiskProfile,
        usdRates: Map<String, Double>,
        overrideRiskPercent: Double? = null,
    ): LotCalculationResult {
        val pair = PairCatalog.find(signal.pairSymbol)
        val slPips = calculatePips(pair, signal.entryPrice, signal.stopLoss)
        val tpPips = calculatePips(pair, signal.entryPrice, signal.takeProfit2)
        return calculate(
            pair = pair,
            accountBalance = profile.accountBalance,
            accountCurrency = profile.accountCurrency,
            riskPercent = overrideRiskPercent ?: profile.riskPercent,
            stopLossPips = slPips,
            leverage = profile.leverage,
            maxDailyDrawdownPercent = profile.maxDailyDrawdownPercent,
            usdRates = usdRates,
            takeProfitPips = tpPips,
            direction = signal.direction,
            entryPrice = signal.entryPrice,
        )
    }

    fun calculate(
        pair: CurrencyPair,
        accountBalance: Double,
        accountCurrency: AccountCurrency,
        riskPercent: Double,
        stopLossPips: Double,
        leverage: Int,
        maxDailyDrawdownPercent: Double,
        usdRates: Map<String, Double>,
        takeProfitPips: Double? = null,
        direction: SignalDirection? = null,
        entryPrice: Double? = null,
    ): LotCalculationResult {
        val safeBalance = accountBalance.coerceAtLeast(0.0)
        val safeRisk = riskPercent.coerceAtLeast(0.0)
        val safeSlPips = stopLossPips.coerceAtLeast(0.1)
        val safeLeverage = leverage.coerceAtLeast(1)

        val targetRiskAmount = safeBalance * (safeRisk / 100.0)
        val pipValuePerLot = pipValuePerStandardLot(pair, accountCurrency, usdRates)

        val exactLots = if (pipValuePerLot > 0.0) {
            targetRiskAmount / (safeSlPips * pipValuePerLot)
        } else {
            0.0
        }

        val brokerMinLot = 0.01
        val eps = 1e-9
        val isBelowMinimum = exactLots + eps < brokerMinLot
        val calculatedLots3Dec = floor((exactLots + eps) * 1000.0) / 1000.0

        // Floor to 0.01 micro-lot step when >= 0.01 so risk NEVER rounds up above trader's cap
        val recommendedLots = if (isBelowMinimum) {
            0.0
        } else {
            floor((exactLots + eps) * 100.0) / 100.0
        }

        val minLotRiskAmount = brokerMinLot * safeSlPips * pipValuePerLot
        val minLotRiskPercent = if (safeBalance > 0.0) (minLotRiskAmount / safeBalance) * 100.0 else 0.0

        // For margin/units/reward preview: use recommendedLots when valid, or 0.01 min lot when below min
        val effectiveLotsForUnits = if (isBelowMinimum) 0.0 else recommendedLots
        val effectiveLotsForRisk = if (isBelowMinimum) minLotRiskAmount else recommendedLots * safeSlPips * pipValuePerLot
        val units = (effectiveLotsForUnits * pair.contractSize).roundToLong()

        val totalMicroLots = (recommendedLots * 100.0).roundToLong().coerceAtLeast(0L)
        val standardLots = (totalMicroLots / 100L).toInt()
        val miniLots = ((totalMicroLots % 100L) / 10L).toInt()
        val microLots = (totalMicroLots % 10L).toInt()

        val pipValueForPosition = pipValuePerLot * (if (isBelowMinimum) brokerMinLot else recommendedLots)
        val actualRiskAmount = effectiveLotsForRisk
        val actualRiskPercent = if (safeBalance > 0.0) (actualRiskAmount / safeBalance) * 100.0 else 0.0

        val notionalLotBasis = if (isBelowMinimum) brokerMinLot else recommendedLots
        val notionalInBase = notionalLotBasis * pair.contractSize
        val notionalInAccount = if (pair.base == "XAU") {
            val refPrice = entryPrice ?: pair.defaultRate
            convert(notionalInBase * refPrice, "USD", accountCurrency.code, usdRates)
        } else {
            convert(notionalInBase, pair.base, accountCurrency.code, usdRates)
        }
        val estimatedMargin = notionalInAccount / safeLeverage.toDouble()

        val cleanTpPips = takeProfitPips?.takeIf { it > 0.0 }
        val rewardAmount = cleanTpPips?.let { it * pipValueForPosition }
        val rrRatio = cleanTpPips?.let { it / safeSlPips }

        return LotCalculationResult(
            pairSymbol = pair.symbol,
            direction = direction,
            recommendedLots = recommendedLots,
            exactLots = exactLots,
            calculatedLots3Dec = calculatedLots3Dec,
            isBelowMinimum = isBelowMinimum,
            minLotRiskAmount = minLotRiskAmount,
            minLotRiskPercent = minLotRiskPercent,
            units = units,
            standardLots = standardLots,
            miniLots = miniLots,
            microLots = microLots,
            targetRiskAmount = targetRiskAmount,
            actualRiskAmount = actualRiskAmount,
            actualRiskPercent = actualRiskPercent,
            stopLossPips = safeSlPips,
            pipValuePerStandardLot = pipValuePerLot,
            pipValueForPosition = pipValueForPosition,
            estimatedMargin = estimatedMargin,
            takeProfitPips = cleanTpPips,
            rewardAmount = rewardAmount,
            riskRewardRatio = rrRatio,
            exceedsDailyLimit = if (isBelowMinimum) minLotRiskPercent > maxDailyDrawdownPercent else safeRisk > maxDailyDrawdownPercent,
        )
    }

    fun formatPrice(pair: CurrencyPair, price: Double): String {
        val pattern = buildString {
            append("0.")
            repeat(pair.decimalPlaces) { append('0') }
        }
        return DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(price)
    }

    fun formatLots(lots: Double): String {
        return DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(lots)
    }

    fun formatLots3(lots: Double): String {
        return DecimalFormat("0.000", DecimalFormatSymbols(Locale.US)).format(lots)
    }

    fun formatDisplayLots(result: LotCalculationResult): String {
        return if (result.isBelowMinimum) formatLots3(result.calculatedLots3Dec) else formatLots(result.recommendedLots)
    }

    fun formatDisplayLots(lots: Double): String {
        return if (lots > 0.0 && lots < 0.01) formatLots3(lots) else formatLots(lots)
    }

    fun formatBelowMinimumMessage(result: LotCalculationResult, currency: AccountCurrency): String {
        val pct = DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(result.minLotRiskPercent)
        return "Below Minimum - Min 0.01 risks ${formatMoney(result.minLotRiskAmount, currency)} ($pct%)"
    }

    fun formatPips(pips: Double): String {
        return DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(pips)
    }

    fun formatMoney(amount: Double, currency: AccountCurrency, showSign: Boolean = false): String {
        val absVal = abs(amount)
        val pattern = if (currency == AccountCurrency.JPY) "#,##0" else "#,##0.00"
        val formatted = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(absVal)
        val sign = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return "$sign${currency.symbol}$formatted"
    }

    fun formatRR(ratio: Double): String {
        return "1:${DecimalFormat("0.0", DecimalFormatSymbols(Locale.US)).format(ratio)}"
    }

    fun formatUnits(units: Long): String {
        return DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(units)
    }

    /**
     * Computes live global forex trading sessions from UTC hour.
     */
    fun currentMarketSessions(nowMillis: Long = System.currentTimeMillis()): List<MarketSessionInfo> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowMillis
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekend = day == Calendar.SATURDAY || (day == Calendar.SUNDAY && hour < 22)

        val sydneyOpen = !isWeekend && (hour >= 22 || hour < 7)
        val tokyoOpen = !isWeekend && (hour in 0 until 9)
        val londonOpen = !isWeekend && (hour in 8 until 17)
        val newYorkOpen = !isWeekend && (hour in 13 until 22)

        return listOf(
            MarketSessionInfo("Sydney", "SYD", sydneyOpen, "22:00–07:00 UTC"),
            MarketSessionInfo("Tokyo", "TYO", tokyoOpen, "00:00–09:00 UTC"),
            MarketSessionInfo("London", "LDN", londonOpen, "08:00–17:00 UTC"),
            MarketSessionInfo("New York", "NYC", newYorkOpen, "13:00–22:00 UTC"),
        )
    }

    fun activeSessionBanner(nowMillis: Long = System.currentTimeMillis()): String {
        val sessions = currentMarketSessions(nowMillis)
        val openNames = sessions.filter { it.isOpen }.map { it.name }
        return when {
            openNames.isEmpty() -> "Weekend · Pre-Open"
            openNames.size >= 2 -> "${openNames.joinToString(" / ")} Overlap"
            else -> "${openNames.first()} Session Open"
        }
    }

    fun formatTradePlanText(
        signal: ForexSignal,
        result: LotCalculationResult,
        currency: AccountCurrency,
    ): String {
        val pair = PairCatalog.find(signal.pairSymbol)
        val tp1Pips = calculatePips(pair, signal.entryPrice, signal.takeProfit1)
        val tp2Pips = calculatePips(pair, signal.entryPrice, signal.takeProfit2)
        val tp3Pips = calculatePips(pair, signal.entryPrice, signal.takeProfit3)
        return buildString {
            appendLine("LotWise Trade Plan — ${signal.pairSymbol} ${signal.direction.label}")
            appendLine("Timeframe: ${signal.timeframe.label} | Grade: ${signal.grade.label} | ${signal.status.label}")
            appendLine("Entry: ${formatPrice(pair, signal.entryPrice)}")
            appendLine("Stop Loss: ${formatPrice(pair, signal.stopLoss)} (-${formatPips(result.stopLossPips)} pips)")
            appendLine("TP1: ${formatPrice(pair, signal.takeProfit1)} (+${formatPips(tp1Pips)} pips)")
            appendLine("TP2: ${formatPrice(pair, signal.takeProfit2)} (+${formatPips(tp2Pips)} pips)")
            appendLine("TP3: ${formatPrice(pair, signal.takeProfit3)} (+${formatPips(tp3Pips)} pips)")
            if (result.isBelowMinimum) {
                appendLine("Calculated Lot Size: ${formatLots3(result.calculatedLots3Dec)} Lots")
                appendLine(formatBelowMinimumMessage(result, currency))
            } else {
                appendLine("Recommended Lot Size: ${formatLots(result.recommendedLots)} Lots (${formatUnits(result.units)} units)")
                appendLine("Risk: ${formatMoney(result.actualRiskAmount, currency)} (${DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(result.actualRiskPercent)}%)")
            }
            appendLine("Right signal. Right lot size.")
        }
    }
}
