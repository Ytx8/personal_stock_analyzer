import Foundation

@MainActor
final class DashboardViewModel: ObservableObject {
    @Published private(set) var dashboard: DashboardSummary?
    @Published private(set) var topMarkets: [WatchlistItem] = []
    @Published private(set) var vixLevel: Double?
    @Published private(set) var isLoading: Bool = true
    @Published private(set) var wakeStatus: WakeUpProgress?
    @Published private(set) var isScanning: Bool = false
    @Published private(set) var errorMessage: String?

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

    func load(forceReconnect: Bool = false) async {
        if forceReconnect {
            await service.resetResolution()
        }
        isLoading = dashboard == nil
        errorMessage = nil

        do {
            try await service.wakeUpBackend(maxWaitSec: 90) { [weak self] progress in
                self?.wakeStatus = progress
            }
            wakeStatus = nil

            async let dashReq = service.getDashboard()
            async let wlReq = try? service.getWatchlist()
            async let insReq = try? service.getAiInsights()

            dashboard = try await dashReq
            if let wl = await wlReq { topMarkets = wl }
            if let ins = await insReq { vixLevel = ins.vixLevel }
        } catch {
            wakeStatus = nil
            errorMessage = error.localizedDescription
        }

        isLoading = false
    }

    func triggerScan() async {
        isScanning = true
        defer { isScanning = false }
        do {
            let res = try await service.triggerScan()
            onToast("Scanned \(res.totalScanned) NSE stocks · \(res.newSignalsGenerated) new signals")
            await load()
            onMutated()
        } catch {
            onToast("Scan failed: \(error.localizedDescription)")
        }
    }

    func toggleKillSwitch(_ activate: Bool) async {
        do {
            let res = try await service.toggleKillSwitch(activate: activate)
            onToast(res.message)
            await load()
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }

    func actOnSignal(id: String, action: String) async {
        do {
            let res = try await service.actOnSignal(signalId: id, action: action)
            onToast(res.message ?? "Signal \(action == "APPROVE" ? "approved & placed" : "rejected")")
            await load()
            onMutated()
        } catch {
            onToast(error.localizedDescription)
        }
    }
}
