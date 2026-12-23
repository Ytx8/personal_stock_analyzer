import SwiftUI

struct InteractiveCandleChartCard: View {
    let symbol: String
    let candles: [Candle]
    let timeframe: String
    let isLoading: Bool
    let onTimeframeChange: (String) -> Void

    @State private var chartMode: ChartMode = .candles
    @State private var scrubIndex: Int?

    enum ChartMode: String, CaseIterable {
        case candles = "Candles"
        case area = "Area"
    }

    private let timeframes = ["1D", "1W", "1M", "1Y"]

    private var activeCandle: Candle? {
        if let idx = scrubIndex, candles.indices.contains(idx) {
            return candles[idx]
        }
        return candles.last
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    SectionHeaderLabel(text: "Trading Chart · \(symbol)")
                    if let c = activeCandle {
                        Text(Formatters.inr(c.close))
                            .font(.system(size: 22, weight: .heavy, design: .monospaced))
                            .foregroundColor(.white)
                        Text("O \(Formatters.inr(c.open, decimals: 1)) · H \(Formatters.inr(c.high, decimals: 1)) · L \(Formatters.inr(c.low, decimals: 1))")
                            .font(.system(size: 10, design: .monospaced))
                            .foregroundColor(CyberColors.textSecondary)
                        Text(Formatters.shortDate(c.timestamp, includeTime: true))
                            .font(.system(size: 10))
                            .foregroundColor(CyberColors.textMuted)
                    }
                }
                Spacer()
            }

            // Mode & Timeframe selectors
            HStack {
                HStack(spacing: 4) {
                    ForEach(ChartMode.allCases, id: \.self) { mode in
                        Button {
                            chartMode = mode
                        } label: {
                            Text(mode.rawValue)
                                .font(.system(size: 11, weight: .bold))
                                .foregroundColor(chartMode == mode ? CyberColors.neonTeal : CyberColors.textMuted)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(chartMode == mode ? CyberColors.neonTeal.opacity(0.16) : CyberColors.elevated)
                                .cornerRadius(8)
                        }
                    }
                }

                Spacer()

                HStack(spacing: 4) {
                    ForEach(timeframes, id: \.self) { tf in
                        Button {
                            onTimeframeChange(tf)
                        } label: {
                            Text(tf)
                                .font(.system(size: 11, weight: .bold))
                                .foregroundColor(timeframe == tf ? CyberColors.neonTeal : CyberColors.textMuted)
                                .padding(.horizontal, 9)
                                .padding(.vertical, 5)
                                .background(timeframe == tf ? CyberColors.neonTeal.opacity(0.16) : CyberColors.elevated)
                                .cornerRadius(8)
                        }
                    }
                }
            }

            if isLoading || candles.isEmpty {
                ZStack {
                    RoundedRectangle(cornerRadius: 10).fill(CyberColors.background.opacity(0.4))
                    if isLoading {
                        ProgressView().tint(CyberColors.neonTeal)
                    } else {
                        Text("No chart bars available.").font(.caption).foregroundColor(CyberColors.textSecondary)
                    }
                }
                .frame(height: 220)
            } else {
                GeometryReader { geo in
                    let w = geo.size.width
                    let h = geo.size.height
                    let priceH = h * 0.74
                    let volTop = h * 0.80
                    let volH = h * 0.20

                    let minP = candles.map(\.low).min() ?? 0
                    let maxP = candles.map(\.high).max() ?? 1
                    let range = max(maxP - minP, 0.01)
                    let maxVol = max(Double(candles.map(\.volume).max() ?? 1), 1)
                    let stepX = w / CGFloat(max(candles.count - 1, 1))
                    let barW = max(3.0, min(11.0, (w / CGFloat(candles.count)) * 0.6))

                    let yFor: (Double) -> CGFloat = { p in
                        priceH - CGFloat((p - minP) / range) * (priceH - 12) - 6
                    }

                    Canvas { context, size in
                        // Subtle grid lines
                        for pct in [0.25, 0.5, 0.75] {
                            let y = priceH * pct
                            var grid = Path()
                            grid.move(to: CGPoint(x: 0, y: y))
                            grid.addLine(to: CGPoint(x: size.width, y: y))
                            context.stroke(grid, with: .color(CyberColors.border), style: StrokeStyle(lineWidth: 0.8, dash: [3, 4]))
                        }

                        if chartMode == .area {
                            var line = Path()
                            var area = Path()
                            for (i, c) in candles.enumerated() {
                                let pt = CGPoint(x: CGFloat(i) * stepX, y: yFor(c.close))
                                if i == 0 {
                                    line.move(to: pt)
                                    area.move(to: CGPoint(x: pt.x, y: priceH))
                                    area.addLine(to: pt)
                                } else {
                                    line.addLine(to: pt)
                                    area.addLine(to: pt)
                                }
                            }
                            area.addLine(to: CGPoint(x: size.width, y: priceH))
                            area.closeSubpath()

                            context.fill(
                                area,
                                with: .linearGradient(
                                    Gradient(colors: [CyberColors.neonTeal.opacity(0.32), .clear]),
                                    startPoint: CGPoint(x: 0, y: 0),
                                    endPoint: CGPoint(x: 0, y: priceH)
                                )
                            )
                            context.stroke(line, with: .color(CyberColors.neonTeal), style: StrokeStyle(lineWidth: 2, lineCap: .round, lineJoin: .round))
                        } else {
                            for (i, c) in candles.enumerated() {
                                let x = CGFloat(i) * stepX
                                let isUp = c.close >= c.open
                                let color = isUp ? CyberColors.neonTeal : CyberColors.neonRed

                                var wick = Path()
                                wick.move(to: CGPoint(x: x, y: yFor(c.high)))
                                wick.addLine(to: CGPoint(x: x, y: yFor(c.low)))
                                context.stroke(wick, with: .color(color), lineWidth: 1.4)

                                let yO = yFor(c.open)
                                let yC = yFor(c.close)
                                let rect = CGRect(
                                    x: x - barW / 2,
                                    y: min(yO, yC),
                                    width: barW,
                                    height: max(abs(yC - yO), 2.5)
                                )
                                context.fill(Path(roundedRect: rect, cornerRadius: 1.2), with: .color(color))
                            }
                        }

                        // Volume histogram
                        for (i, c) in candles.enumerated() {
                            let x = CGFloat(i) * stepX
                            let isUp = c.close >= c.open
                            let bh = CGFloat(Double(c.volume) / maxVol) * volH
                            let rect = CGRect(x: x - barW / 2, y: volTop + (volH - bh), width: barW, height: bh)
                            context.fill(
                                Path(roundedRect: rect, cornerRadius: 1),
                                with: .color((isUp ? CyberColors.neonTeal : CyberColors.neonRed).opacity(0.35))
                            )
                        }

                        // Scrub cursor
                        if let idx = scrubIndex, candles.indices.contains(idx) {
                            let x = CGFloat(idx) * stepX
                            let y = yFor(candles[idx].close)
                            var cursor = Path()
                            cursor.move(to: CGPoint(x: x, y: 0))
                            cursor.addLine(to: CGPoint(x: x, y: size.height))
                            context.stroke(cursor, with: .color(.white.opacity(0.4)), style: StrokeStyle(lineWidth: 1, dash: [3, 3]))
                            context.fill(Path(ellipseIn: CGRect(x: x - 4, y: y - 4, width: 8, height: 8)), with: .color(.white))
                        }
                    }
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                let idx = Int(round((value.location.x / max(w, 1)) * CGFloat(candles.count - 1)))
                                scrubIndex = min(max(idx, 0), candles.count - 1)
                            }
                            .onEnded { _ in
                                scrubIndex = nil
                            }
                    )
                }
                .frame(height: 220)
            }
        }
        .cyberCard()
    }
}
