import SwiftUI

enum MainTab: Hashable {
    case dashboard
    case markets
    case signals
    case backtest
    case aiCopilot
}

enum RouteDestination: Hashable {
    case stock(String)
    case settings
}

/// Coordinates root navigation, selected tab, toast banners, and cross-screen refresh ticks.
/// Does not hold domain state or execute API requests.
@MainActor
final class AppCoordinator: ObservableObject {
    @Published var selectedTab: MainTab = .dashboard
    @Published var navigationPath = NavigationPath()
    @Published var toastMessage: String?
    @Published var refreshGeneration: Int = 0

    let service: StockServiceProtocol
    private var toastDismissTask: Task<Void, Never>?

    init(service: StockServiceProtocol = ApiClient.shared) {
        self.service = service
    }

    func openStock(_ symbol: String) {
        navigationPath.append(RouteDestination.stock(symbol.uppercased()))
    }

    func openSettings() {
        navigationPath.append(RouteDestination.settings)
    }

    func switchTab(_ tab: MainTab) {
        selectedTab = tab
    }

    func notifyDataMutated() {
        refreshGeneration += 1
    }

    func showToast(_ message: String) {
        toastDismissTask?.cancel()
        toastMessage = message
        toastDismissTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 4_000_000_000)
            guard !Task.isCancelled else { return }
            self?.toastMessage = nil
        }
    }
}
