import SwiftUI

struct BacktestView: View {
    @ObservedObject var viewModel: BacktestViewModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                configCard

                if let report = viewModel.report {
                    reportCard(report)
                    SectionHeaderLabel(text: "Executed Trades Ledger (\(report.trades.count))")
                    ForEach(report.trades) { trade in
                        tradeRow(trade)
                    }
                }
            }
            .padding(16)
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("Backtest")
        .navigationBarTitleDisplayMode(.inline)
    }

    private var configCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            SectionHeaderLabel(text: "Select Equity")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(viewModel.stocks, id: \.self) { sym in
                        chipButton(sym, active: viewModel.selectedSymbol == sym, color: CyberColors.neonTeal) {
                            viewModel.selectedSymbol = sym
                        }
                    }
                }
            }

            SectionHeaderLabel(text: "Strategy")
            HStack(spacing: 8) {
                ForEach(viewModel.strategies, id: \.self) { strat in
                    chipButton(strat, active: viewModel.selectedStrategy == strat, color: CyberColors.neonCyan) {
                        viewModel.selectedStrategy = strat
                    }
                }
            }

            SectionHeaderLabel(text: "Portfolio Capital")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(viewModel.capitalTiers, id: \.value) { tier in
                        chipButton(tier.label, active: viewModel.selectedCapital == tier.value, color: CyberColors.neonPurple) {
                            viewModel.selectedCapital = tier.value
                        }
                    }
                }
            }

            SectionHeaderLabel(text: "Horizon")
            HStack(spacing: 8) {
                ForEach(viewModel.horizons, id: \.self) { tf in
                    chipButton(tf, active: viewModel.selectedTimeframe == tf, color: CyberColors.neonTeal) {
                        viewModel.selectedTimeframe = tf
                    }
                }
            }

            Button {
                Task { await viewModel.runBacktest() }
            } label: {
                HStack(spacing: 8) {
                    if viewModel.isRunning {
                        ProgressView().progressViewStyle(CircularProgressViewStyle(tint: .black))
                    } else {
                        Image(systemName: "play.fill")
                    }
                    Text(
                        viewModel.isRunning
                        ? "Simulating Trades..."
                        : "Run \(viewModel.selectedStrategy) Backtest on \(viewModel.selectedSymbol)"
                    )
                    .font(.system(size: 13, weight: .bold))
                }
                .foregroundColor(.black)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 11)
                .background(CyberColors.neonTeal)
                .cornerRadius(10)
            }
            .disabled(viewModel.isRunning)
        }
        .cyberCard()
    }

    private func chipButton(_ title: String, active: Bool, color: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 11, weight: .bold))
                .foregroundColor(active ? .black : .white)
                .padding(.horizontal, 11)
                .padding(.vertical, 7)
                .background(active ? color : CyberColors.elevated)
                .cornerRadius(8)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(active ? color : CyberColors.border, lineWidth: 1))
        }
    }

    private func reportCard(_ report: BacktestReport) -> some View {
        let win = report.netProfit >= 0
        return VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    SectionHeaderLabel(text: "Final Equity · \(report.symbol) (\(report.strategy))")
                    Text(Formatters.inr(report.finalEquity))
                        .font(.system(size: 24, weight: .heavy, design: .monospaced))
                        .foregroundColor(.white)
                }
                Spacer()
                PillBadge(
                    text: "\(Formatters.signedInr(report.netProfit)) (\(Formatters.percent(report.roiPercent)))",
                    color: win ? CyberColors.neonTeal : CyberColors.neonRed
                )
            }

            Divider().background(CyberColors.border)

            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 3), spacing: 12) {
                metricCell("Total Trades", "\(report.totalTrades)")
                metricCell("Win Rate", String(format: "%.1f%%", report.winRatePercent), color: report.winRatePercent >= 50 ? CyberColors.neonTeal : .white)
                metricCell("Profit Factor", String(format: "%.2f", report.profitFactor), color: report.profitFactor > 1.5 ? CyberColors.neonTeal : .white)
                metricCell("Max Drawdown", String(format: "%.1f%%", report.maxDrawdownPercent), color: CyberColors.neonRed)
                metricCell("Taxes & Fees", Formatters.inr(report.totalChargesPaid))
                metricCell("Sharpe Ratio", String(format: "%.2f", report.sharpeRatio))
            }
        }
        .cyberCard()
    }

    private func metricCell(_ title: String, _ val: String, color: Color = .white) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(title).font(.system(size: 10)).foregroundColor(CyberColors.textSecondary)
            Text(val)
                .font(.system(size: 13, weight: .bold, design: .monospaced))
                .foregroundColor(color)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func tradeRow(_ trade: BacktestTrade) -> some View {
        let win = trade.netPnl >= 0
        return HStack {
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    PillBadge(text: trade.outcome, color: win ? CyberColors.neonTeal : CyberColors.neonRed)
                    Text("Trade #\(trade.tradeNumber)")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundColor(.white)
                    Text("\(trade.quantity) Qty")
                        .font(.system(size: 11))
                        .foregroundColor(CyberColors.textSecondary)
                }
                Text("Entry \(Formatters.inr(trade.entryPrice)) · Exit \(Formatters.inr(trade.exitPrice))")
                    .font(.system(size: 11, design: .monospaced))
                    .foregroundColor(CyberColors.textMuted)
            }
            Spacer()
            VStack(alignment: .trailing, spacing: 3) {
                Text(Formatters.signedInr(trade.netPnl))
                    .font(.system(size: 13, weight: .bold, design: .monospaced))
                    .foregroundColor(win ? CyberColors.neonTeal : CyberColors.neonRed)
                Text(Formatters.percent(trade.returnPct))
                    .font(.system(size: 10, design: .monospaced))
                    .foregroundColor(win ? CyberColors.neonTeal : CyberColors.neonRed)
            }
        }
        .cyberCard(padding: 13)
    }
}
