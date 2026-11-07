package com.personaltrade.backend.db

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
            val seedInstruments = listOf(
                StockInstrument("RELIANCE", Exchange.NSE, "Reliance Industries Ltd", sector = "Energy", industry = "Oil & Gas Refining"),
                StockInstrument("TCS", Exchange.NSE, "Tata Consultancy Services Ltd", sector = "IT", industry = "IT Services"),
                StockInstrument("INFY", Exchange.NSE, "Infosys Ltd", sector = "IT", industry = "IT Services"),
                StockInstrument("HDFCBANK", Exchange.NSE, "HDFC Bank Ltd", sector = "Financial Services", industry = "Private Bank"),
                StockInstrument("ICICIBANK", Exchange.NSE, "ICICI Bank Ltd", sector = "Financial Services", industry = "Private Bank"),
                StockInstrument("TATAMOTORS", Exchange.NSE, "Tata Motors Ltd", sector = "Automobile", industry = "Commercial & Passenger Vehicles")
            )

            seedInstruments.forEach { inst ->
                InstrumentsTable.insert {
                    it[symbol] = inst.symbol
                    it[exchange] = inst.exchange.name
                    it[companyName] = inst.companyName
                    it[sector] = inst.sector
                    it[industry] = inst.industry
                    it[tickSize] = BigDecimal.valueOf(inst.tickSize)
                    it[lotSize] = inst.lotSize
                    it[isActive] = inst.isActive
                }
            }

            PortfoliosTable.insert {
                it[id] = "portfolio-paper-1"
                it[mode] = "PAPER"
                it[totalCapital] = BigDecimal.valueOf(25000.0)
                it[cashBalance] = BigDecimal.valueOf(25000.0)
                it[allocatedMargin] = BigDecimal.valueOf(0.0)
                it[realizedPnl] = BigDecimal.valueOf(0.0)
            }

            UserRiskSettingsTable.insert {
                it[id] = "risk-settings-1"
                it[portfolioId] = "portfolio-paper-1"
                it[totalCapital] = BigDecimal.valueOf(25000.0)
                it[maxRiskPerTradePct] = BigDecimal.valueOf(0.015)
                it[maxDailyLossPct] = BigDecimal.valueOf(0.030)
                it[maxCapitalPerTradePct] = BigDecimal.valueOf(0.300)
                it[minRiskRewardRatio] = BigDecimal.valueOf(2.00)
                it[maxOpenPositions] = 3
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
            val seedWatchlist = listOf("RELIANCE", "TCS", "INFY", "HDFCBANK")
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
