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
