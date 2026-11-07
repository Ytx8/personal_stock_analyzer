package com.personaltrade.backend.routes

import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.TradingSignalsTable
import com.personaltrade.backend.domain.models.SignalStatus
import com.personaltrade.backend.intelligence.StrategyEngines
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import java.math.BigDecimal

fun Route.intelligenceRoutes() {
    route("/api/v1/intelligence") {
        get("/scan") {
            val strategyParam = call.request.queryParameters["strategy"]?.uppercase() ?: "ALL"
            val universe = listOf("RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK", "TATAMOTORS")
            val results = mutableListOf<Map<String, Any>>()

            for (sym in universe) {
                when (strategyParam) {
                    "LONG_TERM" -> {
                        val eval = StrategyEngines.evaluateLongTerm(sym)
                        results.add(mapOf("symbol" to sym, "strategy" to "LONG_TERM", "qualifies" to eval.qualifies, "summary" to eval.summary))
                    }
                    "SWING" -> {
                        val eval = StrategyEngines.evaluateSwing(sym)
                        results.add(mapOf("symbol" to sym, "strategy" to "SWING", "qualifies" to eval.qualifies, "summary" to eval.summary))
                    }
                    "INTRADAY" -> {
                        val eval = StrategyEngines.evaluateIntraday(sym)
                        results.add(mapOf("symbol" to sym, "strategy" to "INTRADAY", "qualifies" to eval.qualifies, "summary" to eval.summary))
                    }
                    else -> {
                        val swing = StrategyEngines.evaluateSwing(sym)
                        val longTerm = StrategyEngines.evaluateLongTerm(sym)
                        val intra = StrategyEngines.evaluateIntraday(sym)
                        results.add(mapOf(
                            "symbol" to sym,
                            "swing" to swing.qualifies,
                            "longTerm" to longTerm.qualifies,
                            "intraday" to intra.qualifies
                        ))
                    }
                }
            }

            call.respond(results)
        }

        post("/trigger-scan") {
            val generatedSignals = StrategyEngines.runUniverseScan()
            var insertedCount = 0

            DatabaseFactory.dbQuery {
                generatedSignals.forEach { sig ->
                    // Avoid duplicate active signal for the same symbol & strategy
                    val exists = TradingSignalsTable.selectAll()
                        .where { (TradingSignalsTable.symbol eq sig.symbol) and (TradingSignalsTable.strategy eq sig.strategy.name) and (TradingSignalsTable.status eq SignalStatus.ACTIVE.name) }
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
                            it[supportingIndicators] = sig.supportingIndicators.toString()
                            it[dataTimestamp] = sig.dataTimestamp
                            it[createdAt] = sig.createdAt
                        }
                        insertedCount++
                    }
                }
            }

            call.respond(
                HttpStatusCode.OK,
                mapOf(
                    "status" to "SCAN_COMPLETED",
                    "totalScanned" to 6,
                    "newSignalsGenerated" to insertedCount,
                    "signals" to generatedSignals.map { it.symbol to it.strategy.name }
                )
            )
        }
    }
}
