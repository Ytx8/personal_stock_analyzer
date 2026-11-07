package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.db.*
import com.personaltrade.backend.domain.models.*
import com.personaltrade.backend.risk.DeterministicRiskEngine
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.util.UUID

fun Route.signalRoutes(brokerGateway: BrokerGateway) {
    route("/api/v1/signals") {
        get {
            val signals = DatabaseFactory.dbQuery {
                TradingSignalsTable.selectAll()
                    .orderBy(TradingSignalsTable.createdAt to org.jetbrains.exposed.sql.SortOrder.DESC)
                    .map { row ->
                        TradingSignal(
                            id = row[TradingSignalsTable.id],
                            symbol = row[TradingSignalsTable.symbol],
                            strategy = StrategyType.valueOf(row[TradingSignalsTable.strategy]),
                            direction = TransactionType.valueOf(row[TradingSignalsTable.direction]),
                            cmp = row[TradingSignalsTable.cmp].toDouble(),
                            suggestedEntry = row[TradingSignalsTable.suggestedEntry].toDouble(),
                            stopLoss = row[TradingSignalsTable.stopLoss].toDouble(),
                            targetPrice = row[TradingSignalsTable.targetPrice].toDouble(),
                            riskRewardRatio = row[TradingSignalsTable.riskRewardRatio].toDouble(),
                            confidenceScore = row[TradingSignalsTable.confidenceScore].toDouble(),
                            status = SignalStatus.valueOf(row[TradingSignalsTable.status]),
                            agentReasoning = row[TradingSignalsTable.agentReasoning] ?: "",
                            dataTimestamp = row[TradingSignalsTable.dataTimestamp],
                            createdAt = row[TradingSignalsTable.createdAt]
                        )
                    }
            }
            call.respond(signals)
        }

        get("/{id}") {
            val id = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing signal id")
            val signal = DatabaseFactory.dbQuery {
                TradingSignalsTable.selectAll()
                    .where { TradingSignalsTable.id eq id }
                    .firstOrNull()?.let { row ->
                        TradingSignal(
                            id = row[TradingSignalsTable.id],
                            symbol = row[TradingSignalsTable.symbol],
                            strategy = StrategyType.valueOf(row[TradingSignalsTable.strategy]),
                            direction = TransactionType.valueOf(row[TradingSignalsTable.direction]),
                            cmp = row[TradingSignalsTable.cmp].toDouble(),
                            suggestedEntry = row[TradingSignalsTable.suggestedEntry].toDouble(),
                            stopLoss = row[TradingSignalsTable.stopLoss].toDouble(),
                            targetPrice = row[TradingSignalsTable.targetPrice].toDouble(),
                            riskRewardRatio = row[TradingSignalsTable.riskRewardRatio].toDouble(),
                            confidenceScore = row[TradingSignalsTable.confidenceScore].toDouble(),
                            status = SignalStatus.valueOf(row[TradingSignalsTable.status]),
                            agentReasoning = row[TradingSignalsTable.agentReasoning] ?: "",
                            dataTimestamp = row[TradingSignalsTable.dataTimestamp],
                            createdAt = row[TradingSignalsTable.createdAt]
                        )
                    }
            }
            if (signal == null) {
                call.respond(HttpStatusCode.NotFound, "Signal not found")
            } else {
                call.respond(signal)
            }
        }

        post("/action") {
            val request = call.receive<SignalActionRequest>()
            val signal = DatabaseFactory.dbQuery {
                TradingSignalsTable.selectAll()
                    .where { TradingSignalsTable.id eq request.signalId }
                    .firstOrNull()?.let { row ->
                        TradingSignal(
                            id = row[TradingSignalsTable.id],
                            symbol = row[TradingSignalsTable.symbol],
                            strategy = StrategyType.valueOf(row[TradingSignalsTable.strategy]),
                            direction = TransactionType.valueOf(row[TradingSignalsTable.direction]),
                            cmp = row[TradingSignalsTable.cmp].toDouble(),
                            suggestedEntry = row[TradingSignalsTable.suggestedEntry].toDouble(),
                            stopLoss = row[TradingSignalsTable.stopLoss].toDouble(),
                            targetPrice = row[TradingSignalsTable.targetPrice].toDouble(),
                            riskRewardRatio = row[TradingSignalsTable.riskRewardRatio].toDouble(),
                            confidenceScore = row[TradingSignalsTable.confidenceScore].toDouble(),
                            status = SignalStatus.valueOf(row[TradingSignalsTable.status]),
                            agentReasoning = row[TradingSignalsTable.agentReasoning] ?: "",
                            dataTimestamp = row[TradingSignalsTable.dataTimestamp],
                            createdAt = row[TradingSignalsTable.createdAt]
                        )
                    }
            } ?: return@post call.respond(HttpStatusCode.NotFound, "Signal not found")

            if (request.action.equals("REJECT", ignoreCase = true)) {
                DatabaseFactory.dbQuery {
                    TradingSignalsTable.update({ TradingSignalsTable.id eq signal.id }) {
                        it[status] = SignalStatus.REJECTED.name
                    }
                    AgentAuditLogsTable.insert {
                        it[id] = UUID.randomUUID().toString()
                        it[runId] = "user-action-" + System.currentTimeMillis()
                        it[signalId] = signal.id
                        it[agentName] = "UserManualReview"
                        it[inputs] = "Action: REJECT"
                        it[outputs] = "User explicitly rejected trade recommendation"
                        it[riskPassed] = false
                        it[rejectionReason] = "User discarded signal"
                        it[createdAt] = System.currentTimeMillis()
                    }
                }
                return@post call.respond(mapOf("status" to "SUCCESS", "message" to "Signal marked as REJECTED"))
            }

            if (request.action.equals("APPROVE", ignoreCase = true)) {
                val portfolio = brokerGateway.getPortfolio()
                val positions = brokerGateway.getPositions()
                val riskSettings = DatabaseFactory.dbQuery {
                    UserRiskSettingsTable.selectAll().first().let { row ->
                        UserRiskSettings(
                            id = row[UserRiskSettingsTable.id],
                            portfolioId = row[UserRiskSettingsTable.portfolioId],
                            totalCapital = row[UserRiskSettingsTable.totalCapital].toDouble(),
                            maxRiskPerTradePct = row[UserRiskSettingsTable.maxRiskPerTradePct].toDouble(),
                            maxDailyLossPct = row[UserRiskSettingsTable.maxDailyLossPct].toDouble(),
                            maxCapitalPerTradePct = row[UserRiskSettingsTable.maxCapitalPerTradePct].toDouble(),
                            minRiskRewardRatio = row[UserRiskSettingsTable.minRiskRewardRatio].toDouble(),
                            maxOpenPositions = row[UserRiskSettingsTable.maxOpenPositions],
                            emergencyKillSwitch = row[UserRiskSettingsTable.emergencyKillSwitch]
                        )
                    }
                }

                // Deterministic Risk Engine independent verification
                val riskAssessment = DeterministicRiskEngine.validateTradeSignal(
                    signal = signal,
                    portfolio = portfolio,
                    settings = riskSettings,
                    currentOpenPositionsCount = positions.count { it.status == PositionStatus.OPEN }
                )

                if (!riskAssessment.isValid) {
                    DatabaseFactory.dbQuery {
                        AgentAuditLogsTable.insert {
                            it[id] = UUID.randomUUID().toString()
                            it[runId] = "risk-veto-" + System.currentTimeMillis()
                            it[signalId] = signal.id
                            it[agentName] = "DeterministicRiskEngine"
                            it[inputs] = "Attempted User Approval"
                            it[outputs] = "Vetoed"
                            it[riskPassed] = false
                            it[rejectionReason] = riskAssessment.rejectionReason
                            it[createdAt] = System.currentTimeMillis()
                        }
                    }
                    return@post call.respond(
                        HttpStatusCode.UnprocessableEntity,
                        mapOf(
                            "status" to "VETOED",
                            "reason" to (riskAssessment.rejectionReason ?: "Failed risk check")
                        )
                    )
                }

                // Construct Order
                val productType = when (signal.strategy) {
                    StrategyType.INTRADAY -> ProductType.MIS
                    StrategyType.SWING, StrategyType.LONG_TERM -> ProductType.CNC
                }

                val order = Order(
                    id = "ord-" + UUID.randomUUID().toString().take(8),
                    portfolioId = portfolio.id,
                    signalId = signal.id,
                    idempotencyKey = "approve-${signal.id}-${System.currentTimeMillis()}",
                    symbol = signal.symbol,
                    transactionType = signal.direction,
                    productType = productType,
                    orderType = OrderType.LIMIT,
                    quantity = riskAssessment.calculatedQuantity,
                    price = signal.suggestedEntry,
                    triggerPrice = signal.stopLoss,
                    status = OrderStatus.SUBMITTED
                )

                val submittedOrder = brokerGateway.submitOrder(order)

                DatabaseFactory.dbQuery {
                    TradingSignalsTable.update({ TradingSignalsTable.id eq signal.id }) {
                        it[status] = SignalStatus.EXECUTED.name
                    }
                    AgentAuditLogsTable.insert {
                        it[id] = UUID.randomUUID().toString()
                        it[runId] = "order-exec-" + submittedOrder.id
                        it[signalId] = signal.id
                        it[agentName] = "OrderExecutionPipeline"
                        it[inputs] = "Quantity: ${submittedOrder.quantity}, Price: ${submittedOrder.price}"
                        it[outputs] = "Broker Order Status: ${submittedOrder.status}"
                        it[riskPassed] = true
                        it[createdAt] = System.currentTimeMillis()
                    }
                }

                return@post call.respond(
                    HttpStatusCode.OK,
                    mapOf(
                        "status" to "ORDER_PLACED",
                        "order" to submittedOrder,
                        "riskDetails" to riskAssessment
                    )
                )
            }

            call.respond(HttpStatusCode.BadRequest, "Unknown action: ${request.action}")
        }
    }
}
