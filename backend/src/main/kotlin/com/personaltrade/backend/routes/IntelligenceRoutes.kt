package com.personaltrade.backend.routes

import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.TradingSignalsTable
import com.personaltrade.backend.domain.models.SignalStatus
import com.personaltrade.backend.intelligence.StrategyEngines
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class TriggerScanResult(
    val status: String,
    val totalScanned: Int,
    val newSignalsGenerated: Int
)

fun Route.intelligenceRoutes() {
    route("/api/v1/intelligence") {
        get("/scan") {
            val strategyParam = call.request.queryParameters["strategy"]?.uppercase() ?: "ALL"
            val universe = StrategyEngines.ACTIVE_UNIVERSE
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
            val insertedCount = StrategyEngines.runAndPersistUniverseScan()
            call.respond(
                HttpStatusCode.OK,
                TriggerScanResult(
                    status = "SCAN_COMPLETED",
                    totalScanned = StrategyEngines.ACTIVE_UNIVERSE.size,
                    newSignalsGenerated = insertedCount
                )
            )
        }
    }
}
