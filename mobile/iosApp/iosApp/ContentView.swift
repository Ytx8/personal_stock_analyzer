import SwiftUI

struct ContentView: View {
    @ObservedObject var coordinator: AppCoordinator

    @StateObject private var dashboardVM: DashboardViewModel
    @StateObject private var marketsVM: MarketsViewModel
    @StateObject private var signalsVM: SignalsViewModel
    @StateObject private var backtestVM: BacktestViewModel
    @StateObject private var aiCopilotVM: AiCopilotViewModel

    init(coordinator: AppCoordinator) {
        self.coordinator = coordinator
        let svc = coordinator.service
        let toast: (String) -> Void = { msg in coordinator.showToast(msg) }
        let mutated: () -> Void = { coordinator.notifyDataMutated() }

        _dashboardVM = StateObject(wrappedValue: DashboardViewModel(service: svc, onToast: toast, onMutated: mutated))
        _marketsVM = StateObject(wrappedValue: MarketsViewModel(service: svc, onToast: toast, onMutated: mutated))
        _signalsVM = StateObject(wrappedValue: SignalsViewModel(service: svc, onToast: toast, onMutated: mutated))
        _backtestVM = StateObject(wrappedValue: BacktestViewModel(service: svc, onToast: toast))
        _aiCopilotVM = StateObject(wrappedValue: AiCopilotViewModel(service: svc))
    }

    var body: some View {
        NavigationStack(path: $coordinator.navigationPath) {
            ZStack(alignment: .top) {
                TabView(selection: $coordinator.selectedTab) {
                    DashboardView(
                        viewModel: dashboardVM,
                        refreshGeneration: coordinator.refreshGeneration,
                        onSelectStock: { coordinator.openStock($0) },
                        onOpenSignals: { coordinator.switchTab(.signals) },
                        onOpenSettings: { coordinator.openSettings() }
                    )
                    .tabItem { Label("Dashboard", systemImage: "square.grid.2x2.fill") }
                    .tag(MainTab.dashboard)

                    MarketsView(
                        viewModel: marketsVM,
                        refreshGeneration: coordinator.refreshGeneration,
                        onSelectStock: { coordinator.openStock($0) }
                    )
                    .tabItem { Label("Markets", systemImage: "chart.line.uptrend.xyaxis") }
                    .tag(MainTab.markets)

                    SignalsView(
                        viewModel: signalsVM,
                        refreshGeneration: coordinator.refreshGeneration,
                        onSelectStock: { coordinator.openStock($0) }
                    )
                    .tabItem { Label("Signals", systemImage: "dot.radiowaves.left.and.right") }
                    .tag(MainTab.signals)

                    BacktestView(viewModel: backtestVM)
                        .tabItem { Label("Backtest", systemImage: "play.circle.fill") }
                        .tag(MainTab.backtest)

                    AiCopilotView(
                        viewModel: aiCopilotVM,
                        onSelectStock: { coordinator.openStock($0) },
                        onOpenSettings: { coordinator.openSettings() }
                    )
                    .tabItem { Label("AI Copilot", systemImage: "sparkles") }
                    .tag(MainTab.aiCopilot)
                }
                .tint(CyberColors.neonTeal)

                if let toast = coordinator.toastMessage {
                    Text(toast)
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundColor(CyberColors.neonTeal)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                        .background(CyberColors.card)
                        .cornerRadius(12)
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(CyberColors.neonTeal.opacity(0.45), lineWidth: 1))
                        .shadow(color: .black.opacity(0.5), radius: 8, y: 4)
                        .padding(.top, 8)
                        .padding(.horizontal, 16)
                        .transition(.move(edge: .top).combined(with: .opacity))
                        .zIndex(50)
                }
            }
            .animation(.easeInOut(duration: 0.25), value: coordinator.toastMessage)
            .navigationDestination(for: RouteDestination.self) { dest in
                switch dest {
                case .stock(let symbol):
                    StockDetailView(
                        symbol: symbol,
                        service: coordinator.service,
                        onToast: { coordinator.showToast($0) },
                        onMutated: { coordinator.notifyDataMutated() }
                    )
                case .settings:
                    SettingsView(
                        service: coordinator.service,
                        onToast: { coordinator.showToast($0) },
                        onMutated: { coordinator.notifyDataMutated() }
                    )
                }
            }
        }
        .preferredColorScheme(.dark)
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 600_000_000_000)
                _ = try? await coordinator.service.health()
            }
        }
    }
}
