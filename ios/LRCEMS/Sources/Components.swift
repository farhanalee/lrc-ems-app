import SwiftUI
import UIKit

// MARK: - Buttons

struct GradientButton: View {
    let title: String
    var icon: String?
    var loading = false
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: { if enabled && !loading { action() } }) {
            HStack(spacing: 10) {
                if loading {
                    ProgressView().tint(.white)
                } else if let icon = icon {
                    Image(systemName: icon).font(.system(size: 17, weight: .bold))
                }
                Text(title).font(.system(size: 16, weight: .heavy))
            }
            .foregroundColor(.white)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
            .lit(20, Brand.button)
            .opacity(enabled ? 1 : 0.5)
        }
        .buttonStyle(SinkButtonStyle())
    }
}

struct GlassButton: View {
    @EnvironmentObject var theme: ThemeStore
    let title: String
    var icon: String?
    var tint: Color?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let icon = icon { Image(systemName: icon).font(.system(size: 15, weight: .bold)) }
                Text(title).font(.system(size: 15, weight: .bold))
            }
            .foregroundColor(tint ?? theme.p.ink)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .glass(18, depth: 8)
        }
        .buttonStyle(SinkButtonStyle())
    }
}

struct CircleIconButton: View {
    @EnvironmentObject var theme: ThemeStore
    let icon: String
    var tint: Color?
    var size: CGFloat = 42
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: size * 0.42, weight: .bold))
                .foregroundColor(tint ?? theme.p.blue)
                .frame(width: size, height: size)
                .glass(size / 2, depth: 6)
        }
        .buttonStyle(SinkButtonStyle())
    }
}

// MARK: - Small pieces

struct Pill: View {
    let text: String
    let color: Color
    let soft: Color
    var icon: String?

    var body: some View {
        HStack(spacing: 5) {
            if let icon = icon { Image(systemName: icon).font(.system(size: 10, weight: .heavy)) }
            Text(text).font(.system(size: 11.5, weight: .heavy)).lineLimit(1)
        }
        .foregroundColor(color)
        .padding(.horizontal, 10)
        .padding(.vertical, 5)
        .background(Capsule().fill(soft))
    }
}

struct SectionTitle: View {
    @EnvironmentObject var theme: ThemeStore
    let title: String
    var trailing: String?

    var body: some View {
        HStack(spacing: 10) {
            RoundedRectangle(cornerRadius: 3).fill(Brand.hero).frame(width: 6, height: 22)
            Text(title).font(.system(size: 21, weight: .heavy)).foregroundColor(theme.p.ink)
            Spacer()
            if let t = trailing { Text(t).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.muted) }
        }
    }
}

struct Avatar: View {
    let initials: String
    var size: CGFloat = 42

    var body: some View {
        Text(initials)
            .font(.system(size: size * 0.36, weight: .black))
            .foregroundColor(.white)
            .frame(width: size, height: size)
            .background(RoundedRectangle(cornerRadius: size * 0.36, style: .continuous).fill(Brand.avatar))
            .overlay(RoundedRectangle(cornerRadius: size * 0.36, style: .continuous).strokeBorder(Color.white.opacity(0.6), lineWidth: 1))
            .shadow(color: Color(hex: 0x8B3DFF).opacity(0.45), radius: 8, x: 0, y: 5)
    }
}

/// Number plate look.
struct PlateChip: View {
    let number: String
    var large = false

    var body: some View {
        HStack(spacing: 8) {
            Text("PK")
                .font(.system(size: large ? 11 : 9, weight: .black))
                .foregroundColor(.white)
                .padding(.horizontal, 5).padding(.vertical, 3)
                .background(RoundedRectangle(cornerRadius: 5).fill(Color(hex: 0x00A86F)))
            Text(number.uppercased())
                .font(.system(size: large ? 24 : 17, weight: .black, design: .monospaced))
                .foregroundColor(Color(hex: 0x0E1236))
                .lineLimit(1)
                .minimumScaleFactor(0.6)
        }
        .padding(.horizontal, 14).padding(.vertical, large ? 10 : 7)
        .background(RoundedRectangle(cornerRadius: 14).fill(Color.white))
        .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Color(hex: 0x2E3466), lineWidth: large ? 2 : 1.2))
    }
}

struct InfoRow: View {
    @EnvironmentObject var theme: ThemeStore
    let label: String
    let value: String
    var icon: String?

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            if let icon = icon {
                Image(systemName: icon).font(.system(size: 14, weight: .bold)).foregroundColor(theme.p.violet).frame(width: 22)
            }
            Text(label).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.muted)
            Spacer(minLength: 10)
            Text(value.isEmpty ? "-" : value)
                .font(.system(size: 14, weight: .bold)).foregroundColor(theme.p.ink)
                .multilineTextAlignment(.trailing)
        }
        .padding(.vertical, 6)
    }
}

struct EmptyStateView: View {
    @EnvironmentObject var theme: ThemeStore
    let icon: String
    let title: String
    let text: String

    var body: some View {
        VStack(spacing: 10) {
            Image(systemName: icon).font(.system(size: 34, weight: .bold)).foregroundColor(theme.p.violet)
                .frame(width: 70, height: 70).glass(24, depth: 8)
            Text(title).font(.system(size: 17, weight: .heavy)).foregroundColor(theme.p.ink)
            Text(text).font(.system(size: 13)).foregroundColor(theme.p.muted).multilineTextAlignment(.center)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
    }
}

struct ErrorBox: View {
    @EnvironmentObject var theme: ThemeStore
    let message: String
    var retry: (() -> Void)?

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: "exclamationmark.triangle.fill").foregroundColor(theme.p.red)
            Text(message).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.ink)
            Spacer()
            if let retry = retry {
                Button("Retry", action: retry).font(.system(size: 13, weight: .heavy)).foregroundColor(theme.p.blue)
            }
        }
        .padding(14)
        .glass(18, depth: 6, tint: theme.p.redSoft.opacity(0.9))
    }
}

/// Text field inside a recessed glass well.
struct GlassField: View {
    @EnvironmentObject var theme: ThemeStore
    let placeholder: String
    @Binding var text: String
    var icon: String?
    var secure = false
    var keyboard: UIKeyboardType = .default
    var capitalization: TextInputAutocapitalization = .sentences

    @State private var reveal = false

    var body: some View {
        HStack(spacing: 10) {
            if let icon = icon {
                Image(systemName: icon).font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.violet).frame(width: 22)
            }
            Group {
                if secure && !reveal {
                    SecureField(placeholder, text: $text)
                } else {
                    TextField(placeholder, text: $text)
                        .keyboardType(keyboard)
                        .textInputAutocapitalization(capitalization)
                }
            }
            .autocorrectionDisabled(true)
            .font(.system(size: 16, weight: .semibold))
            .foregroundColor(theme.p.ink)
            if secure {
                Button(action: { reveal.toggle() }) {
                    Image(systemName: reveal ? "eye.slash.fill" : "eye.fill").foregroundColor(theme.p.muted)
                }
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 14)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(theme.p.line, lineWidth: 1.2))
    }
}

// MARK: - Status styles

struct StatusStyle {
    let text: String
    let color: Color
    let soft: Color
    let icon: String
}

/// Shown with every pending vehicle (change the wording here only).
let pendingVehicleNote = "Removed by Government of Sindh. Exemption letter required from Works & Services Department."

func vehicleStatusStyle(_ status: String, _ text: String, _ p: Palette) -> StatusStyle {
    switch status {
    case "exempted": return StatusStyle(text: text.isEmpty ? "Fully Exempted" : text, color: p.green, soft: p.greenSoft, icon: "checkmark.seal.fill")
    case "discounted": return StatusStyle(text: text.isEmpty ? "50% Discounted" : text, color: p.amber, soft: p.amberSoft, icon: "percent")
    case "pending": return StatusStyle(text: text.isEmpty ? "Pending approval" : text, color: p.violet, soft: p.violetSoft, icon: "clock.fill")
    default: return StatusStyle(text: text.isEmpty ? "Not exempted" : text, color: p.red, soft: p.redSoft, icon: "xmark.octagon.fill")
    }
}

func leaveStateStyle(_ state: String, _ p: Palette) -> StatusStyle {
    switch state {
    case "on_leave": return StatusStyle(text: "On leave", color: p.green, soft: p.greenSoft, icon: "airplane")
    case "upcoming": return StatusStyle(text: "Upcoming", color: p.blue, soft: p.blueSoft, icon: "calendar")
    case "over": return StatusStyle(text: "Completed", color: p.muted, soft: p.line, icon: "checkmark")
    default: return StatusStyle(text: "Leave", color: p.violet, soft: p.violetSoft, icon: "calendar")
    }
}

// MARK: - Glass orb decoration

struct GlassOrb: View {
    var body: some View {
        Circle()
            .fill(RadialGradient(colors: [Color.white.opacity(0.55), Color.white.opacity(0.12), Color.white.opacity(0.04)],
                                 center: UnitPoint(x: 0.32, y: 0.3), startRadius: 0, endRadius: 40))
            .overlay(Circle().strokeBorder(Color.white.opacity(0.6), lineWidth: 1))
    }
}

// MARK: - Toast

struct ToastView: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.system(size: 14, weight: .bold))
            .foregroundColor(.white)
            .multilineTextAlignment(.center)
            .padding(.horizontal, 18).padding(.vertical, 12)
            .background(Capsule().fill(Color(hex: 0x262B6B).opacity(0.95)))
            .shadow(color: .black.opacity(0.25), radius: 10, x: 0, y: 6)
            .padding(.horizontal, 24)
    }
}

// MARK: - Date helpers

enum Dates {
    static let api: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f
    }()

    static let longDay: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US")
        f.dateFormat = "EEEE, d MMMM yyyy"
        return f
    }()

    static let clock: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US")
        f.dateFormat = "hh:mm:ss a"
        return f
    }()

    static func greeting() -> String {
        let h = Calendar.current.component(.hour, from: Date())
        if h < 12 { return "Good morning" }
        if h < 17 { return "Good afternoon" }
        return "Good evening"
    }
}
