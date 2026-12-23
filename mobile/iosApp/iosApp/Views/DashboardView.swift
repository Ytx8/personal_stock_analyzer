import SwiftUI

struct DashboardView: View {
    @ObservedObject var viewModel: DashboardViewModel
    let refreshGeneration: Int
    let onSelectStock: (String) -> Void
    let onOpenSignals: () -> Void
    let onOpenSettings: () -> Void

    private let avatarColors: [Color] = [
        CyberColors.neonGold,
        CyberColors.neonCyan,
        CyberColors.neonPurple,
        CyberColors.neonTeal,
        .blue
    ]

    var body: some View {
        Group {
            if viewModel.isLoading && viewModel.dashboard == nil {
                StartupLoadingView(wakeStatus: viewModel.wakeStatus)
            } else if let error = viewModel.errorMessage, viewModel.dashboard == nil {
                errorStateCard(error)
            } else if let dash = viewModel.dashboard {
                ScrollView {
                    VStack(spacing: 16) {
                        killSwitchCard(settings: dash.riskSettings)
                        kpiGrid(dash: dash)
                        indicesCarousel(indices: dash.indices)
                        PortfolioChartCard(totalCapital: dash.portfolio.totalCapital, todayPnl: dash.todayPnl)
                        AssetAllocationCard(portfolio: dash.portfolio, positions: dash.openPositions)
                        MarketSentimentCard(sentiment: dash.marketSentiment, vixLevel: viewModel.vixLevel)
                        AiRadarCard(
                            activeSignalCount: dash.activeSignals.count,
                            isScanning: viewModel.isScanning,
                            onScanMarket: { Task { await viewModel.triggerScan() } },
                            onViewSignals: onOpenSignals
                        )
                        topMarketsCard
                        activeSignalsSection(signals: dash.activeSignals)
                        if !dash.openPositions.isEmpty {
                            openPositionsSection(positions: dash.openPositions)
                        }
                        trustFooterBar
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                }
                .refreshable {
                    await viewModel.load()
                }
            }
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("Personal AI Trading")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                HStack(spacing: 12) {
                    Button(action: onOpenSettings) {
                        Image(systemName: "gearshape.fill")
                            .foregroundColor(CyberColors.textSecondary)
                    }
                    Button {
                        Task { await viewModel.triggerScan() }
                    } label: {
                        Image(systemName: "arrow.triangle.2.circlepath")
                            .foregroundColor(CyberColors.neonTeal)
                    }
                    .disabled(viewModel.isScanning)
                }
            }
        }
        .task(id: refreshGeneration) {
            await viewModel.load()
        }
    }

    private func errorStateCard(_ message: String) -> some View {
        VStack(spacing: 14) {
            Image(systemName: "wifi.exclamationmark")
                .font(.system(size: 40))
                .foregroundColor(CyberColors.neonRed)
            Text("Backend Connection Error")
                .font(.headline)
                .foregroundColor(.white)
            Text(message)
                .font(.caption)
                .foregroundColor(CyberColors.textSecondary)
                .multilineTextAlignment(.center)
            HStack(spacing: 12) {
                Button {
                    Task { await viewModel.load(forceReconnect: true) }
                } label: {
                    Text("Retry Connection")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundColor(.black)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                        .background(CyberColors.neonTeal)
                        .cornerRadius(10)
                }
                Button(action: onOpenSettings) {
                    Text("Settings")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                        .background(CyberColors.elevated)
                        .cornerRadius(10)
                }
            }
        }
        .cyberCard(padding: 24)
        .padding(16)
    }

    private func killSwitchCard(settings: UserRiskSettings) -> some View {
        let halted = settings.emergencyKillSwitch
        return HStack(spacing: 12) {
            RoundedRectangle(cornerRadius: 10)
                .fill((halted ? CyberColors.neonRed : CyberColors.neonTeal).opacity(0.16))
                .frame(width: 34, height: 34)
                .overlay(
                    Image(systemName: halted ? "exclamationmark.triangle.fill" : "shield.checkered")
                        .foregroundColor(halted ? CyberColors.neonRed : CyberColors.neonTeal)
                )

            VStack(alignment: .leading, spacing: 2) {
                Text("Emergency Risk Guard")
                    .font(.system(size: 13, weight: .bold))
                    .foregroundColor(.white)
                Text(
                    halted
                    ? "HALTED: Risk engine blocked all executions"
                    : String(format: "ACTIVE: %.1f%% max risk · 1:%.1f R:R", settings.maxRiskPerTradePct * 100, settings.minRiskRewardRatio)
                )
                .font(.system(size: 11))
                .foregroundColor(halted ? CyberColors.neonRed : CyberColors.neonTeal)
            }

            Spacer()

            Toggle("", isOn: Binding(
                get: { halted },
                set: { newVal in Task { await viewModel.toggleKillSwitch(newVal) } }
            ))
            .labelsHidden()
            .tint(CyberColors.neonRed)
        }
        .cyberCard(
            borderColor: halted ? CyberColors.neonRed.opacity(0.6) : CyberColors.border,
            backgroundColor: halted ? CyberColors.neonRed.opacity(0.08) : CyberColors.card,
            padding: 14
        )
    }

    private func kpiGrid(dash: DashboardSummary) -> some View {
        let pnl = dash.todayPnl
        let pnlPct = dash.portfolio.totalCapital > 0 ? (pnl / dash.portfolio.totalCapital) * 100 : 0
        return LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
            StatKpiCard(
                title: "Total Portfolio",
                value: Formatters.inr(dash.portfolio.totalCapital, decimals: 0),
                badge: dash.portfolio.mode,
                isPositive: true,
                iconName: "wallet.pass.fill",
                accentColor: CyberColors.neonTeal,
                sparkline: [88, 91, 90, 94, 96, 98, 100]
            )
            StatKpiCard(
                title: "Available Cash",
                value: Formatters.inr(dash.portfolio.cashBalance, decimals: 0),
                badge: Formatters.percent(pnlPct),
                isPositive: pnl >= 0,
                iconName: "chart.line.uptrend.xyaxis",
                accentColor: pnl >= 0 ? CyberColors.neonTeal : CyberColors.neonRed,
                sparkline: [42, 44, 43, 47, 46, 50, 52]
            )
            StatKpiCard(
                title: "AI Signals",
                value: "\(dash.activeSignals.count)",
                badge: "SCANNER",
                isPositive: true,
                iconName: "waveform.path.ecg",
                accentColor: CyberColors.neonPurple,
                sparkline: [2, 3, 2, 4, 3, 5, Double(max(dash.activeSignals.count, 2))]
            )
            StatKpiCard(
                title: "Open Positions",
                value: "\(dash.openPositions.count)",
                badge: "MAX \(dash.riskSettings.maxOpenPositions)",
                isPositive: true,
                iconName: "square.stack.3d.up.fill",
                accentColor: CyberColors.neonCyan,
                sparkline: [1, 2, 2, 3, 2, 3, Double(max(dash.openPositions.count, 1))]
            )
        }
    }

    private func indicesCarousel(indices: [MarketIndexQuote]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(indices) { idx in
                    let pos = idx.change >= 0
                    VStack(alignment: .leading, spacing: 6) {
                        Text(idx.symbol)
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(CyberColors.textSecondary)
                        Text(String(format: "%.2f", idx.currentPrice))
                            .font(.system(size: 16, weight: .heavy, design: .monospaced))
                            .foregroundColor(.white)
                        PillBadge(
                            text: "\(pos ? "+" : "")\(String(format: "%.2f", idx.change)) (\(Formatters.percent(idx.changePercent)))",
                            color: pos ? CyberColors.neonTeal : CyberColors.neonRed
                        )
                    }
                    .cyberCard(padding: 12)
                }
            }
        }
    }

    private var topMarketsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                SectionHeaderLabel(text: "Top Markets")
                Spacer()
                Text("NSE EQUITIES")
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(CyberColors.textMuted)
            }

            if viewModel.topMarkets.isEmpty {
                Text("No watched equities yet. Visit Markets to add NSE stocks.")
                    .font(.caption)
                    .foregroundColor(CyberColors.textSecondary)
                    .padding(.vertical, 12)
            } else {
                ForEach(Array(viewModel.topMarkets.prefix(5).enumerated()), id: \.element.id) { idx, item in
                    let pos = item.change >= 0
                    let color = pos ? CyberColors.neonTeal : CyberColors.neonRed
                    let avatar = avatarColors[idx % avatarColors.count]
                    let spark = pos ? [10.0, 11, 13, 12, 15, 17] : [17.0, 16, 14, 15, 12, 10]

                    Button {
                        onSelectStock(item.symbol)
                    } label: {
                        HStack(spacing: 10) {
                            Circle()
                                .fill(avatar.opacity(0.2))
                                .frame(width: 34, height: 34)
                                .overlay(
                                    Text(String(item.symbol.prefix(2)))
                                        .font(.system(size: 11, weight: .bold))
                                        .foregroundColor(avatar)
                                )

                            VStack(alignment: .leading, spacing: 2) {
                                Text(item.symbol)
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundColor(.white)
                                Text(item.companyName)
                                    .font(.system(size: 11))
                                    .foregroundColor(CyberColors.textSecondary)
                                    .lineLimit(1)
                            }

                            Spacer()

                            VStack(alignment: .trailing, spacing: 3) {
                                Text(Formatters.inr(item.cmp))
                                    .font(.system(size: 13, weight: .bold, design: .monospaced))
                                    .foregroundColor(.white)
                                PillBadge(text: Formatters.percent(item.changePercent), color: color)
                            }

                            MiniSparklineView(data: spark, color: color, showFill: false)
                                .frame(width: 44, height: 20)
                        }
                        .padding(.vertical, 4)
                    }

                    if idx < min(viewModel.topMarkets.count, 5) - 1 {
                        Divider().background(CyberColors.border)
                    }
                }
            }
        }
        .cyberCard()
    }

    private func activeSignalsSection(signals: [TradingSignal]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                SectionHeaderLabel(text: "AI Proposed Signals (\(signals.count))")
                Spacer()
                Button("Open Queue", action: onOpenSignals)
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(CyberColors.neonTeal)
            }

            if signals.isEmpty {
                Text("No active pending signals. Tap Scan NSE Universe above.")
                    .font(.caption)
                    .foregroundColor(CyberColors.textSecondary)
                    .frame(maxWidth: .infinity)
                    .cyberCard()
            } else {
                ForEach(signals.prefix(4)) { sig in
                    SignalItemCard(
                        signal: sig,
                        onOpenStock: { onSelectStock(sig.symbol) },
                        onApprove: { Task { await viewModel.actOnSignal(id: sig.id, action: "APPROVE") } },
                        onReject: { Task { await viewModel.actOnSignal(id: sig.id, action: "REJECT") } }
                    )
                }
            }
        }
    }

    private func openPositionsSection(positions: [Position]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionHeaderLabel(text: "Open Positions (\(positions.count))")
            ForEach(positions) { pos in
                let up = pos.unrealizedPnl >= 0
                Button {
                    onSelectStock(pos.symbol)
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(pos.symbol)
                                .font(.system(size: 15, weight: .bold))
                                .foregroundColor(.white)
                            Text("\(pos.quantity) Qty · Avg \(Formatters.inr(pos.avgEntryPrice))")
                                .font(.system(size: 11))
                                .foregroundColor(CyberColors.textSecondary)
                        }
                        Spacer()
                        VStack(alignment: .trailing, spacing: 3) {
                            Text(Formatters.inr(pos.currentPrice))
                                .font(.system(size: 13, weight: .bold, design: .monospaced))
                                .foregroundColor(.white)
                            Text(Formatters.signedInr(pos.unrealizedPnl))
                                .font(.system(size: 12, weight: .bold, design: .monospaced))
                                .foregroundColor(up ? CyberColors.neonTeal : CyberColors.neonRed)
                        }
                    }
                    .cyberCard(padding: 14)
                }
            }
        }
    }

    private var trustFooterBar: some View {
        HStack {
            footerItem(icon: "chart.line.uptrend.xyaxis", text: "NSE DATA")
            Spacer()
            footerItem(icon: "sparkles", text: "AI QUANT")
            Spacer()
            footerItem(icon: "shield.checkered", text: "RISK GUARD")
            Spacer()
            footerItem(icon: "lock.fill", text: "PERSONAL")
        }
        .cyberCard(padding: 12)
    }

    private func footerItem(icon: String, text: String) -> some View {
        HStack(spacing: 4) {
            Image(systemName: icon)
                .font(.system(size: 11))
                .foregroundColor(CyberColors.neonTeal)
            Text(text)
                .font(.system(size: 9, weight: .bold))
                .foregroundColor(CyberColors.textSecondary)
        }
    }
}

struct SignalItemCard: View {
    let signal: TradingSignal
    let onOpenStock: () -> Void
    let onApprove: () -> Void
    let onReject: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button(action: onOpenStock) {
                    HStack(spacing: 8) {
                        Text(signal.symbol)
                            .font(.system(size: 16, weight: .heavy))
                            .foregroundColor(.white)
                        PillBadge(text: signal.strategy, color: CyberColors.neonCyan)
                    }
                }
                Spacer()
                PillBadge(text: String(format: "R:R 1:%.1f", signal.riskRewardRatio), color: CyberColors.neonTeal)
            }

            HStack {
                priceCol("ENTRY", Formatters.inr(signal.suggestedEntry), .white)
                Spacer()
                priceCol("STOP LOSS", Formatters.inr(signal.stopLoss), CyberColors.neonRed)
                Spacer()
                priceCol("TARGET", Formatters.inr(signal.targetPrice), CyberColors.neonTeal)
            }

            Text(signal.agentReasoning)
                .font(.system(size: 12))
                .foregroundColor(CyberColors.textSecondary)
                .lineSpacing(3)

            if signal.status == "ACTIVE" {
                HStack(spacing: 10) {
                    Button(action: onReject) {
                        Text("Reject")
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundColor(CyberColors.textSecondary)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 9)
                            .background(CyberColors.elevated)
                            .cornerRadius(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))
                    }

                    Button(action: onApprove) {
                        Text("Approve & Execute")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundColor(.black)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 9)
                            .background(CyberColors.neonTeal)
                            .cornerRadius(10)
                    }
                }
            } else {
                Text("Status: \(signal.status)")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundColor(CyberColors.textMuted)
            }
        }
        .cyberCard()
    }

    private func priceCol(_ label: String, _ value: String, _ color: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .font(.system(size: 9, weight: .bold))
                .foregroundColor(CyberColors.textMuted)
            Text(value)
                .font(.system(size: 13, weight: .bold, design: .monospaced))
                .foregroundColor(color)
        }
    }
}
