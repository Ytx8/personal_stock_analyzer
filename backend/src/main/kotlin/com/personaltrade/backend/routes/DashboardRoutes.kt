package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.db.*
import com.personaltrade.backend.domain.models.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.selectAll

fun Route.dashboardRoutes(brokerGateway: BrokerGateway) {
    route("/api/v1/dashboard") {
        get {
            val portfolio = brokerGateway.getPortfolio()
            val positions = brokerGateway.getPositions()

            val riskSettings = DatabaseFactory.dbQuery {
                UserRiskSettingsTable.selectAll().firstOrNull()?.let { row ->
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
                } ?: UserRiskSettings(
                    id = "default",
                    portfolioId = portfolio.id,
                    totalCapital = portfolio.totalCapital
                )
            }

            val activeSignals = DatabaseFactory.dbQuery {
                TradingSignalsTable.selectAll()
                    .where { TradingSignalsTable.status eq SignalStatus.ACTIVE.name }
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

            val indices = listOf(
                MarketIndexQuote("NIFTY 50", "Nifty 50 Index", 24150.20, 112.40, 0.47, 24185.00, 24010.50),
                MarketIndexQuote("NIFTY BANK", "Nifty Bank Index", 51820.75, 235.10, 0.46, 51950.00, 51500.00),
                MarketIndexQuote("SENSEX", "BSE Sensex 30", 79480.15, 340.20, 0.43, 79620.00, 79100.00)
            )

            val summary = DashboardSummary(
                portfolio = portfolio,
                riskSettings = riskSettings,
                marketStatus = "MARKET_OPEN",
                marketSentiment = "MODERATELY_BULLISH",
                indices = indices,
                activeSignalsCount = activeSignals.size,
                openPositionsCount = positions.count { it.status == PositionStatus.OPEN },
                todayPnl = portfolio.realizedPnl + portfolio.unrealizedPnl,
                activeSignals = activeSignals,
                openPositions = positions.filter { it.status == PositionStatus.OPEN }
            )

            call.respond(summary)
        }
    }
}
