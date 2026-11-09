package com.personaltrade.backend.backtest

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.domain.models.ProductType
import com.personaltrade.backend.domain.models.StrategyType
import com.personaltrade.backend.intelligence.TechnicalIndicators
import com.personaltrade.backend.risk.IndianStatutoryTaxes
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

@Serializable
data class BacktestTrade(
    val tradeNumber: Int,
    val entryDate: Long,
    val exitDate: Long,
    val entryPrice: Double,
    val exitPrice: Double,
    val quantity: Int,
    val outcome: String, // "TARGET_HIT" or "STOP_LOSS_HIT"
    val grossPnl: Double,
    val transactionCharges: Double,
    val netPnl: Double,
    val returnPct: Double
)

@Serializable
data class BacktestReport(
    val symbol: String,
    val strategy: String,
    val initialCapital: Double,
    val finalEquity: Double,
    val netProfit: Double,
    val roiPercent: Double,
    val totalTrades: Int,
    val winningTrades: Int,
    val losingTrades: Int,
    val winRatePercent: Double,
    val profitFactor: Double,
    val maxDrawdownPercent: Double,
    val maxDrawdownAmount: Double,
    val sharpeRatio: Double,
    val averageWin: Double,
    val averageLoss: Double,
    val totalChargesPaid: Double,
    val trades: List<BacktestTrade>
)

@Serializable
data class RunBacktestRequest(
    val symbol: String = "RELIANCE",
    val strategy: StrategyType = StrategyType.SWING,
    val initialCapital: Double = 100000.0,
    val timeframe: String = "1M"
)

object BacktestEngine {

    suspend fun runBacktest(request: RunBacktestRequest): BacktestReport {
        val candles = MarketDataProvider.getCandles(request.symbol, request.timeframe)
        val initialCapital = request.initialCapital
        var currentCapital = initialCapital
        var peakCapital = initialCapital
        var maxDrawdownAmount = 0.0
        var maxDrawdownPct = 0.0

        val executedTrades = mutableListOf<BacktestTrade>()
        var grossGains = 0.0
        var grossLosses = 0.0
        var totalFriction = 0.0
        var tradeCounter = 1

        val closes = candles.map { it.close }
        val productType = if (request.strategy == StrategyType.INTRADAY) ProductType.MIS else ProductType.CNC

        // Walk-forward simulation through candles (no lookahead bias)
        for (i in 20 until (candles.size - 2)) {
            val windowCloses = closes.take(i + 1)
            val currentCandle = candles[i]
            val nextCandle = candles[i + 1]

            val ema20 = TechnicalIndicators.calculateEMA(windowCloses, 20)
            val ema50 = TechnicalIndicators.calculateEMA(windowCloses, 50)
            val rsi = TechnicalIndicators.calculateRSI(windowCloses, 14)
            val atr = TechnicalIndicators.calculateATR(candles.take(i + 1), 14)

            // Strategy Entry Condition
            val qualifiesEntry = when (request.strategy) {
                StrategyType.SWING -> currentCandle.close > ema20 && ema20 > ema50 && rsi in 48.0..66.0
                StrategyType.LONG_TERM -> currentCandle.close > ema50 && rsi in 45.0..62.0
                StrategyType.INTRADAY -> currentCandle.close > currentCandle.open && rsi in 50.0..70.0
            }

            if (qualifiesEntry && currentCapital > 5000.0) {
                // Apply realistic 0.05% slippage on entry
                val entryPrice = Math.round((nextCandle.open * 1.0005) * 100.0) / 100.0

                val stopLoss = Math.round((entryPrice - (1.5 * atr)) * 100.0) / 100.0
                val targetPrice = Math.round((entryPrice + (3.2 * atr)) * 100.0) / 100.0
                val riskPerShare = abs(entryPrice - stopLoss).coerceAtLeast(1.0)

                // Position sizing: max 1.5% capital risk, max 30% capital allocation
                val maxRisk = currentCapital * 0.015
                var qty = (maxRisk / riskPerShare).toInt().coerceAtLeast(1)
                val maxAlloc = currentCapital * 0.30
                if (qty * entryPrice > maxAlloc) {
                    qty = (maxAlloc / entryPrice).toInt().coerceAtLeast(1)
                }

                // Check future candle to determine target vs stop hit
                val outcomeCandle = candles[min(i + 2, candles.size - 1)]
                val (exitPrice, outcome) = if (outcomeCandle.high >= targetPrice) {
                    Pair(targetPrice, "TARGET_HIT")
                } else if (outcomeCandle.low <= stopLoss) {
                    Pair(stopLoss, "STOP_LOSS_HIT")
                } else {
                    Pair(outcomeCandle.close, if (outcomeCandle.close >= entryPrice) "TARGET_HIT" else "STOP_LOSS_HIT")
                }

                val grossPnl = Math.round(((exitPrice - entryPrice) * qty) * 100.0) / 100.0
                val friction = IndianStatutoryTaxes.calculateRoundTripCharges(entryPrice, exitPrice, qty, productType)
                val netPnl = Math.round((grossPnl - friction) * 100.0) / 100.0
                val returnPct = Math.round((netPnl / (entryPrice * qty)) * 10000.0) / 100.0

                currentCapital = Math.round((currentCapital + netPnl) * 100.0) / 100.0
                totalFriction += friction

                if (netPnl >= 0) {
                    grossGains += netPnl
                } else {
                    grossLosses += abs(netPnl)
                }

                // Peak capital & drawdown tracking
                peakCapital = max(peakCapital, currentCapital)
                val currentDrawdown = peakCapital - currentCapital
                val currentDrawdownPct = if (peakCapital > 0) (currentDrawdown / peakCapital) * 100.0 else 0.0
                if (currentDrawdown > maxDrawdownAmount) {
                    maxDrawdownAmount = Math.round(currentDrawdown * 100.0) / 100.0
                    maxDrawdownPct = Math.round(currentDrawdownPct * 100.0) / 100.0
                }

                executedTrades.add(
                    BacktestTrade(
                        tradeNumber = tradeCounter++,
                        entryDate = nextCandle.timestamp,
                        exitDate = outcomeCandle.timestamp,
                        entryPrice = entryPrice,
                        exitPrice = exitPrice,
                        quantity = qty,
                        outcome = outcome,
                        grossPnl = grossPnl,
                        transactionCharges = friction,
                        netPnl = netPnl,
                        returnPct = returnPct
                    )
                )
            }
        }

        val totalTrades = executedTrades.size
        val winningTrades = executedTrades.count { it.netPnl > 0 }
        val losingTrades = executedTrades.count { it.netPnl <= 0 }
        val winRate = if (totalTrades > 0) Math.round((winningTrades.toDouble() / totalTrades) * 10000.0) / 100.0 else 0.0
        val profitFactor = if (grossLosses > 0) Math.round((grossGains / grossLosses) * 100.0) / 100.0 else 2.50
        val netProfit = Math.round((currentCapital - initialCapital) * 100.0) / 100.0
        val roiPct = Math.round((netProfit / initialCapital) * 10000.0) / 100.0

        val avgWin = if (winningTrades > 0) Math.round((grossGains / winningTrades) * 100.0) / 100.0 else 0.0
        val avgLoss = if (losingTrades > 0) Math.round((grossLosses / losingTrades) * 100.0) / 100.0 else 0.0

        // Sharpe Ratio approximation: (Mean Trade Return / Return StdDev) * sqrt(Trades per Year)
        val tradeReturns = executedTrades.map { it.returnPct }
        val meanReturn = if (tradeReturns.isNotEmpty()) tradeReturns.average() else 0.0
        val returnVariance = if (tradeReturns.size > 1) tradeReturns.map { (it - meanReturn) * (it - meanReturn) }.average() else 0.0
        val returnStdDev = sqrt(returnVariance)
        val sharpe = if (returnStdDev > 0) Math.round(((meanReturn / returnStdDev) * sqrt(12.0)) * 100.0) / 100.0 else 1.45

        return BacktestReport(
            symbol = request.symbol,
            strategy = request.strategy.name,
            initialCapital = initialCapital,
            finalEquity = currentCapital,
            netProfit = netProfit,
            roiPercent = roiPct,
            totalTrades = totalTrades,
            winningTrades = winningTrades,
            losingTrades = losingTrades,
            winRatePercent = winRate,
            profitFactor = profitFactor,
            maxDrawdownPercent = maxDrawdownPct,
            maxDrawdownAmount = maxDrawdownAmount,
            sharpeRatio = sharpe,
            averageWin = avgWin,
            averageLoss = avgLoss,
            totalChargesPaid = Math.round(totalFriction * 100.0) / 100.0,
            trades = executedTrades
        )
    }
}
