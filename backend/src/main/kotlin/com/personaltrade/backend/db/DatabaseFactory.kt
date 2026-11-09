package com.personaltrade.backend.db

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.domain.models.*
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.config.*
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import java.math.BigDecimal

object DatabaseFactory {
    private val logger = LoggerFactory.getLogger(DatabaseFactory::class.java)

    fun init(config: ApplicationConfig) {
        val driver = config.propertyOrNull("database.driver")?.getString() ?: "org.h2.Driver"
        val url = config.propertyOrNull("database.url")?.getString() ?: "jdbc:h2:mem:stock_assistant;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
        val user = config.propertyOrNull("database.user")?.getString() ?: "sa"
        val password = config.propertyOrNull("database.password")?.getString() ?: ""
        val maxPoolSize = config.propertyOrNull("database.maxPoolSize")?.getString()?.toInt() ?: 10

        val hikariConfig = HikariConfig().apply {
            driverClassName = driver
            jdbcUrl = url
            username = user
            this.password = password
            maximumPoolSize = maxPoolSize
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
            validate()
        }

        val dataSource = HikariDataSource(hikariConfig)
        Database.connect(dataSource)

        transaction {
            SchemaUtils.create(
                InstrumentsTable,
                PortfoliosTable,
                UserRiskSettingsTable,
                TradingSignalsTable,
                OrdersTable,
                AgentAuditLogsTable,
                WatchlistsTable,
                MarketCandlesTable
            )
            seedInitialData()
        }
        logger.info("Database initialized successfully with URL: $url")
    }

    private fun seedInitialData() {
        if (InstrumentsTable.selectAll().count() == 0L) {
            val allSymbols = MarketDataProvider.getAllSupportedSymbols()
            allSymbols.forEach { sym ->
                val prof = MarketDataProvider.getStockProfile(sym)
                InstrumentsTable.insert {
                    it[symbol] = sym
                    it[exchange] = Exchange.NSE.name
                    it[companyName] = prof?.companyName ?: sym
                    it[sector] = prof?.sector ?: "Equities"
                    it[industry] = prof?.industry ?: "Equities"
                    it[tickSize] = BigDecimal.valueOf(0.05)
                    it[lotSize] = 1
                    it[isActive] = true
                }
            }

            val baseCapital = System.getenv("INITIAL_CAPITAL")?.toDoubleOrNull() ?: 100000.0

            PortfoliosTable.insert {
                it[id] = "portfolio-paper-1"
                it[mode] = "PAPER"
                it[totalCapital] = BigDecimal.valueOf(baseCapital)
                it[cashBalance] = BigDecimal.valueOf(baseCapital)
                it[allocatedMargin] = BigDecimal.valueOf(0.0)
                it[realizedPnl] = BigDecimal.valueOf(0.0)
            }

            UserRiskSettingsTable.insert {
                it[id] = "risk-settings-1"
                it[portfolioId] = "portfolio-paper-1"
                it[totalCapital] = BigDecimal.valueOf(baseCapital)
                it[maxRiskPerTradePct] = BigDecimal.valueOf(0.015)
                it[maxDailyLossPct] = BigDecimal.valueOf(0.030)
                it[maxCapitalPerTradePct] = BigDecimal.valueOf(0.300)
                it[minRiskRewardRatio] = BigDecimal.valueOf(2.00)
                it[maxOpenPositions] = 5
                it[emergencyKillSwitch] = false
            }

            // Seed a high-conviction swing signal
            TradingSignalsTable.insert {
                it[id] = "sig-reliance-001"
                it[symbol] = "RELIANCE"
                it[strategy] = StrategyType.SWING.name
                it[direction] = TransactionType.BUY.name
                it[cmp] = BigDecimal.valueOf(1280.0)
                it[suggestedEntry] = BigDecimal.valueOf(1285.0)
                it[stopLoss] = BigDecimal.valueOf(1260.0) // 25 rs risk
                it[targetPrice] = BigDecimal.valueOf(1345.0) // 60 rs reward -> 2.4 R:R
                it[riskRewardRatio] = BigDecimal.valueOf(2.40)
                it[confidenceScore] = BigDecimal.valueOf(0.82)
                it[status] = SignalStatus.ACTIVE.name
                it[agentReasoning] = "Bullish momentum breakout above 20 EMA on 1.8x average volume with RSI bouncing from 52."
                it[supportingIndicators] = "{\"EMA20\": \"1272.5\", \"RSI\": \"54.2\", \"MACD\": \"Bullish Crossover\"}"
                it[dataTimestamp] = System.currentTimeMillis()
                it[createdAt] = System.currentTimeMillis()
            }

            // Seed initial watchlist items
            val seedWatchlist = listOf(
                "RELIANCE", "TCS", "INFY", "HDFCBANK", "TATAMOTORS",
                "BHARTIARTL", "LT", "SBIN", "TITAN", "SUNPHARMA"
            )
            seedWatchlist.forEach { sym ->
                WatchlistsTable.insert {
                    it[id] = "watch-$sym"
                    it[symbol] = sym
                    it[notes] = "Core Nifty 50 Watchlist"
                    it[addedAt] = System.currentTimeMillis()
                }
            }
        }
    }

    suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO) { block() }
}
