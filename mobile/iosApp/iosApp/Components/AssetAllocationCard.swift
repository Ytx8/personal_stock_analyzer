import SwiftUI

struct AssetAllocationCard: View {
    let portfolio: Portfolio
    let positions: [Position]

    private let palette: [Color] = [
        CyberColors.neonGold,
        CyberColors.neonCyan,
        CyberColors.neonPurple,
        CyberColors.neonTeal,
        CyberColors.textSecondary
    ]

    private var slices: [(name: String, pct: Double, color: Color)] {
        let total = max(portfolio.totalCapital, 1)
        var result: [(String, Double, Color)] = []

        for (idx, pos) in positions.prefix(4).enumerated() {
            let val = max(pos.currentPrice * Double(pos.quantity), 0)
            let pct = (val / total) * 100.0
            result.append((pos.symbol, pct, palette[idx % palette.count]))
        }

        let invested = result.reduce(0.0) { $0 + $1.1 }
        let cashPct = max(100.0 - invested, 0)
        if result.isEmpty || cashPct > 0.5 {
            result.append(("CASH (INR)", result.isEmpty ? 100.0 : cashPct, CyberColors.neonTeal))
        }
        return result
    }

    var body: some View {
        let items = slices
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                SectionHeaderLabel(text: "Asset Allocation")
                Spacer()
                Text("\(portfolio.mode) LEDGER")
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(CyberColors.textMuted)
            }

            HStack(spacing: 18) {
                ZStack {
                    ForEach(Array(items.enumerated()), id: \.offset) { idx, slice in
                        let start = items.prefix(idx).reduce(0.0) { $0 + $1.pct } / 100.0
                        let end = start + (slice.pct / 100.0)
                        Circle()
                            .trim(from: start + 0.006, to: max(start + 0.01, end - 0.006))
                            .stroke(slice.color, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                            .rotationEffect(.degrees(-90))
                    }

                    VStack(spacing: 2) {
                        Text("Total")
                            .font(.system(size: 10))
                            .foregroundColor(CyberColors.textSecondary)
                        Text(Formatters.inr(portfolio.totalCapital, decimals: 0))
                            .font(.system(size: 12, weight: .bold, design: .monospaced))
                            .foregroundColor(.white)
                    }
                }
                .frame(width: 112, height: 112)

                VStack(alignment: .leading, spacing: 8) {
                    ForEach(Array(items.enumerated()), id: \.offset) { _, slice in
                        HStack {
                            Circle()
                                .fill(slice.color)
                                .frame(width: 8, height: 8)
                            Text(slice.name)
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                            Spacer()
                            Text(String(format: "%.0f%%", slice.pct))
                                .font(.system(size: 12, weight: .bold, design: .monospaced))
                                .foregroundColor(CyberColors.textSecondary)
                        }
                    }
                }
            }
        }
        .cyberCard()
    }
}
