import Foundation

struct Portfolio: Codable {
    let id: String
    let mode: String
    var totalCapital: Double
    var cashBalance: Double
    let allocatedMargin: Double
    let realizedPnl: Double
    let unrealizedPnl: Double
}

struct UserRiskSettings: Codable {
    let id: String
    let portfolioId: String
    var totalCapital: Double
    var maxRiskPerTradePct: Double
    var maxDailyLossPct: Double
    var maxCapitalPerTradePct: Double
    var minRiskRewardRatio: Double
    var maxOpenPositions: Int
    var emergencyKillSwitch: Bool
}

struct MarketIndexQuote: Codable, Identifiable {
    var id: String { symbol }
    let symbol: String
    let name: String
    let currentPrice: Double
    let change: Double
    let changePercent: Double
    let high: Double
    let low: Double
}

struct TradingSignal: Codable, Identifiable {
    let id: String
    let symbol: String
    let strategy: String
    let direction: String
    let cmp: Double
    let suggestedEntry: Double
    let stopLoss: Double
    let targetPrice: Double
    let riskRewardRatio: Double
    let confidenceScore: Double
    let status: String
    let agentReasoning: String
    let dataTimestamp: Int64
}

struct Position: Codable, Identifiable {
    let id: String
    let symbol: String
    let strategy: String
    let quantity: Int
    let avgEntryPrice: Double
    let currentPrice: Double
    let unrealizedPnl: Double
    let status: String
}

struct DashboardSummary: Codable {
    let portfolio: Portfolio
    let riskSettings: UserRiskSettings
    let marketStatus: String
    let marketSentiment: String
    let indices: [MarketIndexQuote]
    let activeSignalsCount: Int
    let openPositionsCount: Int
    let todayPnl: Double
    let activeSignals: [TradingSignal]
    let openPositions: [Position]
}

struct WatchlistItem: Codable, Identifiable {
    let id: String
    let symbol: String
    let companyName: String
    let sector: String?
    let cmp: Double
    let change: Double
    let changePercent: Double
    let dayHigh: Double
    let dayLow: Double
    let volume: Int64
    let addedAt: Int64
}

struct StockDetails: Codable {
    let symbol: String
    let companyName: String
    let exchange: String
    let sector: String?
    let industry: String?
    let cmp: Double
    let change: Double
    let changePercent: Double
    let dayHigh: Double
    let dayLow: Double
    let yearHigh: Double
    let yearLow: Double
    let volume: Int64
    let avgVolume: Int64
    let peRatio: Double
    let marketCapCr: Double
    let roce: Double
    let roe: Double
    let debtToEquity: Double
    let ema20: Double
    let ema50: Double
    let rsi14: Double
    let macdStatus: String
    let summary: String
    var isWatched: Bool
}

struct Candle: Codable, Identifiable {
    var id: Int64 { timestamp }
    let timestamp: Int64
    let open: Double
    let high: Double
    let low: Double
    let close: Double
    let volume: Int64
}

struct BacktestTrade: Codable, Identifiable {
    var id: Int { tradeNumber }
    let tradeNumber: Int
    let entryDate: Int64
    let exitDate: Int64
    let entryPrice: Double
    let exitPrice: Double
    let quantity: Int
    let outcome: String
    let grossPnl: Double
    let transactionCharges: Double
    let netPnl: Double
    let returnPct: Double
}

struct BacktestReport: Codable {
    let symbol: String
    let strategy: String
    let initialCapital: Double
    let finalEquity: Double
    let netProfit: Double
    let roiPercent: Double
    let totalTrades: Int
    let winningTrades: Int
    let losingTrades: Int
    let winRatePercent: Double
    let profitFactor: Double
    let maxDrawdownPercent: Double
    let maxDrawdownAmount: Double
    let sharpeRatio: Double
    let averageWin: Double
    let averageLoss: Double
    let totalChargesPaid: Double
    let trades: [BacktestTrade]
}

struct RunBacktestRequest: Codable {
    let symbol: String
    let strategy: String
    let initialCapital: Double
    let timeframe: String
}

struct AiChatResponse: Codable {
    let reply: String
    let groundedStock: String?
    let suggestedAction: String?
    let riskWarning: String
    let sources: [String]
}

struct AiDailyInsight: Codable {
    let marketRegime: String
    let marketSentiment: String
    let niftyTrend: String
    let vixLevel: Double
    let sectorLeadership: [String]
    let dailyKeyHighlights: [String]
    let riskAdvisory: String
}

struct TriggerScanResult: Codable {
    let status: String
    let totalScanned: Int
    let newSignalsGenerated: Int
}

struct SignalActionResponse: Codable {
    let status: String
    let message: String?
    let reason: String?
}

struct KillSwitchResponse: Codable {
    let status: String
    let emergencyKillSwitch: Bool
    let message: String
}

struct UpdateCapitalResponse: Codable {
    let status: String
    let totalCapital: Double
}

struct HealthResponse: Codable {
    let status: String
}

struct WakeUpProgress: Equatable {
    let attempt: Int
    let elapsedSec: Int
}

struct ChatMessageItem: Identifiable {
    let id: String
    let isUser: Bool
    let text: String
    let groundedStock: String?
    let riskWarning: String?
    let sources: [String]
}
