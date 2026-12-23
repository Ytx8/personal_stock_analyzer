import SwiftUI

struct MarketsView: View {
    @ObservedObject var viewModel: MarketsViewModel
    let refreshGeneration: Int
    let onSelectStock: (String) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                VStack(spacing: 10) {
                    HStack(spacing: 8) {
                        Image(systemName: "magnifyingglass")
                            .foregroundColor(CyberColors.textMuted)
                        TextField("Filter by symbol, company, or sector...", text: $viewModel.searchQuery)
                            .foregroundColor(.white)
                            .textInputAutocapitalization(.characters)
                        if !viewModel.searchQuery.isEmpty {
                            Button {
                                viewModel.searchQuery = ""
                            } label: {
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundColor(CyberColors.textMuted)
                            }
                        }
                    }
                    .padding(11)
                    .background(CyberColors.elevated)
                    .cornerRadius(11)
                    .overlay(RoundedRectangle(cornerRadius: 11).stroke(CyberColors.border, lineWidth: 1))

                    HStack(spacing: 8) {
                        TextField("Inspect any NSE symbol (e.g. ZOMATO)...", text: $viewModel.customSymbol)
                            .foregroundColor(.white)
                            .textInputAutocapitalization(.characters)
                            .padding(10)
                            .background(CyberColors.elevated)
                            .cornerRadius(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))

                        Button {
                            let sym = viewModel.customSymbol.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
                            guard !sym.isEmpty else { return }
                            viewModel.customSymbol = ""
                            onSelectStock(sym)
                        } label: {
                            Text("Inspect")
                                .font(.system(size: 13, weight: .bold))
                                .foregroundColor(.black)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 10)
                                .background(CyberColors.neonTeal)
                                .cornerRadius(10)
                        }
                    }
                }
                .cyberCard()

                if !viewModel.availableQuickAdd.isEmpty {
                    VStack(alignment: .leading, spacing: 8) {
                        SectionHeaderLabel(text: "Quick Add from 35+ NSE Universe")
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(viewModel.availableQuickAdd.prefix(16), id: \.self) { sym in
                                    Button {
                                        Task { await viewModel.addSymbol(sym) }
                                    } label: {
                                        Text("+ \(sym)")
                                            .font(.system(size: 12, weight: .semibold))
                                            .foregroundColor(.white)
                                            .padding(.horizontal, 10)
                                            .padding(.vertical, 6)
                                            .background(CyberColors.elevated)
                                            .cornerRadius(8)
                                            .overlay(RoundedRectangle(cornerRadius: 8).stroke(CyberColors.border, lineWidth: 1))
                                    }
                                }
                            }
                        }
                    }
                }

                SectionHeaderLabel(text: "Tracked NSE Equities (\(viewModel.filteredItems.count))")

                if viewModel.filteredItems.isEmpty {
                    Text(viewModel.searchQuery.isEmpty ? "Watchlist is empty." : "No stocks match '\(viewModel.searchQuery)'.")
                        .font(.caption)
                        .foregroundColor(CyberColors.textSecondary)
                        .frame(maxWidth: .infinity)
                        .cyberCard(padding: 24)
                } else {
                    ForEach(viewModel.filteredItems) { item in
                        watchlistRow(item)
                    }
                }
            }
            .padding(16)
        }
        .refreshable {
            await viewModel.loadWatchlist()
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("Markets")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: refreshGeneration) {
            await viewModel.loadWatchlist()
        }
    }

    private func watchlistRow(_ item: WatchlistItem) -> some View {
        let pos = item.change >= 0
        let color = pos ? CyberColors.neonTeal : CyberColors.neonRed
        let spark = pos ? [10.0, 12, 11, 14, 16, 18] : [18.0, 16, 15, 16, 13, 11]

        return HStack(spacing: 10) {
            Button {
                onSelectStock(item.symbol)
            } label: {
                HStack(spacing: 10) {
                    Circle()
                        .fill(CyberColors.neonTeal.opacity(0.16))
                        .frame(width: 36, height: 36)
                        .overlay(
                            Text(String(item.symbol.prefix(2)))
                                .font(.system(size: 12, weight: .bold))
                                .foregroundColor(CyberColors.neonTeal)
                        )

                    VStack(alignment: .leading, spacing: 2) {
                        HStack(spacing: 6) {
                            Text(item.symbol)
                                .font(.system(size: 15, weight: .bold))
                                .foregroundColor(.white)
                            if let sec = item.sector {
                                PillBadge(text: sec, color: CyberColors.neonCyan)
                            }
                        }
                        Text(item.companyName)
                            .font(.system(size: 11))
                            .foregroundColor(CyberColors.textSecondary)
                            .lineLimit(1)
                    }

                    Spacer()

                    VStack(alignment: .trailing, spacing: 3) {
                        Text(Formatters.inr(item.cmp))
                            .font(.system(size: 14, weight: .bold, design: .monospaced))
                            .foregroundColor(.white)
                        PillBadge(text: Formatters.percent(item.changePercent), color: color)
                    }

                    MiniSparklineView(data: spark, color: color, showFill: false)
                        .frame(width: 40, height: 20)
                }
            }

            Button {
                Task { await viewModel.removeSymbol(item.symbol) }
            } label: {
                Image(systemName: "trash")
                    .font(.system(size: 13))
                    .foregroundColor(CyberColors.textMuted)
                    .padding(6)
            }
        }
        .cyberCard(padding: 13)
    }
}
