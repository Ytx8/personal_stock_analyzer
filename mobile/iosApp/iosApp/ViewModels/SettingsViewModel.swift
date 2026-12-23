import Foundation

@MainActor
final class SettingsViewModel: ObservableObject {
    @Published var backendUrl: String
    @Published var apiKey: String

    @Published var capitalInput: String = "100000"
    @Published var maxRiskPct: String = "1.50"
    @Published var maxAllocPct: String = "30"
    @Published var minRR: String = "2.0"
    @Published var maxPositions: String = "5"

    @Published var validationError: String?
    @Published private(set) var isSaving: Bool = false
    @Published private(set) var loadedRiskSettings: UserRiskSettings?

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
        let configured = service.configuredBaseUrl()
        self.backendUrl = configured.isEmpty ? ApiClient.defaultRenderURL : configured
        self.apiKey = service.loadStoredApiKey()
    }

    func loadCurrentSettings() async {
        do {
            let dash = try await service.getDashboard()
            loadedRiskSettings = dash.riskSettings
            capitalInput = String(Int(dash.portfolio.totalCapital))
            maxRiskPct = String(format: "%.2f", dash.riskSettings.maxRiskPerTradePct * 100)
            maxAllocPct = String(format: "%.0f", dash.riskSettings.maxCapitalPerTradePct * 100)
            minRR = String(format: "%.1f", dash.riskSettings.minRiskRewardRatio)
            maxPositions = "\(dash.riskSettings.maxOpenPositions)"
        } catch {
            // Keep editable inputs if server is temporarily unreachable
        }
    }

    func saveConnection() async {
        await service.setConfiguredBaseUrl(backendUrl)
        await service.setApiKey(apiKey)
        onToast("Connection settings saved")
        onMutated()
        await loadCurrentSettings()
    }

    func resetToRenderDefault() async {
        backendUrl = ApiClient.defaultRenderURL
        await service.setConfiguredBaseUrl(ApiClient.defaultRenderURL)
        onToast("Switched to Render cloud backend")
        onMutated()
        await loadCurrentSettings()
    }

    func saveCapitalOnly() async {
        validationError = nil
        guard let cap = validatedCapital() else { return }

        isSaving = true
        defer { isSaving = false }
        do {
            _ = try await service.updateCapital(cap)
            onToast("Portfolio capital updated to \(Formatters.inr(cap, decimals: 0))")
            onMutated()
            await loadCurrentSettings()
        } catch {
            validationError = error.localizedDescription
        }
    }

    func saveGuardrails() async {
        validationError = nil
        guard let baseSettings = loadedRiskSettings else {
            validationError = "Risk profile not loaded yet. Please reconnect first."
            return
        }
        guard let cap = validatedCapital() else { return }

        guard let riskPct = Double(maxRiskPct.trimmingCharacters(in: .whitespaces)),
              riskPct.isFinite, riskPct >= 0.1, riskPct <= 25 else {
            validationError = "Max risk per trade must be between 0.1% and 25%."
            return
        }
        guard let allocPct = Double(maxAllocPct.trimmingCharacters(in: .whitespaces)),
              allocPct.isFinite, allocPct >= 1, allocPct <= 100 else {
            validationError = "Max allocation per stock must be between 1% and 100%."
            return
        }
        guard riskPct <= allocPct else {
            validationError = "Max risk per trade (%) cannot exceed max allocation per stock (%)."
            return
        }
        guard let rr = Double(minRR.trimmingCharacters(in: .whitespaces)),
              rr.isFinite, rr >= 1.0, rr <= 20.0 else {
            validationError = "Minimum Risk:Reward ratio must be between 1.0 and 20.0."
            return
        }
        guard let posInt = Int(maxPositions.trimmingCharacters(in: .whitespaces)),
              posInt >= 1, posInt <= 50 else {
            validationError = "Max open positions must be a whole number between 1 and 50."
            return
        }

        var updated = baseSettings
        updated.totalCapital = cap
        updated.maxRiskPerTradePct = (riskPct / 100.0 * 10000).rounded() / 10000
        updated.maxCapitalPerTradePct = (allocPct / 100.0 * 10000).rounded() / 10000
        updated.minRiskRewardRatio = (rr * 100).rounded() / 100
        updated.maxOpenPositions = posInt

        isSaving = true
        defer { isSaving = false }
        do {
            loadedRiskSettings = try await service.updateRiskSettings(updated)
            onToast("Risk engine parameters saved")
            onMutated()
        } catch {
            validationError = error.localizedDescription
        }
    }

    private func validatedCapital() -> Double? {
        guard let val = Double(capitalInput.trimmingCharacters(in: .whitespaces)),
              val.isFinite, val >= 100, val <= 100_000_000 else {
            validationError = "Portfolio capital must be between ₹100 and ₹10,00,00,000."
            return nil
        }
        return val
    }
}
