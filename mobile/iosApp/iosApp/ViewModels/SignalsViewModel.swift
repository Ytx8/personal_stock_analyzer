import Foundation

@MainActor
final class SignalsViewModel: ObservableObject {
    @Published private(set) var signals: [TradingSignal] = []
    @Published private(set) var isLoading: Bool = false
    @Published private(set) var isScanning: Bool = false
    @Published var statusFilter: String = "ACTIVE"

    let filters = ["ACTIVE", "EXECUTED", "REJECTED", "ALL"]

    private let service: StockServiceProtocol
    private let onToast: (String) -> Void
    private let onMutated: () -> Void

    init(
        service: StockServiceProtocol,
        onToast: @escaping (String) -> Void,
        onMutated: @escaping () -> Void
    ) {
        self.service = service
        self.onToast = onToast
        self.onMutated = onMutated
    }

    var filteredSignals: [TradingSignal] {
        if statusFilter == "ALL" { return signals }
        return signals.filter { $0.status == statusFilter }
    }

    func loadSignals() async {
        isLoading = signals.isEmpty
        defer { isLoading = false }
        do {
            signals = try await service.getSignals()
        } catch {
            onToast(error.localizedDescription)
        }
    }

    func triggerScan() async {
        isScanning = true
        defer { isScanning = false }
        do {
            let res = try await service.triggerScan()
            onToast("Scanned \(res.totalScanned) NSE stocks · \(res.newSignalsGenerated) new signals")
            await loadSignals()
            onMutated()
        } catch {
            onToast("Scan failed: \(error.localizedDescription)")
        }
    }

    func actOnSignal(id: String, action: String) async {
        do {
            let res = try await service.actOnSignal(signalId: id, action: action)
            onToast(res.message ?? "Signal \(action == "APPROVE" ? "approved & placed" : "rejected")")
            await loadSignals()
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }
}
