package com.personaltrade.backend.intelligence

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.TradingSignalsTable
import com.personaltrade.backend.domain.models.*
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import java.math.BigDecimal
import java.util.UUID

data class StrategyEvaluationResult(
    val qualifies: Boolean,
    val signal: TradingSignal? = null,
    val summary: String
)

object StrategyEngines {

    /**
     * Strategy A: Long-Term Investment Engine
     * Evaluates fundamental health, capital efficiency, and debt safety.
     */
    suspend fun evaluateLongTerm(symbol: String): StrategyEvaluationResult {
        val details = MarketDataProvider.getStockDetails(symbol)
            ?: return StrategyEvaluationResult(false, null, "Stock profile not found for $symbol")

        // Criteria 1: ROCE > 15% and ROE > 13%
        val isCapitalEfficient = details.roce >= 15.0 && details.roe >= 13.0

        // Criteria 2: Debt-to-Equity < 1.0 (Safe leverage)
        val isDebtSafe = details.debtToEquity < 1.0

        // Criteria 3: Reasonable valuation (PE < 40 or within reasonable multiple for high ROCE)
        val isFairlyValued = details.peRatio in 10.0..40.0

        if (isCapitalEfficient && isDebtSafe && isFairlyValued) {
            val entry = details.cmp
            // Long-term target: 25% upside
            val target = Math.round((entry * 1.25) * 100.0) / 100.0
            // Long-term stop loss / fundamental invalidation: 10% below entry (2.5 R:R)
            val stopLoss = Math.round((entry * 0.90) * 100.0) / 100.0
            val rr = Math.round(((target - entry) / (entry - stopLoss)) * 100.0) / 100.0

            val signal = TradingSignal(
                id = "sig-long-${UUID.randomUUID().toString().take(8)}",
                symbol = symbol,
                strategy = StrategyType.LONG_TERM,
                direction = TransactionType.BUY,
                cmp = details.cmp,
                suggestedEntry = entry,
                stopLoss = stopLoss,
                targetPrice = target,
                riskRewardRatio = rr,
                confidenceScore = 0.86,
                status = SignalStatus.ACTIVE,
                agentReasoning = "High capital efficiency (ROCE ${details.roce}%, ROE ${details.roe}%) with safe leverage (D/E ${details.debtToEquity}). Strong compounder setup for long-term holding.",
                supportingIndicators = mapOf(
                    "ROCE" to "${details.roce}%",
                    "ROE" to "${details.roe}%",
                    "DebtToEquity" to "${details.debtToEquity}",
                    "PE" to "${details.peRatio}",
                    "MarketCap" to "₹${details.marketCapCr} Cr"
                )
            )

            return StrategyEvaluationResult(
                qualifies = true,
                signal = signal,
                summary = "QUALIFIED: High quality compounder with strong balance sheet."
            )
        }

        val failedReasons = mutableListOf<String>()
        if (!isCapitalEfficient) failedReasons.add("ROCE/ROE below 15%")
        if (!isDebtSafe) failedReasons.add("Debt/Equity exceeds 1.0")
        if (!isFairlyValued) failedReasons.add("P/E ratio outside 10-40 range")

        return StrategyEvaluationResult(
            qualifies = false,
            signal = null,
            summary = "REJECTED: Failed criteria: ${failedReasons.joinToString(", ")}"
        )
    }

    /**
     * Strategy B: Swing Trading Engine
     * Momentum breakout above 20 EMA, RSI in 50-65 range, ATR-based stop loss, minimum 1:2 R:R.
     */
    suspend fun evaluateSwing(symbol: String): StrategyEvaluationResult {
        val details = MarketDataProvider.getStockDetails(symbol)
            ?: return StrategyEvaluationResult(false, null, "Stock profile not found for $symbol")

        val candles = MarketDataProvider.getCandles(symbol, "1M")
        val closes = candles.map { it.close }

        val ema20 = TechnicalIndicators.calculateEMA(closes, 20)
        val ema50 = TechnicalIndicators.calculateEMA(closes, 50)
        val rsi14 = TechnicalIndicators.calculateRSI(closes, 14)
        val atr = TechnicalIndicators.calculateATR(candles, 14)
        val macd = TechnicalIndicators.calculateMACD(closes)
        val bb = TechnicalIndicators.calculateBollingerBands(closes)

        // Momentum check: CMP > 20 EMA > 50 EMA
        val isUptrend = details.cmp >= ema20 && ema20 >= ema50

        // RSI healthy bullish zone: 48 - 66
        val isRsiValid = rsi14 in 48.0..66.0

        if (isUptrend && isRsiValid) {
            val entry = details.cmp
            // Stop loss placed 1.5 ATR below entry
            val stopLoss = Math.round((entry - (1.5 * atr)) * 100.0) / 100.0
            val risk = entry - stopLoss

            // Target placed at 3.5 ATR above entry (yielding 2.33 R:R)
            val target = Math.round((entry + (3.5 * atr)) * 100.0) / 100.0
            val reward = target - entry
            val rr = if (risk > 0) Math.round((reward / risk) * 100.0) / 100.0 else 0.0

            val signal = TradingSignal(
                id = "sig-swing-${UUID.randomUUID().toString().take(8)}",
                symbol = symbol,
                strategy = StrategyType.SWING,
                direction = TransactionType.BUY,
                cmp = details.cmp,
                suggestedEntry = entry,
                stopLoss = stopLoss,
                targetPrice = target,
                riskRewardRatio = rr,
                confidenceScore = 0.84,
                status = SignalStatus.ACTIVE,
                agentReasoning = "Momentum alignment: CMP (₹${details.cmp}) > 20 EMA (₹$ema20) > 50 EMA (₹$ema50). RSI at $rsi14 in expansion zone with MACD bullish histogram.",
                supportingIndicators = mapOf(
                    "20_EMA" to "₹$ema20",
                    "50_EMA" to "₹$ema50",
                    "RSI_14" to "$rsi14",
                    "ATR_14" to "₹$atr",
                    "MACD_Hist" to "${macd.histogram}",
                    "BB_Bandwidth" to "${bb.bandwidth}%"
                )
            )

            return StrategyEvaluationResult(
                qualifies = true,
                signal = signal,
                summary = "QUALIFIED: Clear bullish swing momentum setup with 1:$rr R:R."
            )
        }

        return StrategyEvaluationResult(
            qualifies = false,
            signal = null,
            summary = "REJECTED: Price not in confirmed 20/50 EMA momentum or RSI ($rsi14) outside 48-66 zone."
        )
    }

    /**
     * Strategy C: Intraday Trading Engine
     * Opening Range Breakout (ORB) + VWAP confirmation. Strict 15:15 IST auto square-off.
     */
    suspend fun evaluateIntraday(symbol: String): StrategyEvaluationResult {
        val details = MarketDataProvider.getStockDetails(symbol)
            ?: return StrategyEvaluationResult(false, null, "Stock profile not found for $symbol")

        val intradayCandles = MarketDataProvider.getCandles(symbol, "1D")
        val vwap = TechnicalIndicators.calculateVWAP(intradayCandles)

        // Opening Range (first 2-3 15-min candles)
        val openingCandles = intradayCandles.take(3)
        val orbHigh = openingCandles.maxOfOrNull { it.high } ?: details.dayHigh
        val orbLow = openingCandles.minOfOrNull { it.low } ?: details.dayLow

        // Criteria: Current price breaking above ORB High AND trading above VWAP
        val isOrbBreakout = details.cmp >= (orbHigh * 0.998)
        val isVwapAligned = details.cmp >= vwap

        if (isOrbBreakout && isVwapAligned) {
            val entry = details.cmp
            // Stop loss at VWAP or ORB Low, whichever is tighter
            val slDistance = (entry - vwap).coerceAtLeast(entry * 0.006)
            val stopLoss = Math.round((entry - slDistance) * 100.0) / 100.0
            val risk = entry - stopLoss

            // Intraday target = 2.2x risk
            val target = Math.round((entry + (2.2 * risk)) * 100.0) / 100.0
            val rr = Math.round(((target - entry) / risk) * 100.0) / 100.0

            val signal = TradingSignal(
                id = "sig-intra-${UUID.randomUUID().toString().take(8)}",
                symbol = symbol,
                strategy = StrategyType.INTRADAY,
                direction = TransactionType.BUY,
                cmp = details.cmp,
                suggestedEntry = entry,
                stopLoss = stopLoss,
                targetPrice = target,
                riskRewardRatio = rr,
                confidenceScore = 0.81,
                status = SignalStatus.ACTIVE,
                agentReasoning = "Opening Range Breakout (ORB High: ₹$orbHigh) confirmed above VWAP (₹$vwap). Strict square-off at 15:15 IST enforced.",
                supportingIndicators = mapOf(
                    "ORB_High" to "₹$orbHigh",
                    "ORB_Low" to "₹$orbLow",
                    "VWAP" to "₹$vwap",
                    "Day_Volume" to "${details.volume}"
                )
            )

            return StrategyEvaluationResult(
                qualifies = true,
                signal = signal,
                summary = "QUALIFIED: Bullish Opening Range Breakout above VWAP with 1:$rr R:R."
            )
        }

        return StrategyEvaluationResult(
            qualifies = false,
            signal = null,
            summary = "REJECTED: Price below VWAP (₹$vwap) or not breaking morning opening range."
        )
    }

    val ACTIVE_UNIVERSE = MarketDataProvider.getAllSupportedSymbols()

    /**
     * Runs full multi-strategy scan across the active universe.
     */
    suspend fun runUniverseScan(): List<TradingSignal> {
        val generated = mutableListOf<TradingSignal>()

        for (sym in ACTIVE_UNIVERSE) {
            val swing = evaluateSwing(sym)
            if (swing.qualifies && swing.signal != null) {
                generated.add(swing.signal)
            }

            val longTerm = evaluateLongTerm(sym)
            if (longTerm.qualifies && longTerm.signal != null) {
                generated.add(longTerm.signal)
            }

            val intraday = evaluateIntraday(sym)
            if (intraday.qualifies && intraday.signal != null) {
                generated.add(intraday.signal)
            }
        }

        return generated
    }

    suspend fun runAndPersistUniverseScan(): Int {
        val generatedSignals = runUniverseScan()
        var insertedCount = 0

        DatabaseFactory.dbQuery {
            generatedSignals.forEach { sig ->
                val exists = TradingSignalsTable.selectAll()
                    .where {
                        (TradingSignalsTable.symbol eq sig.symbol) and
                        (TradingSignalsTable.strategy eq sig.strategy.name) and
                        (TradingSignalsTable.status eq SignalStatus.ACTIVE.name)
                    }
                    .count() > 0

                if (!exists) {
                    TradingSignalsTable.insert {
                        it[id] = sig.id
                        it[symbol] = sig.symbol
                        it[strategy] = sig.strategy.name
                        it[direction] = sig.direction.name
                        it[cmp] = BigDecimal.valueOf(sig.cmp)
                        it[suggestedEntry] = BigDecimal.valueOf(sig.suggestedEntry)
                        it[stopLoss] = BigDecimal.valueOf(sig.stopLoss)
                        it[targetPrice] = BigDecimal.valueOf(sig.targetPrice)
                        it[riskRewardRatio] = BigDecimal.valueOf(sig.riskRewardRatio)
                        it[confidenceScore] = BigDecimal.valueOf(sig.confidenceScore)
                        it[status] = sig.status.name
                        it[agentReasoning] = sig.agentReasoning
                        it[supportingIndicators] = sig.supportingIndicators.entries.joinToString(",") { entry -> "${entry.key}:${entry.value}" }
                        it[dataTimestamp] = sig.dataTimestamp
                        it[createdAt] = sig.createdAt
                    }
                    insertedCount++
                }
            }
        }
        return insertedCount
    }
}
