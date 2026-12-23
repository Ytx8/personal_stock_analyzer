import Foundation

@MainActor
final class AiCopilotViewModel: ObservableObject {
    @Published private(set) var messages: [ChatMessageItem] = [
        ChatMessageItem(
            id: "welcome",
            isUser: false,
            text: "Hello! I am your Personal AI Trading Assistant grounded in NSE fundamentals, EMA/RSI indicators, and deterministic risk guardrails. Ask me about any stock.",
            groundedStock: nil,
            riskWarning: nil,
            sources: []
        )
    ]
    @Published var inputText: String = ""
    @Published private(set) var isTyping: Bool = false
    @Published private(set) var insights: AiDailyInsight?
    @Published var showInsightsSheet: Bool = false

    let suggestedPrompts = [
        "Analyse Reliance Industries",
        "Find stocks showing bullish momentum",
        "What is the current market sentiment?",
        "What are the risks of trading TCS?"
    ]

    private let service: StockServiceProtocol

    init(service: StockServiceProtocol) {
        self.service = service
    }

    func loadInsights() async {
        insights = try? await service.getAiInsights()
    }

    func sendMessage(_ raw: String? = nil) async {
        let candidate = raw ?? inputText
        let trimmed = candidate.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, !isTyping else { return }

        if raw == nil {
            inputText = ""
        }

        messages.append(ChatMessageItem(
            id: "u-\(UUID().uuidString)",
            isUser: true,
            text: trimmed,
            groundedStock: nil,
            riskWarning: nil,
            sources: []
        ))

        isTyping = true
        defer { isTyping = false }

        do {
            let res = try await service.askAi(query: trimmed, contextSymbol: nil)
            messages.append(ChatMessageItem(
                id: "a-\(UUID().uuidString)",
                isUser: false,
                text: res.reply,
                groundedStock: res.groundedStock,
                riskWarning: res.riskWarning,
                sources: res.sources
            ))
        } catch {
            messages.append(ChatMessageItem(
                id: "e-\(UUID().uuidString)",
                isUser: false,
                text: "Could not reach AI service: \(error.localizedDescription)",
                groundedStock: nil,
                riskWarning: nil,
                sources: []
            ))
        }
    }
}
