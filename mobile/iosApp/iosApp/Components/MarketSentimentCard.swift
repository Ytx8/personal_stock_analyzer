import SwiftUI

struct MarketSentimentCard: View {
    let sentiment: String
    var vixLevel: Double?

    private var scoreAndLabel: (score: Int, label: String) {
        let s = sentiment.uppercased()
        if s.contains("EXTREME_BULLISH") || s.contains("STRONG_BULL") { return (84, "Strong Greed") }
        if s.contains("BULLISH") { return (74, "Bullish / Greed") }
        if s.contains("BEARISH") { return (32, "Fear") }
        if s.contains("NEUTRAL") { return (52, "Neutral") }
        return (68, "Greed")
    }

    var body: some View {
        let info = scoreAndLabel
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                SectionHeaderLabel(text: "Market Sentiment")
                Spacer()
                if let vix = vixLevel {
                    PillBadge(text: String(format: "INDIA VIX %.2f", vix), color: CyberColors.neonCyan)
                }
            }

            VStack(spacing: 4) {
                ZStack {
                    SemiCircleArc()
                        .stroke(CyberColors.elevated, style: StrokeStyle(lineWidth: 14, lineCap: .round))

                    SemiCircleArc()
                        .trim(from: 0, to: CGFloat(info.score) / 100.0)
                        .stroke(
                            LinearGradient(
                                colors: [CyberColors.neonRed, CyberColors.neonGold, CyberColors.neonTeal],
                                startPoint: .leading,
                                endPoint: .trailing
                            ),
                            style: StrokeStyle(lineWidth: 14, lineCap: .round)
                        )

                    VStack(spacing: 2) {
                        Text("\(info.score)")
                            .font(.system(size: 30, weight: .heavy, design: .monospaced))
                            .foregroundColor(.white)
                        Text(info.label)
                            .font(.system(size: 12, weight: .bold))
                            .foregroundColor(CyberColors.neonTeal)
                    }
                    .offset(y: 18)
                }
                .frame(width: 190, height: 105)

                HStack {
                    Text("0 · Fear")
                    Spacer()
                    Text("100 · Greed")
                }
                .font(.system(size: 10))
                .foregroundColor(CyberColors.textMuted)
                .frame(width: 185)
            }
            .frame(maxWidth: .infinity)
        }
        .cyberCard()
    }
}

private struct SemiCircleArc: Shape {
    func path(in rect: CGRect) -> Path {
        let radius = min(rect.width / 2, rect.height) - 8
        let center = CGPoint(x: rect.midX, y: rect.maxY - 6)
        var path = Path()
        path.addArc(center: center, radius: radius, startAngle: .degrees(180), endAngle: .degrees(0), clockwise: false)
        return path
    }
}
