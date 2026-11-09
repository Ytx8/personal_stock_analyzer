package com.personaltrade.backend.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class Exchange {
    NSE, BSE
}

@Serializable
enum class StrategyType {
    LONG_TERM, SWING, INTRADAY
}

@Serializable
enum class TransactionType {
    BUY, SELL
}

@Serializable
enum class ProductType {
    CNC, // Cash & Carry (Delivery for Long-term & Swing)
    MIS  // Margin Intraday Square-off (Intraday)
}

@Serializable
enum class OrderType {
    MARKET, LIMIT, SL
}

@Serializable
enum class OrderStatus {
    PENDING_APPROVAL,
    SUBMITTED,
    FILLED,
    REJECTED,
    CANCELLED
}

@Serializable
enum class SignalStatus {
    ACTIVE,
    EXPIRED,
    APPROVED,
    REJECTED,
    EXECUTED
}

@Serializable
enum class PositionStatus {
    OPEN,
    CLOSED
}

@Serializable
data class StockInstrument(
    val symbol: String,
    val exchange: Exchange = Exchange.NSE,
    val companyName: String,
    val isin: String? = null,
    val sector: String? = null,
    val industry: String? = null,
    val tickSize: Double = 0.05,
    val lotSize: Int = 1,
    val isActive: Boolean = true
)

@Serializable
data class MarketIndexQuote(
    val symbol: String,
    val name: String,
    val currentPrice: Double,
    val change: Double,
    val changePercent: Double,
    val high: Double,
    val low: Double
)

@Serializable
data class Portfolio(
    val id: String,
    val mode: String = "PAPER", // PAPER or LIVE
    val totalCapital: Double,
    val cashBalance: Double,
    val allocatedMargin: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val unrealizedPnl: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class UserRiskSettings(
    val id: String,
    val portfolioId: String,
    val totalCapital: Double = 100000.0,
    val maxRiskPerTradePct: Double = 0.015,     // 1.5% max risk per trade
    val maxDailyLossPct: Double = 0.030,        // 3.0% max loss per day
    val maxCapitalPerTradePct: Double = 0.30,   // 30% max allocation per stock
    val minRiskRewardRatio: Double = 2.0,       // 1:2 minimum R:R
    val maxOpenPositions: Int = 5,              // max 5 simultaneous open positions
    val emergencyKillSwitch: Boolean = false,   // Halts all trade executions immediately
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class TradingSignal(
    val id: String,
    val symbol: String,
    val strategy: StrategyType,
    val direction: TransactionType = TransactionType.BUY,
    val cmp: Double,
    val suggestedEntry: Double,
    val stopLoss: Double,
    val targetPrice: Double,
    val riskRewardRatio: Double,
    val confidenceScore: Double,                // 0.0 to 1.0 calibrated score
    val status: SignalStatus = SignalStatus.ACTIVE,
    val agentReasoning: String,
    val supportingIndicators: Map<String, String> = emptyMap(),
    val dataTimestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class Order(
    val id: String,
    val portfolioId: String,
    val signalId: String? = null,
    val idempotencyKey: String,
    val brokerOrderId: String? = null,
    val symbol: String,
    val transactionType: TransactionType,
    val productType: ProductType,
    val orderType: OrderType = OrderType.LIMIT,
    val quantity: Int,
    val price: Double,
    val triggerPrice: Double = 0.0,
    val status: OrderStatus = OrderStatus.PENDING_APPROVAL,
    val filledQty: Int = 0,
    val avgPrice: Double = 0.0,
    val rejectionReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class Position(
    val id: String,
    val portfolioId: String,
    val symbol: String,
    val strategy: StrategyType,
    val productType: ProductType,
    val quantity: Int,
    val avgEntryPrice: Double,
    val currentPrice: Double,
    val stopLoss: Double? = null,
    val targetPrice: Double? = null,
    val unrealizedPnl: Double = 0.0,
    val status: PositionStatus = PositionStatus.OPEN,
    val openedAt: Long = System.currentTimeMillis()
)

@Serializable
data class TradeExecution(
    val id: String,
    val orderId: String,
    val symbol: String,
    val quantity: Int,
    val executionPrice: Double,
    val brokerage: Double,
    val stt: Double,
    val exchangeCharges: Double,
    val gst: Double,
    val stampDuty: Double,
    val totalCharges: Double,
    val netAmount: Double,
    val executedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AgentAuditLog(
    val id: String,
    val runId: String,
    val signalId: String? = null,
    val agentName: String,
    val inputs: String,
    val outputs: String,
    val riskPassed: Boolean,
    val rejectionReason: String? = null,
    val latencyMs: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class DashboardSummary(
    val portfolio: Portfolio,
    val riskSettings: UserRiskSettings,
    val marketStatus: String = "MARKET_OPEN",
    val marketSentiment: String = "MODERATELY_BULLISH",
    val indices: List<MarketIndexQuote>,
    val activeSignalsCount: Int,
    val openPositionsCount: Int,
    val todayPnl: Double,
    val activeSignals: List<TradingSignal>,
    val openPositions: List<Position>
)

@Serializable
data class SignalActionRequest(
    val signalId: String,
    val action: String // "APPROVE" or "REJECT"
)

@Serializable
data class Candle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

@Serializable
data class WatchlistItem(
    val id: String,
    val symbol: String,
    val companyName: String,
    val sector: String? = null,
    val cmp: Double,
    val change: Double,
    val changePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val volume: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AddWatchlistRequest(
    val symbol: String,
    val notes: String? = null
)

@Serializable
data class StockDetails(
    val symbol: String,
    val companyName: String,
    val exchange: String = "NSE",
    val sector: String? = null,
    val industry: String? = null,
    val cmp: Double,
    val change: Double,
    val changePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val yearHigh: Double,
    val yearLow: Double,
    val volume: Long,
    val avgVolume: Long,
    val peRatio: Double,
    val marketCapCr: Double,
    val roce: Double,
    val roe: Double,
    val debtToEquity: Double,
    val ema20: Double,
    val ema50: Double,
    val rsi14: Double,
    val macdStatus: String,
    val summary: String,
    val isWatched: Boolean = false
)
