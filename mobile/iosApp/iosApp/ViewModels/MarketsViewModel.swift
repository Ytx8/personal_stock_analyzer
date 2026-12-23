import Foundation

@MainActor
final class MarketsViewModel: ObservableObject {
    @Published private(set) var items: [WatchlistItem] = []
    @Published private(set) var isLoading: Bool = false
    @Published var searchQuery: String = ""
    @Published var customSymbol: String = ""

    private let service: StockServiceProtocol
    private let onToast: (String) -> Void
    private let onMutated: () -> Void

    private let nseUniverse = [
        "RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK", "TATAMOTORS",
        "BHARTIARTL", "LT", "SBIN", "BAJFINANCE", "TITAN", "SUNPHARMA",
        "TRENT", "HAL", "BEL", "NTPC", "POWERGRID", "ONGC",
        "M&M", "COALINDIA", "ASIANPAINT", "ITC", "AXISBANK", "KOTAKBANK",
        "MARUTI", "HCLTECH", "ULTRACEMCO", "WIPRO", "JSWSTEEL", "NESTLEIND",
        "DIVISLAB", "ZOMATO", "VBL", "JIOFIN", "BAJAJ-AUTO"
    ]

    init(
        service: StockServiceProtocol,
        onToast: @escaping (String) -> Void,
        onMutated: @escaping () -> Void
    ) {
        self.service = service
        self.onToast = onToast
        self.onMutated = onMutated
    }

    var availableQuickAdd: [String] {
        let watched = Set(items.map { $0.symbol.uppercased() })
        return nseUniverse.filter { !watched.contains($0) }
    }

    var filteredItems: [WatchlistItem] {
        let q = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !q.isEmpty else { return items }
        return items.filter {
            $0.symbol.lowercased().contains(q) ||
            $0.companyName.lowercased().contains(q) ||
            ($0.sector ?? "").lowercased().contains(q)
        }
    }

    func loadWatchlist() async {
        isLoading = true
        defer { isLoading = false }
        do {
            items = try await service.getWatchlist()
        } catch {
            onToast(error.localizedDescription)
        }
    }

    func addSymbol(_ symbol: String) async {
        let sym = symbol.uppercased()
        do {
            items = try await service.addToWatchlist(symbol: sym, notes: nil)
            onToast("Added \(sym) to watchlist")
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }

    func removeSymbol(_ symbol: String) async {
        let sym = symbol.uppercased()
        do {
            _ = try await service.removeFromWatchlist(symbol: sym)
            items.removeAll { $0.symbol.uppercased() == sym }
            onToast("Removed \(sym) from watchlist")
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }
}
