package com.personaltrade.backend.db

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime

object InstrumentsTable : Table("instruments") {
    val symbol = varchar("symbol", 32)
    val exchange = varchar("exchange", 10)
    val companyName = varchar("company_name", 128)
    val isin = varchar("isin", 32).nullable()
    val sector = varchar("sector", 64).nullable()
    val industry = varchar("industry", 64).nullable()
    val tickSize = decimal("tick_size", 8, 2).default(0.05.toBigDecimal())
    val lotSize = integer("lot_size").default(1)
    val isActive = bool("is_active").default(true)

    override val primaryKey = PrimaryKey(symbol)
}

object PortfoliosTable : Table("portfolios") {
    val id = varchar("id", 64)
    val mode = varchar("mode", 16)
    val totalCapital = decimal("total_capital", 15, 2)
    val cashBalance = decimal("cash_balance", 15, 2)
    val allocatedMargin = decimal("allocated_margin", 15, 2).default(0.00.toBigDecimal())
    val realizedPnl = decimal("realized_pnl", 15, 2).default(0.00.toBigDecimal())

    override val primaryKey = PrimaryKey(id)
}

object UserRiskSettingsTable : Table("user_risk_settings") {
    val id = varchar("id", 64)
    val portfolioId = varchar("portfolio_id", 64).references(PortfoliosTable.id)
    val totalCapital = decimal("total_capital", 15, 2)
    val maxRiskPerTradePct = decimal("max_risk_per_trade_pct", 5, 4).default(0.015.toBigDecimal())
    val maxDailyLossPct = decimal("max_daily_loss_pct", 5, 4).default(0.030.toBigDecimal())
    val maxCapitalPerTradePct = decimal("max_capital_per_trade_pct", 5, 4).default(0.300.toBigDecimal())
    val minRiskRewardRatio = decimal("min_risk_reward_ratio", 5, 2).default(2.00.toBigDecimal())
    val maxOpenPositions = integer("max_open_positions").default(3)
    val emergencyKillSwitch = bool("emergency_kill_switch").default(false)

    override val primaryKey = PrimaryKey(id)
}

object TradingSignalsTable : Table("trading_signals") {
    val id = varchar("id", 64)
    val symbol = varchar("symbol", 32).references(InstrumentsTable.symbol)
    val strategy = varchar("strategy", 32)
    val direction = varchar("direction", 8)
    val cmp = decimal("cmp", 12, 2)
    val suggestedEntry = decimal("suggested_entry", 12, 2)
    val stopLoss = decimal("stop_loss", 12, 2)
    val targetPrice = decimal("target_price", 12, 2)
    val riskRewardRatio = decimal("risk_reward_ratio", 8, 2)
    val confidenceScore = decimal("confidence_score", 5, 4)
    val status = varchar("status", 24)
    val agentReasoning = text("agent_reasoning").nullable()
    val supportingIndicators = text("supporting_indicators").nullable()
    val dataTimestamp = long("data_timestamp")
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(id)
}

object OrdersTable : Table("orders") {
    val id = varchar("id", 64)
    val portfolioId = varchar("portfolio_id", 64).references(PortfoliosTable.id)
    val signalId = varchar("signal_id", 64).nullable()
    val idempotencyKey = varchar("idempotency_key", 128).uniqueIndex()
    val brokerOrderId = varchar("broker_order_id", 64).nullable()
    val symbol = varchar("symbol", 32).references(InstrumentsTable.symbol)
    val transactionType = varchar("transaction_type", 8)
    val productType = varchar("product_type", 16)
    val orderType = varchar("order_type", 16)
    val quantity = integer("quantity")
    val price = decimal("price", 12, 2)
    val triggerPrice = decimal("trigger_price", 12, 2).default(0.00.toBigDecimal())
    val status = varchar("status", 24)
    val filledQty = integer("filled_qty").default(0)
    val avgPrice = decimal("avg_price", 12, 2).default(0.00.toBigDecimal())
    val rejectionReason = text("rejection_reason").nullable()
    val createdAt = long("created_at")
    val updatedAt = long("updated_at")

    override val primaryKey = PrimaryKey(id)
}

object AgentAuditLogsTable : Table("agent_audit_logs") {
    val id = varchar("id", 64)
    val runId = varchar("run_id", 64)
    val signalId = varchar("signal_id", 64).nullable()
    val agentName = varchar("agent_name", 64)
    val inputs = text("inputs").nullable()
    val outputs = text("outputs").nullable()
    val riskPassed = bool("risk_passed")
    val rejectionReason = text("rejection_reason").nullable()
    val latencyMs = long("latency_ms").default(0)
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(id)
}

object WatchlistsTable : Table("watchlists") {
    val id = varchar("id", 64)
    val symbol = varchar("symbol", 32).references(InstrumentsTable.symbol)
    val notes = text("notes").nullable()
    val addedAt = long("added_at")

    override val primaryKey = PrimaryKey(id)
}

object MarketCandlesTable : Table("market_candles") {
    val id = varchar("id", 64)
    val symbol = varchar("symbol", 32).references(InstrumentsTable.symbol)
    val timeframe = varchar("timeframe", 16) // "1D", "1W", "1M", "1Y"
    val timestamp = long("timestamp")
    val open = decimal("open", 12, 2)
    val high = decimal("high", 12, 2)
    val low = decimal("low", 12, 2)
    val close = decimal("close", 12, 2)
    val volume = long("volume")

    override val primaryKey = PrimaryKey(id)
}
