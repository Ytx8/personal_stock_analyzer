import SwiftUI

enum CyberColors {
    static let background = Color(hex: 0x07090E)
    static let card = Color(hex: 0x0E131F)
    static let elevated = Color(hex: 0x141B2D)
    static let border = Color(hex: 0x1D263B)

    static let neonTeal = Color(hex: 0x00F5A0)
    static let neonRed = Color(hex: 0xFF4961)
    static let neonPurple = Color(hex: 0xA855F7)
    static let neonCyan = Color(hex: 0x00D2FF)
    static let neonGold = Color(hex: 0xF59E0B)

    static let textPrimary = Color.white
    static let textSecondary = Color(hex: 0x8896AB)
    static let textMuted = Color(hex: 0x55657E)
}

extension Color {
    init(hex: UInt, alpha: Double = 1.0) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: alpha
        )
    }
}

struct CyberCardModifier: ViewModifier {
    var borderColor: Color = CyberColors.border
    var backgroundColor: Color = CyberColors.card
    var padding: CGFloat = 16

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(backgroundColor)
            .cornerRadius(16)
            .overlay(
                RoundedRectangle(cornerRadius: 16)
                    .stroke(borderColor, lineWidth: 1)
            )
    }
}

extension View {
    func cyberCard(
        borderColor: Color = CyberColors.border,
        backgroundColor: Color = CyberColors.card,
        padding: CGFloat = 16
    ) -> some View {
        modifier(CyberCardModifier(borderColor: borderColor, backgroundColor: backgroundColor, padding: padding))
    }
}

struct PillBadge: View {
    let text: String
    let color: Color

    var body: some View {
        Text(text)
            .font(.system(size: 11, weight: .bold, design: .monospaced))
            .foregroundColor(color)
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(color.opacity(0.15))
            .cornerRadius(7)
    }
}

struct SectionHeaderLabel: View {
    let text: String

    var body: some View {
        Text(text.uppercased())
            .font(.system(size: 11, weight: .bold))
            .tracking(0.8)
            .foregroundColor(CyberColors.textSecondary)
    }
}
