import SwiftUI

struct StartupLoadingView: View {
    let wakeStatus: WakeUpProgress?
    @State private var spin = false
    @State private var shimmer = false

    private var elapsed: Int { wakeStatus?.elapsedSec ?? 0 }

    private var headline: String {
        if elapsed >= 20 { return "Warming Up Quant Scanner & Feed" }
        if elapsed >= 4 { return "Waking Cloud Market & Risk Engine" }
        return "Initializing Trading Terminal"
    }

    private var progressFraction: Double {
        let pct = 1.0 - exp(-Double(elapsed) / 22.0)
        return min(0.92, max(0.14, pct))
    }

    private var formattedTimer: String {
        String(format: "%02d:%02d", elapsed / 60, elapsed % 60)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                // Hero Warmup Card
                VStack(spacing: 16) {
                    ZStack {
                        Circle()
                            .stroke(CyberColors.neonTeal.opacity(0.16), lineWidth: 2.5)
                            .frame(width: 68, height: 68)

                        Circle()
                            .trim(from: 0, to: 0.28)
                            .stroke(CyberColors.neonTeal, style: StrokeStyle(lineWidth: 2.5, lineCap: .round))
                            .frame(width: 68, height: 68)
                            .rotationEffect(.degrees(spin ? 360 : 0))
                            .animation(.linear(duration: 2.6).repeatForever(autoreverses: false), value: spin)

                        Circle()
                            .fill(CyberColors.neonTeal.opacity(0.15))
                            .frame(width: 44, height: 44)
                            .overlay(
                                Image(systemName: "chart.line.uptrend.xyaxis")
                                    .font(.system(size: 18, weight: .bold))
                                    .foregroundColor(CyberColors.neonTeal)
                            )
                    }

                    VStack(spacing: 6) {
                        HStack(spacing: 8) {
                            Text(headline)
                                .font(.system(size: 17, weight: .bold))
                                .foregroundColor(.white)
                                .multilineTextAlignment(.center)
                            if elapsed > 0 {
                                PillBadge(text: formattedTimer, color: CyberColors.neonTeal)
                            }
                        }

                        Text("Establishing a secure session with your trading engine. Cold cloud startups usually take 20–50 seconds — your portfolio will appear automatically.")
                            .font(.system(size: 12))
                            .foregroundColor(CyberColors.textSecondary)
                            .multilineTextAlignment(.center)
                    }

                    // Progress bar
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Capsule()
                                .fill(CyberColors.background)
                                .overlay(Capsule().stroke(CyberColors.border, lineWidth: 1))
                            Capsule()
                                .fill(LinearGradient(colors: [CyberColors.neonCyan, CyberColors.neonTeal], startPoint: .leading, endPoint: .trailing))
                                .frame(width: max(24, geo.size.width * progressFraction))
                                .animation(.easeInOut(duration: 0.8), value: progressFraction)
                        }
                    }
                    .frame(height: 6)

                    // Readiness stage pills
                    HStack(spacing: 8) {
                        stagePill("Market Feed", done: elapsed >= 6, active: elapsed < 6)
                        stagePill("Risk Guard", done: elapsed >= 14, active: elapsed >= 6 && elapsed < 14)
                        stagePill("35+ NSE Scan", done: false, active: elapsed >= 14)
                    }
                }
                .cyberCard(padding: 22)

                // Shimmer KPI Skeletons
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: 12) {
                            RoundedRectangle(cornerRadius: 6)
                                .fill(shimmerBrush)
                                .frame(width: 90, height: 12)
                            RoundedRectangle(cornerRadius: 8)
                                .fill(shimmerBrush)
                                .frame(height: 24)
                            HStack {
                                RoundedRectangle(cornerRadius: 6)
                                    .fill(shimmerBrush)
                                    .frame(width: 48, height: 16)
                                Spacer()
                                RoundedRectangle(cornerRadius: 6)
                                    .fill(shimmerBrush)
                                    .frame(width: 60, height: 18)
                            }
                        }
                        .cyberCard(padding: 14)
                        .opacity(0.75)
                    }
                }
            }
            .padding(16)
        }
        .onAppear {
            spin = true
            withAnimation(.easeInOut(duration: 1.4).repeatForever(autoreverses: true)) {
                shimmer = true
            }
        }
    }

    private var shimmerBrush: Color {
        shimmer ? CyberColors.elevated : CyberColors.card.opacity(0.8)
    }

    private func stagePill(_ title: String, done: Bool, active: Bool) -> some View {
        let color: Color = done ? CyberColors.neonTeal : (active ? CyberColors.neonCyan : CyberColors.textMuted)
        return HStack(spacing: 4) {
            Image(systemName: done ? "checkmark.circle.fill" : (active ? "sparkles" : "shield"))
                .font(.system(size: 10))
            Text(title)
                .font(.system(size: 10, weight: .semibold))
        }
        .foregroundColor(color)
        .padding(.horizontal, 9)
        .padding(.vertical, 5)
        .background(color.opacity(0.14))
        .cornerRadius(999)
    }
}
