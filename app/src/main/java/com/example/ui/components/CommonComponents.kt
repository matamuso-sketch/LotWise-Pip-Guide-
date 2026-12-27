package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.LotSizeEngine
import com.example.model.CurrencyPair
import com.example.model.ForexSignal
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.ui.theme.LotWiseMonoStyles
import com.example.ui.theme.LotWiseThemeTokens
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val CurrencyAccentMap = mapOf(
    "EUR" to Color(0xFF2B6CB0),
    "USD" to Color(0xFF0F766E),
    "GBP" to Color(0xFF7C3AED),
    "JPY" to Color(0xFFBE123C),
    "CHF" to Color(0xFFDC2626),
    "AUD" to Color(0xFF0369A1),
    "CAD" to Color(0xFFB91C1C),
    "NZD" to Color(0xFF1E3A8A),
    "XAU" to Color(0xFFD97706),
)

@Composable
fun PairMonogramBadge(
    pair: CurrencyPair,
    modifier: Modifier = Modifier,
) {
    val baseColor = CurrencyAccentMap[pair.base] ?: MaterialTheme.colorScheme.primary
    val quoteColor = CurrencyAccentMap[pair.quote] ?: MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier.width(46.dp).height(30.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(baseColor.copy(alpha = 0.24f))
                .border(1.5.dp, baseColor.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (pair.base == "XAU") "AU" else pair.base.take(2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = 18.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(quoteColor.copy(alpha = 0.26f))
                .border(1.5.dp, quoteColor.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = pair.quote.take(2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun DirectionPill(
    direction: SignalDirection,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val isBuy = direction == SignalDirection.BUY
    val tint = if (isBuy) colors.buy else colors.sell
    val bg = if (isBuy) colors.buyContainer else colors.sellContainer
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (isBuy) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                contentDescription = direction.label,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = direction.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
            )
        }
    }
}

@Composable
fun StatusPill(
    status: SignalStatus,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val (tint, bg) = when (status) {
        SignalStatus.ACTIVE -> colors.buy to colors.buyContainer
        SignalStatus.PENDING -> colors.caution to colors.cautionContainer
        SignalStatus.HIT_TP1 -> colors.info to colors.infoContainer
        SignalStatus.HIT_TP2, SignalStatus.HIT_TP3 -> colors.buy to colors.buyContainer
        SignalStatus.STOPPED -> colors.sell to colors.sellContainer
        SignalStatus.CANCELLED -> colors.textTertiary to colors.cardElevated
    }
    Surface(
        modifier = modifier,
        color = bg.copy(alpha = 0.75f),
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
            )
        }
    }
}

@Composable
fun MiniPriceLadder(
    signal: ForexSignal,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val minPrice = min(signal.stopLoss, min(signal.entryPrice, signal.takeProfit2))
        val maxPrice = max(signal.stopLoss, max(signal.entryPrice, signal.takeProfit2))
        val span = (maxPrice - minPrice).coerceAtLeast(0.00001)

        fun xFor(price: Double): Float = (((price - minPrice) / span).toFloat()).coerceIn(0f, 1f) * size.width

        val slX = xFor(signal.stopLoss)
        val entryX = xFor(signal.entryPrice)
        val tp1X = xFor(signal.takeProfit1)
        val tp2X = xFor(signal.takeProfit2)

        val trackY = size.height / 2f
        val trackHeight = 4.dp.toPx()

        // Base track
        drawRoundRect(
            color = colors.border,
            topLeft = Offset(0f, trackY - trackHeight / 2f),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
        )

        // Risk segment (SL -> Entry)
        val riskStart = min(slX, entryX)
        val riskWidth = abs(entryX - slX).coerceAtLeast(2f)
        drawRoundRect(
            color = colors.sell.copy(alpha = 0.78f),
            topLeft = Offset(riskStart, trackY - trackHeight / 2f),
            size = Size(riskWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
        )

        // Reward segment (Entry -> TP2)
        val rewStart = min(entryX, tp2X)
        val rewWidth = abs(tp2X - entryX).coerceAtLeast(2f)
        drawRoundRect(
            color = colors.buy.copy(alpha = 0.85f),
            topLeft = Offset(rewStart, trackY - trackHeight / 2f),
            size = Size(rewWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
        )

        // TP1 tick
        drawCircle(
            color = colors.buy,
            radius = 3.dp.toPx(),
            center = Offset(tp1X, trackY),
        )

        // Entry diamond/dot
        drawCircle(
            color = Color.White,
            radius = 4.dp.toPx(),
            center = Offset(entryX, trackY),
        )
        drawCircle(
            color = colors.info,
            radius = 2.5.dp.toPx(),
            center = Offset(entryX, trackY),
        )
    }
}

@Composable
fun SignalChartCanvas(
    signal: ForexSignal,
    pair: CurrencyPair,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val labelStyle = LotWiseMonoStyles.Micro.copy(fontSize = 10.sp)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainer

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(surfaceBg),
    ) {
        val rightLabelWidth = 74.dp.toPx()
        val plotLeft = 12.dp.toPx()
        val plotRight = size.width - rightLabelWidth - 8.dp.toPx()
        val plotTop = 18.dp.toPx()
        val plotBottom = size.height - 18.dp.toPx()
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(40f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(40f)

        val levels = listOf(signal.stopLoss, signal.entryPrice, signal.takeProfit1, signal.takeProfit2, signal.takeProfit3)
        val rawMin = levels.minOrNull() ?: signal.stopLoss
        val rawMax = levels.maxOrNull() ?: signal.takeProfit2
        val pad = (rawMax - rawMin) * 0.14
        val minP = rawMin - pad
        val maxP = rawMax + pad
        val span = (maxP - minP).coerceAtLeast(pair.pipSize * 5)

        fun yFor(price: Double): Float {
            val frac = ((price - minP) / span).toFloat()
            return plotBottom - (frac * plotHeight)
        }

        // Subtle grid lines
        val gridRows = 4
        for (i in 0..gridRows) {
            val y = plotTop + (plotHeight * i / gridRows)
            drawLine(
                color = colors.border.copy(alpha = 0.45f),
                start = Offset(plotLeft, y),
                end = Offset(plotRight, y),
                strokeWidth = 1f,
            )
        }

        // Shaded risk zone (SL <-> Entry)
        val ySl = yFor(signal.stopLoss)
        val yEntry = yFor(signal.entryPrice)
        val yTp1 = yFor(signal.takeProfit1)
        val yTp2 = yFor(signal.takeProfit2)
        val yTp3 = yFor(signal.takeProfit3)

        drawRect(
            color = colors.sell.copy(alpha = 0.10f),
            topLeft = Offset(plotLeft, min(ySl, yEntry)),
            size = Size(plotWidth, abs(ySl - yEntry)),
        )
        drawRect(
            color = colors.buy.copy(alpha = 0.09f),
            topLeft = Offset(plotLeft, min(yEntry, yTp3)),
            size = Size(plotWidth, abs(yTp3 - yEntry)),
        )

        // Illustrative price-action candlesticks leading into Entry price
        val candleCount = 22
        val step = (plotWidth * 0.72f) / candleCount
        val seed = signal.id.hashCode()
        var current = if (signal.direction == SignalDirection.BUY) {
            signal.entryPrice - (signal.entryPrice - signal.stopLoss) * 0.45
        } else {
            signal.entryPrice + (signal.stopLoss - signal.entryPrice) * 0.45
        }
        val bodyHalf = (step * 0.30f).coerceAtLeast(2f)

        for (i in 0 until candleCount) {
            val t = i.toFloat() / (candleCount - 1).coerceAtLeast(1)
            val wave = sin((i + (seed % 7)) * 0.85) * pair.pipSize * 4.5
            val target = current + (signal.entryPrice - current) * (0.14 + t * 0.22) + wave * 0.35
            val open = current
            val close = if (i == candleCount - 1) signal.entryPrice else target
            val wickUp = abs(sin((i * 2.1 + seed))) * pair.pipSize * 3.8
            val wickDown = abs(sin((i * 1.6 + seed * 0.3))) * pair.pipSize * 3.5
            val high = max(open, close) + wickUp
            val low = min(open, close) - wickDown

            val cx = plotLeft + i * step + step / 2f
            val isBull = close >= open
            val cColor = if (isBull) colors.buy.copy(alpha = 0.88f) else colors.sell.copy(alpha = 0.85f)

            drawLine(
                color = cColor,
                start = Offset(cx, yFor(high).coerceIn(plotTop, plotBottom)),
                end = Offset(cx, yFor(low).coerceIn(plotTop, plotBottom)),
                strokeWidth = 1.4.dp.toPx(),
            )
            val topY = min(yFor(open), yFor(close)).coerceIn(plotTop, plotBottom)
            val botY = max(yFor(open), yFor(close)).coerceIn(plotTop, plotBottom)
            drawRoundRect(
                color = cColor,
                topLeft = Offset(cx - bodyHalf, topY),
                size = Size(bodyHalf * 2f, (botY - topY).coerceAtLeast(2.dp.toPx())),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            )
            current = close
        }

        // Projected path from Entry toward TP2
        val entryEndX = plotLeft + candleCount * step
        val path = Path().apply {
            moveTo(entryEndX, yEntry)
            lineTo(plotRight, yTp2)
        }
        drawPath(
            path = path,
            color = colors.buy.copy(alpha = 0.5f),
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            ),
        )

        // Draw horizontal dashed lines + right axis pills
        fun drawLevel(price: Double, tag: String, color: Color, dashed: Boolean) {
            val y = yFor(price).coerceIn(plotTop, plotBottom)
            drawLine(
                color = color.copy(alpha = if (dashed) 0.78f else 0.95f),
                start = Offset(plotLeft, y),
                end = Offset(plotRight + 4.dp.toPx(), y),
                strokeWidth = if (dashed) 1.2.dp.toPx() else 1.8.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 7f)) else null,
            )
            val labelText = "$tag ${LotSizeEngine.formatPrice(pair, price)}"
            val measured = textMeasurer.measure(
                text = labelText,
                style = labelStyle.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
            )
            val pillW = rightLabelWidth
            val pillH = 17.dp.toPx()
            val pillX = size.width - pillW - 4.dp.toPx()
            val pillY = (y - pillH / 2f).coerceIn(2.dp.toPx(), size.height - pillH - 2.dp.toPx())
            drawRoundRect(
                color = color.copy(alpha = 0.92f),
                topLeft = Offset(pillX, pillY),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    pillX + 5.dp.toPx(),
                    pillY + (pillH - measured.size.height) / 2f,
                ),
            )
        }

        drawLevel(signal.takeProfit3, "TP3", colors.buy.copy(alpha = 0.75f), dashed = true)
        drawLevel(signal.takeProfit2, "TP2", colors.buy, dashed = true)
        drawLevel(signal.takeProfit1, "TP1", colors.buy.copy(alpha = 0.85f), dashed = true)
        drawLevel(signal.entryPrice, "EN", colors.info, dashed = false)
        drawLevel(signal.stopLoss, "SL", colors.sell, dashed = false)
    }
}

@Composable
fun RiskRewardBarCanvas(
    riskAmount: Double,
    rewardAmount: Double,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        val total = (riskAmount + rewardAmount).coerceAtLeast(1.0)
        val riskFrac = (riskAmount / total).toFloat().coerceIn(0.08f, 0.92f)
        val gap = 4.dp.toPx()
        val riskW = (size.width * riskFrac - gap / 2f).coerceAtLeast(4f)
        val rewardW = (size.width - riskW - gap).coerceAtLeast(4f)

        drawRoundRect(
            color = colors.sell,
            topLeft = Offset(0f, 0f),
            size = Size(riskW, size.height),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        drawRoundRect(
            color = colors.buy,
            topLeft = Offset(riskW + gap, 0f),
            size = Size(rewardW, size.height),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
    }
}

@Composable
fun EquityCurveCanvas(
    cumulativeR: List<Double>,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    if (cumulativeR.size < 2) return

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp),
    ) {
        val padTop = 14.dp.toPx()
        val padBot = 14.dp.toPx()
        val plotH = (size.height - padTop - padBot).coerceAtLeast(10f)
        val minVal = min(0.0, cumulativeR.minOrNull() ?: 0.0)
        val maxVal = max(1.0, cumulativeR.maxOrNull() ?: 1.0)
        val span = (maxVal - minVal).coerceAtLeast(0.5)

        fun yFor(v: Double): Float = size.height - padBot - (((v - minVal) / span).toFloat() * plotH)

        // Zero baseline
        val zeroY = yFor(0.0)
        drawLine(
            color = colors.borderStrong,
            start = Offset(0f, zeroY),
            end = Offset(size.width, zeroY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
        )

        val stepX = size.width / (cumulativeR.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        cumulativeR.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = yFor(value)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        val curveColor = if ((cumulativeR.lastOrNull() ?: 0.0) >= 0.0) colors.buy else colors.sell
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(curveColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = curveColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )

        cumulativeR.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = yFor(value)
            drawCircle(color = curveColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun SessionStatusPill(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LotWiseThemeTokens.colors
    val isOverlap = label.contains("Overlap")
    val isWeekend = label.contains("Weekend")
    val tint = when {
        isOverlap -> colors.buy
        isWeekend -> colors.textTertiary
        else -> colors.info
    }
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (isWeekend) Icons.Rounded.Schedule else Icons.Rounded.Bolt,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_state_1798282459946)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = R.drawable.img_empty_state_1798282459946,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, LotWiseThemeTokens.colors.border, RoundedCornerShape(24.dp)),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(4.dp))
            action()
        }
    }
}

@Composable
fun TerminalHeroBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_terminal_hero_1798282458384)
    } else {
        null
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, LotWiseThemeTokens.colors.border, RoundedCornerShape(20.dp)),
    ) {
        AsyncImage(
            model = R.drawable.img_terminal_hero_1798282458384,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize(),
            alpha = if (LotWiseThemeTokens.colors.isDark) 0.55f else 0.10f,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = if (LotWiseThemeTokens.colors.isDark) {
                            listOf(
                                Color(0xCC0A0F14),
                                Color(0x99101A24),
                            )
                        } else {
                            listOf(
                                Color(0xEEFFFFFF),
                                Color(0xDDEAF3F0),
                            )
                        },
                    ),
                ),
        )
        content()
    }
}
