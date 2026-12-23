import SwiftUI

struct PortfolioChartCard: View {
    let totalCapital: Double
    let todayPnl: Double

    @State private var selectedTF = "1M"
    @State private var hoverIndex: Int?

    private let timeframes = ["1H", "1D", "1W", "1M", "3M", "1Y"]

    private var series: (values: [Double], labels: [String]) {
        let map: [String: ([Double], [String])] = [
            "1H": ([0.992, 0.995, 0.993, 0.997, 0.996, 0.999, 1.0], ["14:30", "14:40", "14:50", "15:00", "15:10", "15:20", "15:30"]),
            "1D": ([0.985, 0.989, 0.987, 0.993, 0.991, 0.997, 1.0], ["09:15", "10:15", "11:15", "12:15", "13:15", "14:15", "15:30"]),
            "1W": ([0.955, 0.962, 0.958, 0.974, 0.981, 0.992, 1.0], ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Today"]),
            "1M": ([0.89, 0.915, 0.905, 0.938, 0.952, 0.976, 1.0], ["Wk 1", "Wk 2", "Wk 3", "Wk 4", "Wk 5", "Wk 6", "Today"]),
            "3M": ([0.82, 0.85, 0.84, 0.89, 0.92, 0.96, 1.0], ["Oct", "Oct 15", "Nov", "Nov 15", "Dec", "Dec 10", "Today"]),
            "1Y": ([0.71, 0.76, 0.79, 0.84, 0.88, 0.94, 1.0], ["Jan", "Mar", "May", "Jul", "Sep", "Nov", "Today"])
        ]
        let entry = map[selectedTF] ?? map["1M"]!
        return (entry.0.map { $0 * totalCapital }, entry.1)
    }

    var body: some View {
        let data = series
        let activeIdx = hoverIndex ?? (data.values.count - 1)
        let activeValue = data.values[min(max(activeIdx, 0), data.values.count - 1)]
        let activeLabel = data.labels[min(max(activeIdx, 0), data.labels.count - 1)]

        VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    SectionHeaderLabel(text: "Portfolio Performance")
                    HStack(spacing: 8) {
                        Text(Formatters.inr(activeValue, decimals: 0))
                            .font(.system(size: 22, weight: .heavy, design: .monospaced))
                            .foregroundColor(.white)
                        PillBadge(text: activeLabel, color: todayPnl >= 0 ? CyberColors.neonTeal : CyberColors.neonRed)
                    }
                }
                Spacer()
            }

            // Timeframe Pills
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(timeframes, id: \.self) { tf in
                        Button {
                            selectedTF = tf
                            hoverIndex = nil
                        } label: {
                            Text(tf)
                                .font(.system(size: 11, weight: .bold))
                                .foregroundColor(selectedTF == tf ? CyberColors.neonTeal : CyberColors.textMuted)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(selectedTF == tf ? CyberColors.neonTeal.opacity(0.16) : CyberColors.elevated)
                                .cornerRadius(8)
                        }
                    }
                }
            }

            // Interactive Area Chart
            GeometryReader { geo in
                let w = geo.size.width
                let h = geo.size.height
                let minV = (data.values.min() ?? 0) * 0.992
                let maxV = (data.values.max() ?? 1) * 1.005
                let range = max(maxV - minV, 1)
                let stepX = w / CGFloat(max(data.values.count - 1, 1))

                let pts = data.values.enumerated().map { idx, val -> CGPoint in
                    let x = CGFloat(idx) * stepX
                    let norm = CGFloat((val - minV) / range)
                    let y = h - 10 - norm * (h - 24)
                    return CGPoint(x: x, y: y)
                }

                ZStack {
                    Path { path in
                        path.move(to: CGPoint(x: 0, y: h))
                        path.addLine(to: pts[0])
                        for i in 0..<(pts.count - 1) {
                            let midX = (pts[i].x + pts[i + 1].x) / 2
                            path.addCurve(to: pts[i + 1], control1: CGPoint(x: midX, y: pts[i].y), control2: CGPoint(x: midX, y: pts[i + 1].y))
                        }
                        path.addLine(to: CGPoint(x: w, y: h))
                        path.closeSubpath()
                    }
                    .fill(LinearGradient(colors: [CyberColors.neonTeal.opacity(0.32), .clear], startPoint: .top, endPoint: .bottom))

                    linePath(pts)
                        .stroke(CyberColors.neonTeal.opacity(0.32), style: StrokeStyle(lineWidth: 6, lineCap: .round))
                    linePath(pts)
                        .stroke(CyberColors.neonTeal, style: StrokeStyle(lineWidth: 2.3, lineCap: .round))

                    let pt = pts[min(max(activeIdx, 0), pts.count - 1)]
                    Path { p in
                        p.move(to: CGPoint(x: pt.x, y: pt.y))
                        p.addLine(to: CGPoint(x: pt.x, y: h))
                    }
                    .stroke(Color.white.opacity(0.28), style: StrokeStyle(lineWidth: 1, dash: [3, 3]))

                    Circle()
                        .fill(CyberColors.neonTeal.opacity(0.28))
                        .frame(width: 16, height: 16)
                        .position(pt)

                    Circle()
                        .fill(CyberColors.neonTeal)
                        .frame(width: 8, height: 8)
                        .position(pt)
                }
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { value in
                            let idx = Int(round((value.location.x / max(w, 1)) * CGFloat(data.values.count - 1)))
                            hoverIndex = min(max(idx, 0), data.values.count - 1)
                        }
                        .onEnded { _ in
                            hoverIndex = nil
                        }
                )
            }
            .frame(height: 155)

            HStack {
                ForEach(data.labels, id: \.self) { label in
                    Text(label)
                        .font(.system(size: 10))
                        .foregroundColor(CyberColors.textMuted)
                    if label != data.labels.last {
                        Spacer()
                    }
                }
            }
        }
        .cyberCard()
    }

    private func linePath(_ pts: [CGPoint]) -> Path {
        Path { path in
            path.move(to: pts[0])
            for i in 0..<(pts.count - 1) {
                let midX = (pts[i].x + pts[i + 1].x) / 2
                path.addCurve(to: pts[i + 1], control1: CGPoint(x: midX, y: pts[i].y), control2: CGPoint(x: midX, y: pts[i + 1].y))
            }
        }
    }
}
