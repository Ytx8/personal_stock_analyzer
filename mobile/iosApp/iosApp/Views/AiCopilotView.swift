import SwiftUI

struct AiCopilotView: View {
    @ObservedObject var viewModel: AiCopilotViewModel
    let onSelectStock: (String) -> Void
    let onOpenSettings: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(viewModel.suggestedPrompts, id: \.self) { prompt in
                        Button {
                            Task { await viewModel.sendMessage(prompt) }
                        } label: {
                            HStack(spacing: 5) {
                                Image(systemName: "sparkles")
                                    .font(.system(size: 10))
                                    .foregroundColor(CyberColors.neonTeal)
                                Text(prompt)
                                    .font(.system(size: 11, weight: .medium))
                                    .foregroundColor(.white)
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 7)
                            .background(CyberColors.elevated)
                            .cornerRadius(9)
                            .overlay(RoundedRectangle(cornerRadius: 9).stroke(CyberColors.border, lineWidth: 1))
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 10)
            }

            Divider().background(CyberColors.border)

            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(spacing: 12) {
                        ForEach(viewModel.messages) { msg in
                            bubble(msg).id(msg.id)
                        }

                        if viewModel.isTyping {
                            HStack(spacing: 8) {
                                ProgressView().tint(CyberColors.neonTeal)
                                Text("Analyzing market data...")
                                    .font(.caption)
                                    .foregroundColor(CyberColors.textSecondary)
                                Spacer()
                            }
                            .padding(.horizontal, 4)
                        }
                    }
                    .padding(16)
                }
                .onChange(of: viewModel.messages.count) { _ in
                    if let lastId = viewModel.messages.last?.id {
                        withAnimation { proxy.scrollTo(lastId, anchor: .bottom) }
                    }
                }
            }

            HStack(spacing: 10) {
                TextField("Ask about any NSE stock, EMA, or risk...", text: $viewModel.inputText)
                    .foregroundColor(.white)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(CyberColors.elevated)
                    .cornerRadius(22)
                    .overlay(RoundedRectangle(cornerRadius: 22).stroke(CyberColors.border, lineWidth: 1))

                Button {
                    Task { await viewModel.sendMessage() }
                } label: {
                    Image(systemName: "paperplane.fill")
                        .foregroundColor(.black)
                        .padding(11)
                        .background(CyberColors.neonTeal)
                        .clipShape(Circle())
                }
                .disabled(
                    viewModel.isTyping ||
                    viewModel.inputText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                )
            }
            .padding(12)
            .background(CyberColors.card)
            .overlay(Rectangle().frame(height: 1).foregroundColor(CyberColors.border), alignment: .top)
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("AI Copilot")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                HStack(spacing: 12) {
                    if viewModel.insights != nil {
                        Button {
                            viewModel.showInsightsSheet = true
                        } label: {
                            Image(systemName: "newspaper.fill")
                                .foregroundColor(CyberColors.neonCyan)
                        }
                    }
                    Button(action: onOpenSettings) {
                        Image(systemName: "gearshape.fill")
                            .foregroundColor(CyberColors.textSecondary)
                    }
                }
            }
        }
        .task {
            await viewModel.loadInsights()
        }
        .sheet(isPresented: $viewModel.showInsightsSheet) {
            if let ins = viewModel.insights {
                insightsSheet(ins)
            }
        }
    }

    private func bubble(_ msg: ChatMessageItem) -> some View {
        HStack {
            if msg.isUser { Spacer(minLength: 44) }

            VStack(alignment: .leading, spacing: 8) {
                Text(msg.text)
                    .font(.system(size: 13))
                    .foregroundColor(msg.isUser ? .black : .white)

                if let warn = msg.riskWarning, !warn.isEmpty {
                    HStack(alignment: .top, spacing: 6) {
                        Image(systemName: "shield.checkered")
                            .font(.system(size: 11))
                        Text(warn)
                            .font(.system(size: 11))
                    }
                    .foregroundColor(CyberColors.neonGold)
                    .padding(.top, 4)
                }

                if let sym = msg.groundedStock {
                    Button {
                        onSelectStock(sym)
                    } label: {
                        Text("Open \(sym) Chart →")
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(CyberColors.neonTeal)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .background(CyberColors.background)
                            .cornerRadius(8)
                    }
                }
            }
            .padding(12)
            .background(msg.isUser ? CyberColors.neonTeal : CyberColors.card)
            .cornerRadius(14)
            .overlay(
                RoundedRectangle(cornerRadius: 14)
                    .stroke(msg.isUser ? CyberColors.neonTeal : CyberColors.border, lineWidth: 1)
            )

            if !msg.isUser { Spacer(minLength: 44) }
        }
    }

    private func insightsSheet(_ ins: AiDailyInsight) -> some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack {
                        PillBadge(text: ins.marketRegime, color: CyberColors.neonTeal)
                        PillBadge(text: String(format: "VIX %.2f", ins.vixLevel), color: CyberColors.neonCyan)
                    }
                    Text(ins.niftyTrend)
                        .font(.subheadline.bold())
                        .foregroundColor(.white)

                    SectionHeaderLabel(text: "Sector Leadership")
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(ins.sectorLeadership, id: \.self) { sec in
                                PillBadge(text: sec, color: CyberColors.neonPurple)
                            }
                        }
                    }

                    SectionHeaderLabel(text: "Daily Highlights")
                    ForEach(ins.dailyKeyHighlights, id: \.self) { item in
                        Text("• \(item)")
                            .font(.caption)
                            .foregroundColor(CyberColors.textSecondary)
                    }

                    Text(ins.riskAdvisory)
                        .font(.caption)
                        .foregroundColor(CyberColors.neonGold)
                        .cyberCard(
                            borderColor: CyberColors.neonGold.opacity(0.4),
                            backgroundColor: CyberColors.neonGold.opacity(0.1)
                        )
                }
                .padding(16)
            }
            .background(CyberColors.background.ignoresSafeArea())
            .navigationTitle("Daily Market Regime")
            .navigationBarTitleDisplayMode(.inline)
        }
        .preferredColorScheme(.dark)
    }
}
