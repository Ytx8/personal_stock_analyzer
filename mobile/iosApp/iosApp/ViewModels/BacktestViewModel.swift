import Foundation

@MainActor
final class BacktestViewModel: ObservableObject {
    @Published var selectedSymbol = "RELIANCE"
    @Published var selectedStrategy = "SWING"
    @Published var selectedCapital: Double = 100000
    @Published var selectedTimeframe = "1M"
    @Published private(set) var report: BacktestReport?
    @Published private(set) var isRunning = false

    let stocks = [
        "RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK", "TATAMOTORS",
        "BHARTIARTL", "LT", "SBIN", "BAJFINANCE", "TITAN", "SUNPHARMA",
        "TRENT", "HAL", "BEL", "ITC", "M&M", "HCLTECH", "MARUTI", "ZOMATO"
    ]
    let strategies = ["SWING", "LONG_TERM", "INTRADAY"]
    let capitalTiers: [(label: String, value: Double)] = [
        ("₹50,000", 50000),
        ("₹1 Lakh", 100000),
        ("₹2.5 Lakh", 250000),
        ("₹5 Lakh", 500000),
        ("₹10 Lakh", 1000000)
    ]
    let horizons = ["1W", "1M", "1Y"]

    private let service: StockServiceProtocol
    private let onToast: (String) -> Void

    init(service: StockServiceProtocol, onToast: @escaping (String) -> Void) {
        self.service = service
        self.onToast = onToast
    }

    func runBacktest() async {
        isRunning = true
        defer { isRunning = false }
        do {
            let req = RunBacktestRequest(
                symbol: selectedSymbol,
                strategy: selectedStrategy,
                initialCapital: selectedCapital,
                timeframe: selectedTimeframe
            )
            report = try await service.runBacktest(req)
        } catch {
            onToast("Backtest failed: \(error.localizedDescription)")
        }
    }
}
