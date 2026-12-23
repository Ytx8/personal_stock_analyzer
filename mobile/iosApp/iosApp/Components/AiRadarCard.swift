import SwiftUI

struct AiRadarCard: View {
    let activeSignalCount: Int
    let isScanning: Bool
    let onScanMarket: () -> Void
    let onViewSignals: () -> Void

    @State private var pulse = false
    @State private var secondsLeft = 1104

    var body: some View {
        let hrs = String(format: "%02d", secondsLeft / 3600)
        let mins = String(format: "%02d", (secondsLeft % 3600) / 60)
        let secs = String(format: "%02d", secondsLeft % 60)

        VStack(spacing: 14) {
            HStack {
                SectionHeaderLabel(text: "AI Trading Signals")
                Spacer()
                PillBadge(text: "\(activeSignalCount) ACTIVE", color: CyberColors.neonTeal)
            }

            ZStack {
                Circle()
                    .stroke(CyberColors.neonTeal.opacity(0.15), lineWidth: 1.5)
                    .frame(width: 104, height: 104)

                Circle()
                    .stroke(CyberColors.neonTeal.opacity(pulse ? 0.65 : 0.25), lineWidth: 2)
                    .frame(width: 72, height: 72)
                    .scaleEffect(pulse ? 1.06 : 0.94)

                Circle()
                    .fill(CyberColors.neonTeal.opacity(0.14))
                    .overlay(Circle().stroke(CyberColors.neonTeal.opacity(0.75), lineWidth: 1.5))
                    .frame(width: 42, height: 42)

                Image(systemName: "dot.radiowaves.left.and.right")
                    .font(.system(size: 18, weight: .bold))
                    .foregroundColor(CyberColors.neonTeal)
            }

            VStack(spacing: 3) {
                Text("Next Auto-Scan")
                    .font(.system(size: 11))
                    .foregroundColor(CyberColors.textSecondary)
                Text("\(hrs) : \(mins) : \(secs)")
                    .font(.system(size: 18, weight: .heavy, design: .monospaced))
                    .foregroundColor(.white)
                Text("HRS   MIN   SEC")
                    .font(.system(size: 9, weight: .semibold))
                    .tracking(2.5)
                    .foregroundColor(CyberColors.textMuted)
            }

            HStack(spacing: 10) {
                Button(action: onScanMarket) {
                    HStack(spacing: 6) {
                        if isScanning {
                            ProgressView()
                                .progressViewStyle(CircularProgressViewStyle(tint: .black))
                                .scaleEffect(0.75)
                        } else {
                            Image(systemName: "arrow.clockwise")
                        }
                        Text(isScanning ? "Scanning..." : "Scan NSE Universe")
                            .font(.system(size: 13, weight: .bold))
                    }
                    .foregroundColor(.black)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(CyberColors.neonTeal)
                    .cornerRadius(10)
                }
                .disabled(isScanning)

                Button(action: onViewSignals) {
                    Text("View All")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                        .background(CyberColors.elevated)
                        .cornerRadius(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))
                }
            }
        }
        .cyberCard()
        .onAppear {
            withAnimation(.easeInOut(duration: 2.0).repeatForever(autoreverses: true)) {
                pulse = true
            }
        }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                if secondsLeft <= 1 { secondsLeft = 1104 } else { secondsLeft -= 1 }
            }
        }
    }
}
