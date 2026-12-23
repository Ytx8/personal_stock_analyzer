import SwiftUI

struct StockDetailView: View {
    @StateObject private var viewModel: StockDetailViewModel

    init(
        symbol: String,
        service: StockServiceProtocol,
        onToast: @escaping (String) -> Void,
        onMutated: @escaping () -> Void
    ) {
        _viewModel = StateObject(
            wrappedValue: StockDetailViewModel(
                symbol: symbol,
                service: service,
                onToast: onToast,
                onMutated: onMutated
            )
        )
    }

    var body: some View {
        Group {
            if viewModel.isLoading {
                VStack(spacing: 12) {
                    ProgressView().tint(CyberColors.neonTeal)
                    Text("Loading \(viewModel.symbol) fundamentals & OHLCV bars...")
                        .font(.caption)
                        .foregroundColor(CyberColors.textSecondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if let error = viewModel.errorMessage, viewModel.details == nil {
                VStack(spacing: 12) {
                    Image(systemName: "exclamationmark.triangle")
                        .font(.system(size: 36))
                        .foregroundColor(CyberColors.neonRed)
                    Text("Stock Data Unavailable")
                        .font(.headline)
                        .foregroundColor(.white)
                    Text(error)
                        .font(.caption)
                        .foregroundColor(CyberColors.textSecondary)
                        .multilineTextAlignment(.center)
                    Button("Retry") {
                        Task { await viewModel.load() }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                    .background(CyberColors.neonTeal)
                    .foregroundColor(.black)
                    .cornerRadius(8)
                }
                .cyberCard()
                .padding()
            } else if let d = viewModel.details {
                ScrollView {
                    VStack(spacing: 16) {
                        headerCard(d)
                        InteractiveCandleChartCard(
                            symbol: d.symbol,
                            candles: viewModel.candles,
                            timeframe: viewModel.timeframe,
                            isLoading: viewModel.isChartLoading,
                            onTimeframeChange: { tf in
                                Task { await viewModel.changeTimeframe(tf) }
                            }
                        )
                        rangesCard(d)
                        fundamentalsCard(d)
                        technicalsCard(d)
                        Text(d.summary)
                            .font(.system(size: 13))
                            .foregroundColor(CyberColors.textSecondary)
                            .lineSpacing(4)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .cyberCard()
                    }
                    .padding(16)
                }
            }
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle(viewModel.symbol)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let d = viewModel.details {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button {
                        Task { await viewModel.toggleWatchlist() }
                    } label: {
                        Image(systemName: d.isWatched ? "heart.fill" : "heart")
                            .foregroundColor(d.isWatched ? CyberColors.neonRed : CyberColors.textSecondary)
                    }
                    .disabled(viewModel.isTogglingWatchlist)
                }
            }
        }
        .task {
            await viewModel.load()
        }
    }

    private func headerCard(_ d: StockDetails) -> some View {
        let pos = d.change >= 0
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(d.companyName)
                    .font(.system(size: 13, weight: .medium))
                    .foregroundColor(CyberColors.textSecondary)
                Spacer()
                if let sec = d.sector {
                    PillBadge(text: sec, color: CyberColors.neonPurple)
                }
            }

            HStack(alignment: .firstTextBaseline) {
                Text(Formatters.inr(d.cmp))
                    .font(.system(size: 28, weight: .heavy, design: .monospaced))
                    .foregroundColor(.white)
                Spacer()
                PillBadge(
                    text: "\(Formatters.signedInr(d.change)) (\(Formatters.percent(d.changePercent)))",
                    color: pos ? CyberColors.neonTeal : CyberColors.neonRed
                )
            }
        }
        .cyberCard()
    }

    private func rangesCard(_ d: StockDetails) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            SectionHeaderLabel(text: "Price Ranges")
            rangeBar(label: "Day Range", low: d.dayLow, high: d.dayHigh, current: d.cmp)
            rangeBar(label: "52-Week Range", low: d.yearLow, high: d.yearHigh, current: d.cmp)
        }
        .cyberCard()
    }

    private func rangeBar(label: String, low: Double, high: Double, current: Double) -> some View {
        let ratio = min(max((current - low) / max(high - low, 0.01), 0), 1)
        return VStack(spacing: 5) {
            HStack {
                Text(label).font(.system(size: 12, weight: .semibold)).foregroundColor(.white)
                Spacer()
                Text(Formatters.inr(current, decimals: 1))
                    .font(.system(size: 12, weight: .bold, design: .monospaced))
                    .foregroundColor(CyberColors.neonTeal)
            }
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(CyberColors.elevated)
                    Capsule().fill(CyberColors.neonTeal).frame(width: max(8, geo.size.width * ratio))
                }
            }
            .frame(height: 6)
            HStack {
                Text("Low: \(Formatters.inr(low, decimals: 1))")
                Spacer()
                Text("High: \(Formatters.inr(high, decimals: 1))")
            }
            .font(.system(size: 10))
            .foregroundColor(CyberColors.textMuted)
        }
    }

    private func fundamentalsCard(_ d: StockDetails) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionHeaderLabel(text: "Key Fundamentals")
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 3), spacing: 12) {
                statCell("P/E Ratio", String(format: "%.1f", d.peRatio))
                statCell("Market Cap", "₹\(Int(d.marketCapCr)) Cr")
                statCell("Debt/Equity", String(format: "%.2f", d.debtToEquity))
                statCell("ROCE", String(format: "%.1f%%", d.roce), highlight: d.roce > 15)
                statCell("ROE", String(format: "%.1f%%", d.roe), highlight: d.roe > 15)
                statCell("Volume", Formatters.compactNumber(d.volume))
            }
        }
        .cyberCard()
    }

    private func technicalsCard(_ d: StockDetails) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionHeaderLabel(text: "Technical Indicators")
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 3), spacing: 12) {
                statCell("20 EMA", Formatters.inr(d.ema20, decimals: 1))
                statCell("50 EMA", Formatters.inr(d.ema50, decimals: 1))
                statCell("RSI (14)", String(format: "%.1f", d.rsi14), highlight: (50...65).contains(d.rsi14))
            }
            PillBadge(text: "MACD: \(d.macdStatus.replacingOccurrences(of: "_", with: " "))", color: CyberColors.neonTeal)
        }
        .cyberCard()
    }

    private func statCell(_ label: String, _ value: String, highlight: Bool = false) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(label)
                .font(.system(size: 10, weight: .semibold))
                .foregroundColor(CyberColors.textSecondary)
            Text(value)
                .font(.system(size: 13, weight: .bold, design: .monospaced))
                .foregroundColor(highlight ? CyberColors.neonTeal : .white)
                .lineLimit(1)
                .minimumScaleFactor(0.75)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
