package com.example.model

enum class ThemeMode(val label: String) {
    DARK("Terminal Dark"),
    LIGHT("Daylight Desk"),
    SYSTEM("System"),
}

enum class SignalDirection(val label: String) {
    BUY("BUY"),
    SELL("SELL"),
}

enum class SignalStatus(val label: String, val isClosed: Boolean = false) {
    ACTIVE("ACTIVE"),
    PENDING("PENDING LIMIT"),
    HIT_TP1("TP1 HIT"),
    HIT_TP2("TP2 HIT", isClosed = true),
    HIT_TP3("TP3 HIT", isClosed = true),
    STOPPED("SL HIT", isClosed = true),
}

enum class ConfidenceGrade(val label: String, val score: Int) {
    A_PLUS("A+", 92),
    A("A", 86),
    B_PLUS("B+", 78),
}

enum class Timeframe(val label: String) {
    M15("M15"),
    H1("H1"),
    H4("H4"),
    D1("D1"),
}

enum class AccountCurrency(val code: String, val symbol: String, val nameLabel: String) {
    USD("USD", "$", "US Dollar"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British Pound"),
    JPY("JPY", "¥", "Japanese Yen"),
    AUD("AUD", "A$", "Australian Dollar"),
    CAD("CAD", "C$", "Canadian Dollar"),
    CHF("CHF", "Fr", "Swiss Franc"),
}

data class CurrencyPair(
    val symbol: String,          // e.g. "EUR/USD"
    val base: String,            // e.g. "EUR"
    val quote: String,           // e.g. "USD"
    val displayName: String,     // e.g. "Euro / US Dollar"
    val category: String,        // "Major", "Cross", "Metal"
    val pipSize: Double,         // 0.0001 for FX, 0.01 for JPY, 0.10 for XAU
    val decimalPlaces: Int,      // 5 for FX, 3 for JPY, 2 for XAU
    val contractSize: Double,    // 100_000.0 for FX, 100.0 for XAU
    val defaultRate: Double,     // fallback spot rate
    val typicalSpreadPips: Double,
)

data class ForexSignal(
    val id: String,
    val pairSymbol: String,
    val direction: SignalDirection,
    val status: SignalStatus,
    val timeframe: Timeframe,
    val grade: ConfidenceGrade,
    val entryPrice: Double,
    val stopLoss: Double,
    val takeProfit1: Double,
    val takeProfit2: Double,
    val takeProfit3: Double,
    val publishedLabel: String,
    val sessionTag: String,
    val confluences: List<String>,
    val analystNote: String,
    val outcomePips: Double? = null,
    val outcomeRR: Double? = null,
    val closedDateLabel: String? = null,
)

data class RiskProfile(
    val accountBalance: Double = 10_000.0,
    val accountCurrency: AccountCurrency = AccountCurrency.USD,
    val riskPercent: Double = 1.0,
    val leverage: Int = 100,
    val maxDailyDrawdownPercent: Double = 3.0,
    val themeMode: ThemeMode = ThemeMode.DARK,
)

data class LotCalculationResult(
    val pairSymbol: String,
    val direction: SignalDirection?,
    val recommendedLots: Double,     // floored to 0.01 micro-lots when >= 0.01; 0.0 if below broker minimum
    val exactLots: Double,           // raw calculated lot size = Risk / (SL pips * pip value)
    val calculatedLots3Dec: Double,  // exact lot size formatted to 3 decimals (floored, e.g. 0.004)
    val isBelowMinimum: Boolean,     // true when exactLots < 0.01 broker minimum
    val minLotRiskAmount: Double,    // actual risk amount if placing broker minimum 0.01 lot
    val minLotRiskPercent: Double,   // actual risk % if placing broker minimum 0.01 lot
    val units: Long,
    val standardLots: Int,
    val miniLots: Int,
    val microLots: Int,
    val targetRiskAmount: Double,
    val actualRiskAmount: Double,
    val actualRiskPercent: Double,
    val stopLossPips: Double,
    val pipValuePerStandardLot: Double,
    val pipValueForPosition: Double,
    val estimatedMargin: Double,
    val takeProfitPips: Double? = null,
    val rewardAmount: Double? = null,
    val riskRewardRatio: Double? = null,
    val exceedsDailyLimit: Boolean = false,
)

data class MarketSessionInfo(
    val name: String,
    val code: String,
    val isOpen: Boolean,
    val hoursUtc: String,
)

data class FxRatesSnapshot(
    val usdRates: Map<String, Double>,
    val updatedAtMillis: Long,
    val source: String, // "Frankfurter Live" or "Cached Reference" or "Default Reference"
    val isLive: Boolean,
)

data class CalculationLogItem(
    val id: Long,
    val pairSymbol: String,
    val direction: String,
    val accountBalance: Double,
    val accountCurrency: String,
    val riskPercent: Double,
    val stopLossPips: Double,
    val entryPrice: Double?,
    val stopLossPrice: Double?,
    val takeProfitPrice: Double?,
    val recommendedLots: Double,
    val riskAmount: Double,
    val riskRewardRatio: Double?,
    val createdAtMillis: Long,
)

object PairCatalog {
    val all: List<CurrencyPair> = listOf(
        CurrencyPair("EUR/USD", "EUR", "USD", "Euro / US Dollar", "Major", 0.0001, 5, 100_000.0, 1.08420, 0.2),
        CurrencyPair("GBP/USD", "GBP", "USD", "British Pound / US Dollar", "Major", 0.0001, 5, 100_000.0, 1.26840, 0.4),
        CurrencyPair("USD/JPY", "USD", "JPY", "US Dollar / Japanese Yen", "Major", 0.01, 3, 100_000.0, 154.320, 0.3),
        CurrencyPair("USD/CHF", "USD", "CHF", "US Dollar / Swiss Franc", "Major", 0.0001, 5, 100_000.0, 0.88610, 0.5),
        CurrencyPair("AUD/USD", "AUD", "USD", "Australian Dollar / US Dollar", "Major", 0.0001, 5, 100_000.0, 0.65480, 0.4),
        CurrencyPair("USD/CAD", "USD", "CAD", "US Dollar / Canadian Dollar", "Major", 0.0001, 5, 100_000.0, 1.39450, 0.5),
        CurrencyPair("NZD/USD", "NZD", "USD", "New Zealand Dollar / US Dollar", "Major", 0.0001, 5, 100_000.0, 0.58920, 0.7),
        CurrencyPair("EUR/GBP", "EUR", "GBP", "Euro / British Pound", "Cross", 0.0001, 5, 100_000.0, 0.85470, 0.6),
        CurrencyPair("EUR/JPY", "EUR", "JPY", "Euro / Japanese Yen", "Cross", 0.01, 3, 100_000.0, 167.310, 0.8),
        CurrencyPair("GBP/JPY", "GBP", "JPY", "British Pound / Japanese Yen", "Cross", 0.01, 3, 100_000.0, 195.740, 1.1),
        CurrencyPair("AUD/JPY", "AUD", "JPY", "Australian Dollar / Japanese Yen", "Cross", 0.01, 3, 100_000.0, 101.050, 0.9),
        CurrencyPair("XAU/USD", "XAU", "USD", "Gold Spot / US Dollar", "Metal", 0.10, 2, 100.0, 2658.40, 1.8),
    )

    val defaultUsdRates: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "EUR" to 0.9223,
        "GBP" to 0.7884,
        "JPY" to 154.32,
        "CHF" to 0.8861,
        "AUD" to 1.5272,
        "CAD" to 1.3945,
        "NZD" to 1.6972,
        "XAU" to 1.0 / 2658.40,
    )

    val tickerPairs: List<String> = listOf("EUR/USD", "GBP/USD", "USD/JPY", "AUD/USD", "USD/CHF", "USD/CAD", "XAU/USD")

    fun find(symbol: String): CurrencyPair = all.firstOrNull { it.symbol == symbol } ?: all.first()
}

object SignalCatalog {
    val activeSignals: List<ForexSignal> = listOf(
        ForexSignal(
            id = "sig_eurusd_01",
            pairSymbol = "EUR/USD",
            direction = SignalDirection.BUY,
            status = SignalStatus.ACTIVE,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A_PLUS,
            entryPrice = 1.08350,
            stopLoss = 1.08110,
            takeProfit1 = 1.08680,
            takeProfit2 = 1.08940,
            takeProfit3 = 1.09280,
            publishedLabel = "18m ago",
            sessionTag = "London / NY",
            confluences = listOf("H4 Demand Zone", "Bullish BOS", "RSI Divergence", "London Liquidity Sweep"),
            analystNote = "Price swept Asian session lows into the H4 institutional demand block and closed back above 1.0830 with strong buyer absorption. Favor partial lock at TP1 and trail stop to breakeven.",
        ),
        ForexSignal(
            id = "sig_gbpjpy_02",
            pairSymbol = "GBP/JPY",
            direction = SignalDirection.SELL,
            status = SignalStatus.ACTIVE,
            timeframe = Timeframe.H1,
            grade = ConfidenceGrade.A,
            entryPrice = 195.880,
            stopLoss = 196.260,
            takeProfit1 = 195.300,
            takeProfit2 = 194.820,
            takeProfit3 = 194.150,
            publishedLabel = "42m ago",
            sessionTag = "London",
            confluences = listOf("Bearish Supply Flip", "Equal Highs Sweep", "50 EMA Rejection", "D1 Structure Cap"),
            analystNote = "Rejection wick above 196.10 cleared resting buy stops. Momentum turned lower on H1 close. Keep tight position sizing due to wider JPY cross ATR volatility.",
        ),
        ForexSignal(
            id = "sig_xauusd_03",
            pairSymbol = "XAU/USD",
            direction = SignalDirection.BUY,
            status = SignalStatus.PENDING,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A_PLUS,
            entryPrice = 2648.50,
            stopLoss = 2639.00,
            takeProfit1 = 2664.00,
            takeProfit2 = 2678.00,
            takeProfit3 = 2696.00,
            publishedLabel = "1h ago",
            sessionTag = "NY Open",
            confluences = listOf("Fib 0.618 Pullback", "Higher-Low Trendline", "Order Block Retest"),
            analystNote = "Waiting for clean limit fill inside the 2647–2650 discount zone. Do not chase above 2655; protect capital strictly with a 95-pip ($9.50) stop.",
        ),
        ForexSignal(
            id = "sig_usdjpy_04",
            pairSymbol = "USD/JPY",
            direction = SignalDirection.SELL,
            status = SignalStatus.HIT_TP1,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A,
            entryPrice = 154.780,
            stopLoss = 155.120,
            takeProfit1 = 154.220,
            takeProfit2 = 153.680,
            takeProfit3 = 153.100,
            publishedLabel = "3h ago",
            sessionTag = "Tokyo / London",
            confluences = listOf("Double Top", "Lower High H1", "Yield Spread Fade"),
            analystNote = "TP1 secured for +56 pips. Move remaining runner stop to entry (154.780) and let TP2/TP3 develop through the New York session.",
        ),
        ForexSignal(
            id = "sig_gbpusd_05",
            pairSymbol = "GBP/USD",
            direction = SignalDirection.BUY,
            status = SignalStatus.ACTIVE,
            timeframe = Timeframe.H1,
            grade = ConfidenceGrade.B_PLUS,
            entryPrice = 1.26720,
            stopLoss = 1.26460,
            takeProfit1 = 1.27120,
            takeProfit2 = 1.27480,
            takeProfit3 = 1.27900,
            publishedLabel = "2h ago",
            sessionTag = "London",
            confluences = listOf("VWAP Reclaim", "Session Open Support", "Bullish Engulfing"),
            analystNote = "Steady bullish continuation above London open VWAP. Watch 1.2712 intraday resistance for first partial take-profit.",
        ),
        ForexSignal(
            id = "sig_audusd_06",
            pairSymbol = "AUD/USD",
            direction = SignalDirection.SELL,
            status = SignalStatus.PENDING,
            timeframe = Timeframe.D1,
            grade = ConfidenceGrade.A,
            entryPrice = 0.65820,
            stopLoss = 0.66120,
            takeProfit1 = 0.65340,
            takeProfit2 = 0.64920,
            takeProfit3 = 0.64400,
            publishedLabel = "4h ago",
            sessionTag = "Sydney / NY",
            confluences = listOf("Daily Bearish FVG", "200 EMA Ceiling", "USD Strength Bias"),
            analystNote = "Limit sell resting at the daily fair value gap midpoint. Invalidation cleanly above the prior swing high at 0.66120.",
        ),
        ForexSignal(
            id = "sig_usdcad_07",
            pairSymbol = "USD/CAD",
            direction = SignalDirection.BUY,
            status = SignalStatus.ACTIVE,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.B_PLUS,
            entryPrice = 1.39240,
            stopLoss = 1.38950,
            takeProfit1 = 1.39680,
            takeProfit2 = 1.40080,
            takeProfit3 = 1.40500,
            publishedLabel = "5h ago",
            sessionTag = "New York",
            confluences = listOf("Ascending Channel", "Break & Retest", "Oil Softness"),
            analystNote = "Clean structural retest of 1.3920 breakout level. Solid 1:2.9 target to TP2 with disciplined downside protection.",
        ),
    )

    val closedSignals: List<ForexSignal> = listOf(
        ForexSignal(
            id = "cls_01",
            pairSymbol = "EUR/USD",
            direction = SignalDirection.BUY,
            status = SignalStatus.HIT_TP2,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A_PLUS,
            entryPrice = 1.07620,
            stopLoss = 1.07380,
            takeProfit1 = 1.07960,
            takeProfit2 = 1.08280,
            takeProfit3 = 1.08600,
            publishedLabel = "Closed",
            sessionTag = "London",
            confluences = listOf("H4 Demand Zone", "BOS"),
            analystNote = "Clean expansion into London close.",
            outcomePips = 66.0,
            outcomeRR = 2.75,
            closedDateLabel = "2d ago",
        ),
        ForexSignal(
            id = "cls_02",
            pairSymbol = "USD/CHF",
            direction = SignalDirection.SELL,
            status = SignalStatus.HIT_TP1,
            timeframe = Timeframe.H1,
            grade = ConfidenceGrade.A,
            entryPrice = 0.89140,
            stopLoss = 0.89360,
            takeProfit1 = 0.88780,
            takeProfit2 = 0.88500,
            takeProfit3 = 0.88200,
            publishedLabel = "Closed",
            sessionTag = "London",
            confluences = listOf("Supply Sweep", "RSI Overbought"),
            analystNote = "Secured TP1 before FOMC minutes.",
            outcomePips = 36.0,
            outcomeRR = 1.64,
            closedDateLabel = "3d ago",
        ),
        ForexSignal(
            id = "cls_03",
            pairSymbol = "GBP/JPY",
            direction = SignalDirection.BUY,
            status = SignalStatus.STOPPED,
            timeframe = Timeframe.H1,
            grade = ConfidenceGrade.B_PLUS,
            entryPrice = 196.420,
            stopLoss = 196.080,
            takeProfit1 = 196.980,
            takeProfit2 = 197.450,
            takeProfit3 = 197.900,
            publishedLabel = "Closed",
            sessionTag = "Tokyo",
            confluences = listOf("Range Breakout"),
            analystNote = "Stopped strictly at -1.0R on Tokyo reversal. Risk stayed capped.",
            outcomePips = -34.0,
            outcomeRR = -1.0,
            closedDateLabel = "4d ago",
        ),
        ForexSignal(
            id = "cls_04",
            pairSymbol = "XAU/USD",
            direction = SignalDirection.BUY,
            status = SignalStatus.HIT_TP3,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A_PLUS,
            entryPrice = 2624.00,
            stopLoss = 2615.00,
            takeProfit1 = 2639.00,
            takeProfit2 = 2652.00,
            takeProfit3 = 2668.00,
            publishedLabel = "Closed",
            sessionTag = "New York",
            confluences = listOf("Institutional Accumulation", "Fib 0.618"),
            analystNote = "Full target run on softer US yields.",
            outcomePips = 440.0,
            outcomeRR = 4.89,
            closedDateLabel = "6d ago",
        ),
        ForexSignal(
            id = "cls_05",
            pairSymbol = "AUD/JPY",
            direction = SignalDirection.SELL,
            status = SignalStatus.HIT_TP2,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.A,
            entryPrice = 102.180,
            stopLoss = 102.520,
            takeProfit1 = 101.660,
            takeProfit2 = 101.240,
            takeProfit3 = 100.800,
            publishedLabel = "Closed",
            sessionTag = "Sydney / London",
            confluences = listOf("Trendline Break", "Bearish Engulfing"),
            analystNote = "Smooth risk-off slide into TP2.",
            outcomePips = 94.0,
            outcomeRR = 2.76,
            closedDateLabel = "8d ago",
        ),
        ForexSignal(
            id = "cls_06",
            pairSymbol = "EUR/GBP",
            direction = SignalDirection.SELL,
            status = SignalStatus.STOPPED,
            timeframe = Timeframe.H4,
            grade = ConfidenceGrade.B_PLUS,
            entryPrice = 0.85820,
            stopLoss = 0.86020,
            takeProfit1 = 0.85480,
            takeProfit2 = 0.85200,
            takeProfit3 = 0.84950,
            publishedLabel = "Closed",
            sessionTag = "London",
            confluences = listOf("Channel Top"),
            analystNote = "Invalidated cleanly at stop loss (-1R).",
            outcomePips = -20.0,
            outcomeRR = -1.0,
            closedDateLabel = "10d ago",
        ),
        ForexSignal(
            id = "cls_07",
            pairSymbol = "NZD/USD",
            direction = SignalDirection.SELL,
            status = SignalStatus.HIT_TP2,
            timeframe = Timeframe.D1,
            grade = ConfidenceGrade.A,
            entryPrice = 0.59640,
            stopLoss = 0.59920,
            takeProfit1 = 0.59200,
            takeProfit2 = 0.58880,
            takeProfit3 = 0.58500,
            publishedLabel = "Closed",
            sessionTag = "New York",
            confluences = listOf("D1 Supply", "USD Momentum"),
            analystNote = "Textbook swing delivery across 3 sessions.",
            outcomePips = 76.0,
            outcomeRR = 2.71,
            closedDateLabel = "12d ago",
        ),
    )

    val allById: Map<String, ForexSignal> = (activeSignals + closedSignals).associateBy { it.id }
}
