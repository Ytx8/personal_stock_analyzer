import SwiftUI

struct MiniSparklineView: View {
    let data: [Double]
    let color: Color
    var showFill: Bool = true

    var body: some View {
        GeometryReader { geo in
            if data.count >= 2 {
                let minV = data.min() ?? 0
                let maxV = data.max() ?? 1
                let range = max(maxV - minV, 0.0001)
                let w = geo.size.width
                let h = geo.size.height
                let stepX = w / CGFloat(data.count - 1)

                let points = data.enumerated().map { idx, val -> CGPoint in
                    let x = CGFloat(idx) * stepX
                    let norm = CGFloat((val - minV) / range)
                    let y = h - 3 - norm * (h - 6)
                    return CGPoint(x: x, y: y)
                }

                ZStack {
                    if showFill {
                        Path { path in
                            path.move(to: CGPoint(x: points[0].x, y: h))
                            path.addLine(to: points[0])
                            for i in 0..<(points.count - 1) {
                                let p0 = points[i]
                                let p1 = points[i + 1]
                                let midX = (p0.x + p1.x) / 2
                                path.addCurve(to: p1, control1: CGPoint(x: midX, y: p0.y), control2: CGPoint(x: midX, y: p1.y))
                            }
                            path.addLine(to: CGPoint(x: w, y: h))
                            path.closeSubpath()
                        }
                        .fill(LinearGradient(colors: [color.opacity(0.28), .clear], startPoint: .top, endPoint: .bottom))
                    }

                    smoothLine(points: points)
                        .stroke(color.opacity(0.35), style: StrokeStyle(lineWidth: 4, lineCap: .round, lineJoin: .round))

                    smoothLine(points: points)
                        .stroke(color, style: StrokeStyle(lineWidth: 1.8, lineCap: .round, lineJoin: .round))
                }
            }
        }
    }

    private func smoothLine(points: [CGPoint]) -> Path {
        Path { path in
            path.move(to: points[0])
            for i in 0..<(points.count - 1) {
                let p0 = points[i]
                let p1 = points[i + 1]
                let midX = (p0.x + p1.x) / 2
                path.addCurve(to: p1, control1: CGPoint(x: midX, y: p0.y), control2: CGPoint(x: midX, y: p1.y))
            }
        }
    }
}

struct StatKpiCard: View {
    let title: String
    let value: String
    let badge: String
    let isPositive: Bool
    let iconName: String
    let accentColor: Color
    let sparkline: [Double]

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                RoundedRectangle(cornerRadius: 8)
                    .fill(accentColor.opacity(0.16))
                    .frame(width: 28, height: 28)
                    .overlay(
                        Image(systemName: iconName)
                            .font(.system(size: 13, weight: .bold))
                            .foregroundColor(accentColor)
                    )

                Text(title.uppercased())
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(CyberColors.textSecondary)
                    .lineLimit(1)
            }

            Text(value)
                .font(.system(size: 20, weight: .heavy, design: .monospaced))
                .foregroundColor(.white)
                .minimumScaleFactor(0.75)
                .lineLimit(1)

            HStack {
                PillBadge(text: badge, color: isPositive ? CyberColors.neonTeal : CyberColors.neonRed)
                Spacer()
                MiniSparklineView(data: sparkline, color: accentColor)
                    .frame(width: 58, height: 22)
            }
        }
        .cyberCard(padding: 14)
    }
}
