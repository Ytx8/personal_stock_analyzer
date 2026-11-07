package com.personaltrade.backend.intelligence

import com.personaltrade.backend.domain.models.Candle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class MacdResult(
    val macdLine: Double,
    val signalLine: Double,
    val histogram: Double,
    val isBullishCrossover: Boolean
)

data class BollingerBandsResult(
    val middleBand: Double, // 20 SMA
    val upperBand: Double,  // SMA + 2 * stdDev
    val lowerBand: Double,  // SMA - 2 * stdDev
    val bandwidth: Double,
    val isBandExpanding: Boolean
)

data class PivotLevels(
    val pivot: Double,
    val r1: Double,
    val r2: Double,
    val s1: Double,
    val s2: Double
)

object TechnicalIndicators {

    /**
     * Simple Moving Average (SMA)
     */
    fun calculateSMA(prices: List<Double>, period: Int): Double {
        if (prices.size < period || period <= 0) return prices.lastOrNull() ?: 0.0
        val sub = prices.takeLast(period)
        return roundTwoDecimals(sub.average())
    }

    /**
     * Exponential Moving Average (EMA)
     */
    fun calculateEMA(prices: List<Double>, period: Int): Double {
        if (prices.isEmpty() || period <= 0) return 0.0
        if (prices.size <= period) return calculateSMA(prices, prices.size)

        val multiplier = 2.0 / (period + 1.0)
        var ema = prices.take(period).average()

        for (i in period until prices.size) {
            ema = (prices[i] - ema) * multiplier + ema
        }
        return roundTwoDecimals(ema)
    }

    /**
     * Relative Strength Index (RSI - 14 period Wilder's smoothing)
     */
    fun calculateRSI(prices: List<Double>, period: Int = 14): Double {
        if (prices.size <= period) return 50.0

        var gains = 0.0
        var losses = 0.0

        for (i in 1..period) {
            val change = prices[i] - prices[i - 1]
            if (change >= 0) gains += change else losses += abs(change)
        }

        var avgGain = gains / period
        var avgLoss = losses / period

        for (i in (period + 1) until prices.size) {
            val change = prices[i] - prices[i - 1]
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) abs(change) else 0.0

            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
        }

        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        val rsi = 100.0 - (100.0 / (1.0 + rs))
        return roundTwoDecimals(rsi)
    }

    /**
     * Moving Average Convergence Divergence (MACD 12, 26, 9)
     */
    fun calculateMACD(
        prices: List<Double>,
        fastPeriod: Int = 12,
        slowPeriod: Int = 26,
        signalPeriod: Int = 9
    ): MacdResult {
        if (prices.size < slowPeriod) {
            return MacdResult(0.0, 0.0, 0.0, false)
        }

        val fastEma = calculateEMA(prices, fastPeriod)
        val slowEma = calculateEMA(prices, slowPeriod)
        val macdLine = roundTwoDecimals(fastEma - slowEma)

        // Calculate series of MACD values for signal line smoothing
        val macdSeries = mutableListOf<Double>()
        val startIdx = max(0, prices.size - signalPeriod - 5)
        for (i in startIdx..prices.size) {
            val sub = prices.take(i)
            if (sub.size >= slowPeriod) {
                val f = calculateEMA(sub, fastPeriod)
                val s = calculateEMA(sub, slowPeriod)
                macdSeries.add(f - s)
            }
        }

        val signalLine = if (macdSeries.isNotEmpty()) calculateEMA(macdSeries, signalPeriod) else macdLine
        val histogram = roundTwoDecimals(macdLine - signalLine)
        val isBullish = macdLine > signalLine && histogram > 0

        return MacdResult(macdLine, signalLine, histogram, isBullish)
    }

    /**
     * Bollinger Bands (20 period, 2.0 standard deviations)
     */
    fun calculateBollingerBands(prices: List<Double>, period: Int = 20, multiplier: Double = 2.0): BollingerBandsResult {
        if (prices.size < period) {
            val last = prices.lastOrNull() ?: 0.0
            return BollingerBandsResult(last, last, last, 0.0, false)
        }

        val sub = prices.takeLast(period)
        val sma = sub.average()
        val variance = sub.map { (it - sma) * (it - sma) }.average()
        val stdDev = sqrt(variance)

        val upper = roundTwoDecimals(sma + (multiplier * stdDev))
        val lower = roundTwoDecimals(sma - (multiplier * stdDev))
        val middle = roundTwoDecimals(sma)
        val bandwidth = if (middle > 0) roundTwoDecimals(((upper - lower) / middle) * 100.0) else 0.0

        return BollingerBandsResult(
            middleBand = middle,
            upperBand = upper,
            lowerBand = lower,
            bandwidth = bandwidth,
            isBandExpanding = bandwidth > 4.5
        )
    }

    /**
     * Average True Range (ATR - 14 period)
     */
    fun calculateATR(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < 2) return 10.0

        val trueRanges = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val current = candles[i]
            val previous = candles[i - 1]

            val tr1 = current.high - current.low
            val tr2 = abs(current.high - previous.close)
            val tr3 = abs(current.low - previous.close)
            val tr = maxOf(tr1, tr2, tr3)
            trueRanges.add(tr)
        }

        val effectivePeriod = minOf(period, trueRanges.size)
        return roundTwoDecimals(trueRanges.takeLast(effectivePeriod).average())
    }

    /**
     * Volume Weighted Average Price (VWAP)
     */
    fun calculateVWAP(candles: List<Candle>): Double {
        if (candles.isEmpty()) return 0.0
        var cumulativeTurnover = 0.0
        var cumulativeVolume = 0L

        candles.forEach { c ->
            val typicalPrice = (c.high + c.low + c.close) / 3.0
            cumulativeTurnover += typicalPrice * c.volume
            cumulativeVolume += c.volume
        }

        return if (cumulativeVolume > 0) roundTwoDecimals(cumulativeTurnover / cumulativeVolume) else candles.last().close
    }

    /**
     * Standard Floor Pivot Points
     */
    fun calculatePivots(high: Double, low: Double, close: Double): PivotLevels {
        val p = roundTwoDecimals((high + low + close) / 3.0)
        val r1 = roundTwoDecimals((2.0 * p) - low)
        val s1 = roundTwoDecimals((2.0 * p) - high)
        val r2 = roundTwoDecimals(p + (high - low))
        val s2 = roundTwoDecimals(p - (high - low))
        return PivotLevels(p, r1, r2, s1, s2)
    }

    private fun roundTwoDecimals(value: Double): Double {
        return Math.round(value * 100.0) / 100.0
    }
}
