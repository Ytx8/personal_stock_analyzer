import Foundation

enum ApiError: LocalizedError {
    case invalidUrl
    case serverError(String)
    case unauthorized(Int)
    case cancelled
    case timeout(String)

    var errorDescription: String? {
        switch self {
        case .invalidUrl:
            return "Invalid backend URL configured in Settings."
        case .serverError(let message):
            return message
        case .unauthorized(let code):
            return "Authentication failed (HTTP \(code)). Check your API key in Settings."
        case .cancelled:
            return "Backend configuration changed. Request cancelled."
        case .timeout(let msg):
            return msg
        }
    }
}

private struct BackendErrorPayload: Decodable {
    let reason: String?
    let error: String?
    let message: String?
}

actor ApiClient {
    static let shared = ApiClient()
    static let defaultRenderURL = "https://personal-stock-analyzer.onrender.com"
    static let localSimulatorURL = "http://127.0.0.1:8085"
    private static let urlDefaultsKey = "psa_ios_backend_url"

    private var cachedBaseUrl: String?
    private var resolutionEpoch: Int = 0
    private var activeWakeTask: Task<Void, Error>?
    private var activeWakeEpoch: Int = -1

    private let session: URLSession = {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 50
        config.timeoutIntervalForResource = 55
        return URLSession(configuration: config)
    }()

    nonisolated static func getConfiguredBaseUrl() -> String {
        let saved = UserDefaults.standard.string(forKey: urlDefaultsKey)?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return saved.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
    }

    func setConfiguredBaseUrl(_ url: String) {
        let cleaned = url
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        if cleaned.isEmpty {
            UserDefaults.standard.removeObject(forKey: Self.urlDefaultsKey)
        } else {
            UserDefaults.standard.set(cleaned, forKey: Self.urlDefaultsKey)
        }
        resetResolution()
    }

    func setApiKey(_ key: String) {
        KeychainHelper.saveApiKey(key)
        resetResolution()
    }

    func resetResolution() {
        resolutionEpoch += 1
        cachedBaseUrl = nil
        activeWakeTask?.cancel()
        activeWakeTask = nil
    }

    private func resolveWorkingBaseUrl() async -> String {
        if let cached = cachedBaseUrl {
            return cached
        }

        let myEpoch = resolutionEpoch
        let configured = Self.getConfiguredBaseUrl()
        if !configured.isEmpty {
            if myEpoch == resolutionEpoch {
                cachedBaseUrl = configured
            }
            return configured
        }

        // Fast 1.5s local check on iOS Simulator before falling back to Render cloud
        #if targetEnvironment(simulator)
        if let localHealth = URL(string: "\(Self.localSimulatorURL)/health") {
            var req = URLRequest(url: localHealth)
            req.timeoutInterval = 1.5
            let apiKey = KeychainHelper.loadApiKey()
            if !apiKey.isEmpty { req.setValue(apiKey, forHTTPHeaderField: "X-API-KEY") }

            if let (_, response) = try? await session.data(for: req),
               let http = response as? HTTPURLResponse,
               (200...299).contains(http.statusCode) {
                if myEpoch == resolutionEpoch {
                    cachedBaseUrl = Self.localSimulatorURL
                    return Self.localSimulatorURL
                }
                return await resolveWorkingBaseUrl()
            }
        }
        #endif

        if myEpoch != resolutionEpoch {
            return await resolveWorkingBaseUrl()
        }

        cachedBaseUrl = Self.defaultRenderURL
        return Self.defaultRenderURL
    }

    func wakeUpBackend(
        maxWaitSec: Int = 90,
        onProgress: @MainActor @escaping (WakeUpProgress) -> Void
    ) async throws {
        if let existing = activeWakeTask, activeWakeEpoch == resolutionEpoch {
            return try await existing.value
        }

        let myEpoch = resolutionEpoch
        let task = Task<Void, Error> {
            let base = await resolveWorkingBaseUrl()
            guard myEpoch == resolutionEpoch, !Task.isCancelled else {
                throw ApiError.cancelled
            }
            guard let healthUrl = URL(string: "\(base)/health") else {
                throw ApiError.invalidUrl
            }

            let start = Date()
            var attempt = 0

            while Date().timeIntervalSince(start) < Double(maxWaitSec) {
                try Task.checkCancellation()
                guard myEpoch == resolutionEpoch else {
                    throw ApiError.cancelled
                }

                attempt += 1
                let elapsed = Int(Date().timeIntervalSince(start))
                await onProgress(WakeUpProgress(attempt: attempt, elapsedSec: elapsed))

                var req = URLRequest(url: healthUrl)
                req.timeoutInterval = 15
                let apiKey = KeychainHelper.loadApiKey()
                if !apiKey.isEmpty {
                    req.setValue(apiKey, forHTTPHeaderField: "X-API-KEY")
                }

                do {
                    let (_, response) = try await session.data(for: req)
                    guard myEpoch == resolutionEpoch else { throw ApiError.cancelled }

                    if let http = response as? HTTPURLResponse {
                        if (200...299).contains(http.statusCode) {
                            return
                        }
                        if http.statusCode == 401 || http.statusCode == 403 {
                            throw ApiError.unauthorized(http.statusCode)
                        }
                    }
                } catch let err as ApiError {
                    throw err
                } catch is CancellationError {
                    throw ApiError.cancelled
                } catch {
                    // Retry after brief pause while Render wakes up
                }

                let elapsedAfterPing = Int(Date().timeIntervalSince(start))
                await onProgress(WakeUpProgress(attempt: attempt, elapsedSec: elapsedAfterPing))

                try await Task.sleep(nanoseconds: 2_500_000_000)
            }

            throw ApiError.timeout("Server is still waking up after \(maxWaitSec)s. Tap Retry Connection.")
        }

        activeWakeEpoch = myEpoch
        activeWakeTask = task
        do {
            try await task.value
            if activeWakeEpoch == myEpoch {
                activeWakeTask = nil
            }
        } catch {
            if activeWakeEpoch == myEpoch {
                activeWakeTask = nil
            }
            throw error
        }
    }

    private func request<T: Decodable>(
        _ path: String,
        method: String = "GET",
        bodyData: Data? = nil
    ) async throws -> T {
        let myEpoch = resolutionEpoch
        let base = await resolveWorkingBaseUrl()
        guard myEpoch == resolutionEpoch else { throw ApiError.cancelled }

        guard let url = URL(string: "\(base)\(path)") else {
            throw ApiError.invalidUrl
        }

        var req = URLRequest(url: url)
        req.httpMethod = method
        req.timeoutInterval = base == Self.localSimulatorURL ? 15 : 50
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        let apiKey = KeychainHelper.loadApiKey()
        if !apiKey.isEmpty {
            req.setValue(apiKey, forHTTPHeaderField: "X-API-KEY")
        }
        req.httpBody = bodyData

        let (data, response) = try await session.data(for: req)
        guard myEpoch == resolutionEpoch else { throw ApiError.cancelled }

        guard let http = response as? HTTPURLResponse else {
            throw ApiError.serverError("Invalid server response.")
        }

        if !(200...299).contains(http.statusCode) {
            if http.statusCode == 401 || http.statusCode == 403 {
                throw ApiError.unauthorized(http.statusCode)
            }
            if let decodedErr = try? JSONDecoder().decode(BackendErrorPayload.self, from: data),
               let msg = decodedErr.reason ?? decodedErr.error ?? decodedErr.message,
               !msg.isEmpty {
                throw ApiError.serverError(msg)
            }
            let raw = String(data: data, encoding: .utf8) ?? ""
            throw ApiError.serverError(raw.isEmpty ? "HTTP \(http.statusCode)" : raw)
        }

        return try JSONDecoder().decode(T.self, from: data)
    }

    // MARK: - API Endpoints

    func health() async throws -> HealthResponse {
        try await request("/health")
    }

    func getDashboard() async throws -> DashboardSummary {
        try await request("/api/v1/dashboard")
    }

    func getSignals() async throws -> [TradingSignal] {
        try await request("/api/v1/signals")
    }

    func actOnSignal(signalId: String, action: String) async throws -> SignalActionResponse {
        let payload = try JSONEncoder().encode(["signalId": signalId, "action": action])
        return try await request("/api/v1/signals/action", method: "POST", bodyData: payload)
    }

    func triggerScan() async throws -> TriggerScanResult {
        try await request("/api/v1/intelligence/trigger-scan", method: "POST")
    }

    func getWatchlist() async throws -> [WatchlistItem] {
        try await request("/api/v1/watchlist")
    }

    func addToWatchlist(symbol: String, notes: String? = nil) async throws -> [WatchlistItem] {
        struct AddBody: Encodable {
            let symbol: String
            let notes: String?
        }
        let payload = try JSONEncoder().encode(AddBody(symbol: symbol, notes: notes))
        return try await request("/api/v1/watchlist", method: "POST", bodyData: payload)
    }

    func removeFromWatchlist(symbol: String) async throws -> [String: String] {
        let encoded = symbol.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? symbol
        return try await request("/api/v1/watchlist/\(encoded)", method: "DELETE")
    }

    func getStockDetails(symbol: String) async throws -> StockDetails {
        let encoded = symbol.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? symbol
        return try await request("/api/v1/stocks/\(encoded)")
    }

    func getCandles(symbol: String, timeframe: String = "1M") async throws -> [Candle] {
        let encodedSym = symbol.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? symbol
        let encodedTf = timeframe.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? timeframe
        return try await request("/api/v1/stocks/\(encodedSym)/candles?timeframe=\(encodedTf)")
    }

    func runBacktest(_ req: RunBacktestRequest) async throws -> BacktestReport {
        let payload = try JSONEncoder().encode(req)
        return try await request("/api/v1/backtest/run", method: "POST", bodyData: payload)
    }

    func askAi(query: String, contextSymbol: String? = nil) async throws -> AiChatResponse {
        struct ChatBody: Encodable {
            let query: String
            let contextSymbol: String?
        }
        let payload = try JSONEncoder().encode(ChatBody(query: query, contextSymbol: contextSymbol))
        return try await request("/api/v1/ai/chat", method: "POST", bodyData: payload)
    }

    func getAiInsights() async throws -> AiDailyInsight {
        try await request("/api/v1/ai/insights")
    }

    func toggleKillSwitch(activate: Bool) async throws -> KillSwitchResponse {
        let payload = try JSONEncoder().encode(["activate": activate])
        return try await request("/api/v1/risk/kill-switch", method: "POST", bodyData: payload)
    }

    func updateCapital(_ capital: Double) async throws -> UpdateCapitalResponse {
        let payload = try JSONEncoder().encode(["capital": capital])
        return try await request("/api/v1/portfolio/capital", method: "POST", bodyData: payload)
    }

    func updateRiskSettings(_ settings: UserRiskSettings) async throws -> UserRiskSettings {
        let payload = try JSONEncoder().encode(settings)
        return try await request("/api/v1/risk/settings", method: "POST", bodyData: payload)
    }
}
