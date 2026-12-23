import Foundation

@MainActor
final class StockDetailViewModel: ObservableObject {
    let symbol: String

    @Published private(set) var details: StockDetails?
    @Published private(set) var candles: [Candle] = []
    @Published private(set) var timeframe: String = "1M"
    @Published private(set) var isLoading: Bool = true
    @Published private(set) var isChartLoading: Bool = false
    @Published private(set) var isTogglingWatchlist: Bool = false
    @Published private(set) var errorMessage: String?

    private let service: StockServiceProtocol
    private let onToast: (String) -> Void
    private let onMutated: () -> Void

    init(
        symbol: String,
        service: StockServiceProtocol,
        onToast: @escaping (String) -> Void,
        onMutated: @escaping () -> Void
    ) {
        self.symbol = symbol.uppercased()
        self.service = service
        self.onToast = onToast
        self.onMutated = onMutated
    }

    func load() async {
        isLoading = true
        errorMessage = nil
        do {
            async let detailsReq = service.getStockDetails(symbol: symbol)
            async let candlesReq = try? service.getCandles(symbol: symbol, timeframe: timeframe)
            details = try await detailsReq
            candles = await candlesReq ?? []
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoading = false
    }

    func changeTimeframe(_ newTimeframe: String) async {
        timeframe = newTimeframe
        isChartLoading = true
        defer { isChartLoading = false }
        if let bars = try? await service.getCandles(symbol: symbol, timeframe: newTimeframe) {
            candles = bars
        }
    }

    func toggleWatchlist() async {
        guard let current = details else { return }
        let wasWatched = current.isWatched
        isTogglingWatchlist = true
        defer { isTogglingWatchlist = false }

        do {
            if wasWatched {
                _ = try await service.removeFromWatchlist(symbol: symbol)
                onToast("Removed \(symbol) from watchlist")
            } else {
                _ = try await service.addToWatchlist(symbol: symbol, notes: nil)
                onToast("Added \(symbol) to watchlist")
            }
            // Only update local watched state after confirmed backend success
            details?.isWatched = !wasWatched
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }
}
