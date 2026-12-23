import Foundation

enum Formatters {
    private static let indianLocale = Locale(identifier: "en_IN")

    static func inr(_ value: Double, decimals: Int = 2) -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .decimal
        formatter.locale = indianLocale
        formatter.minimumFractionDigits = decimals
        formatter.maximumFractionDigits = decimals
        let absFormatted = formatter.string(from: NSNumber(value: abs(value))) ?? String(format: "%.\(decimals)f", abs(value))
        return value < 0 ? "-₹\(absFormatted)" : "₹\(absFormatted)"
    }

    static func signedInr(_ value: Double, decimals: Int = 2) -> String {
        if value > 0 {
            return "+\(inr(value, decimals: decimals))"
        }
        return inr(value, decimals: decimals)
    }

    static func percent(_ value: Double, signed: Bool = true) -> String {
        let prefix = signed && value > 0 ? "+" : ""
        return String(format: "%@%.2f%%", prefix, value)
    }

    static func compactNumber(_ value: Int64) -> String {
        let d = Double(value)
        if d >= 1e7 { return String(format: "%.2f Cr", d / 1e7) }
        if d >= 1e5 { return String(format: "%.2f L", d / 1e5) }
        let formatter = NumberFormatter()
        formatter.numberStyle = .decimal
        formatter.locale = indianLocale
        return formatter.string(from: NSNumber(value: value)) ?? "\(value)"
    }

    static func shortDate(_ timestampMs: Int64, includeTime: Bool = false) -> String {
        let date = Date(timeIntervalSince1970: TimeInterval(timestampMs) / 1000.0)
        let formatter = DateFormatter()
        formatter.locale = indianLocale
        formatter.dateFormat = includeTime ? "dd MMM, HH:mm" : "dd MMM"
        return formatter.string(from: date)
    }
}
