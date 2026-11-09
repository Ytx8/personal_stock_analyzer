package com.personaltrade.shared.domain

import kotlinx.serialization.Serializable

@Serializable
data class SharedPortfolio(
    val id: String,
    val mode: String,
    val totalCapital: Double,
    val cashBalance: Double,
    val allocatedMargin: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val unrealizedPnl: Double = 0.0
)

@Serializable
data class SharedMarketIndex(
    val symbol: String,
    val name: String,
    val currentPrice: Double,
    val change: Double,
    val changePercent: Double
)

@Serializable
data class SharedTradingSignal(
    val id: String,
    val symbol: String,
    val strategy: String,
    val direction: String,
    val cmp: Double,
    val suggestedEntry: Double,
    val stopLoss: Double,
    val targetPrice: Double,
    val riskRewardRatio: Double,
    val confidenceScore: Double,
    val status: String,
    val agentReasoning: String,
    val supportingIndicators: Map<String, String> = emptyMap(),
    val dataTimestamp: Long
)

@Serializable
data class SharedPosition(
    val id: String,
    val symbol: String,
    val strategy: String,
    val quantity: Int,
    val avgEntryPrice: Double,
    val currentPrice: Double,
    val unrealizedPnl: Double = 0.0,
    val status: String
)

@Serializable
data class SharedRiskSettings(
    val id: String,
    val totalCapital: Double,
    val maxRiskPerTradePct: Double,
    val maxDailyLossPct: Double,
    val maxCapitalPerTradePct: Double,
    val minRiskRewardRatio: Double,
    val maxOpenPositions: Int,
    val emergencyKillSwitch: Boolean
)

@Serializable
data class SharedDashboardData(
    val portfolio: SharedPortfolio,
    val riskSettings: SharedRiskSettings,
    val marketStatus: String,
    val marketSentiment: String,
    val indices: List<SharedMarketIndex>,
    val activeSignalsCount: Int,
    val openPositionsCount: Int,
    val todayPnl: Double,
    val activeSignals: List<SharedTradingSignal>,
    val openPositions: List<SharedPosition>
)

@Serializable
data class SharedSignalActionRequest(
    val signalId: String,
    val action: String // "APPROVE" or "REJECT"
)

@Serializable
data class SharedCandle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

@Serializable
data class SharedWatchlistItem(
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
    val addedAt: Long = 0L
)

@Serializable
data class SharedAddWatchlistRequest(
    val symbol: String,
    val notes: String? = null
)

@Serializable
data class SharedStockDetails(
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

@Serializable
data class SharedAiChatRequest(
    val query: String,
    val contextSymbol: String? = null
)

@Serializable
data class SharedAiChatResponse(
    val reply: String,
    val groundedStock: String? = null,
    val suggestedAction: String? = null,
    val riskWarning: String,
    val sources: List<String>
)

@Serializable
data class SharedAiDailyInsight(
    val marketRegime: String,
    val marketSentiment: String,
    val niftyTrend: String,
    val vixLevel: Double,
    val sectorLeadership: List<String>,
    val dailyKeyHighlights: List<String>,
    val riskAdvisory: String
)

@Serializable
data class SharedBacktestTrade(
    val tradeNumber: Int,
    val entryDate: Long,
    val exitDate: Long,
    val entryPrice: Double,
    val exitPrice: Double,
    val quantity: Int,
    val outcome: String,
    val grossPnl: Double,
    val transactionCharges: Double,
    val netPnl: Double,
    val returnPct: Double
)

@Serializable
data class SharedBacktestReport(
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
    val trades: List<SharedBacktestTrade>
)

@Serializable
data class SharedRunBacktestRequest(
    val symbol: String = "RELIANCE",
    val strategy: String = "SWING",
    val initialCapital: Double = 100000.0,
    val timeframe: String = "1M"
)
