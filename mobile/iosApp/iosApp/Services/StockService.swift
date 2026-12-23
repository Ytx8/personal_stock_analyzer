import Foundation

/// Abstraction over backend networking so ViewModels remain testable and decoupled from ApiClient.
protocol StockServiceProtocol: Sendable {
    func configuredBaseUrl() -> String
    func loadStoredApiKey() -> String
    func setConfiguredBaseUrl(_ url: String) async
    func setApiKey(_ key: String) async
    func resetResolution() async

    func wakeUpBackend(maxWaitSec: Int, onProgress: @MainActor @escaping (WakeUpProgress) -> Void) async throws
    func health() async throws -> HealthResponse
    func getDashboard() async throws -> DashboardSummary
    func getSignals() async throws -> [TradingSignal]
    func actOnSignal(signalId: String, action: String) async throws -> SignalActionResponse
    func triggerScan() async throws -> TriggerScanResult
    func getWatchlist() async throws -> [WatchlistItem]
    func addToWatchlist(symbol: String, notes: String?) async throws -> [WatchlistItem]
    func removeFromWatchlist(symbol: String) async throws -> [String: String]
    func getStockDetails(symbol: String) async throws -> StockDetails
    func getCandles(symbol: String, timeframe: String) async throws -> [Candle]
    func runBacktest(_ req: RunBacktestRequest) async throws -> BacktestReport
    func askAi(query: String, contextSymbol: String?) async throws -> AiChatResponse
    func getAiInsights() async throws -> AiDailyInsight
    func toggleKillSwitch(activate: Bool) async throws -> KillSwitchResponse
    func updateCapital(_ capital: Double) async throws -> UpdateCapitalResponse
    func updateRiskSettings(_ settings: UserRiskSettings) async throws -> UserRiskSettings
}

extension ApiClient: StockServiceProtocol {
    nonisolated func configuredBaseUrl() -> String {
        ApiClient.getConfiguredBaseUrl()
    }

    nonisolated func loadStoredApiKey() -> String {
        KeychainHelper.loadApiKey()
    }
}
