import SwiftUI
import UIKit

// MARK: - Colours

extension Color {
    /// Color(hex: 0x4F5BFF)
    init(hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: alpha
        )
    }
}

/// Light / dark mode switch, saved on the phone. First start follows the phone setting.
final class ThemeStore: ObservableObject {
    @Published var dark: Bool {
        didSet { UserDefaults.standard.set(dark, forKey: "ems_dark") }
    }

    init() {
        if UserDefaults.standard.object(forKey: "ems_dark") != nil {
            dark = UserDefaults.standard.bool(forKey: "ems_dark")
        } else {
            dark = UITraitCollection.current.userInterfaceStyle == .dark
        }
    }

    var p: Palette { Palette(dark: dark) }
}

/// Spatial palette - same colours as the Android app.
struct Palette {
    let dark: Bool

    private func pick(_ light: UInt32, _ night: UInt32) -> Color { Color(hex: dark ? night : light) }

    var ink: Color { pick(0x0E1236, 0xEEF0FF) }
    var ink2: Color { pick(0x2E3466, 0xC9CDF5) }
    var muted: Color { pick(0x5E6590, 0x9CA2D0) }
    var blue: Color { pick(0x4F5BFF, 0x7C86FF) }
    var blueSoft: Color { pick(0xE4E7FF, 0x262E6E) }
    var green: Color { pick(0x00A86F, 0x2BD99A) }
    var greenSoft: Color { pick(0xD9F7EA, 0x113F35) }
    var amber: Color { pick(0xF07A00, 0xFFA23D) }
    var amberSoft: Color { pick(0xFFEBD6, 0x45301A) }
    var violet: Color { pick(0x8B3DFF, 0xB085FF) }
    var violetSoft: Color { pick(0xEEE3FF, 0x35246A) }
    var red: Color { pick(0xF0306F, 0xFF6B9A) }
    var redSoft: Color { pick(0xFFE0EA, 0x4A1D35) }
    var card: Color { dark ? Color(hex: 0x1B2052) : Color.white }
    var field: Color { dark ? Color(hex: 0x0A0D2B, alpha: 0.7) : Color.white.opacity(0.6) }
    var line: Color { dark ? Color.white.opacity(0.12) : Color(hex: 0x262B6B, alpha: 0.14) }

    var background: LinearGradient {
        LinearGradient(
            colors: dark ? [Color(hex: 0x090B24), Color(hex: 0x111641), Color(hex: 0x1C1240)]
                : [Color(hex: 0xF4F2FF), Color(hex: 0xE7ECFF), Color(hex: 0xF7E9FF)],
            startPoint: .top, endPoint: .bottom
        )
    }
}

enum Brand {
    static let hero = LinearGradient(colors: [Color(hex: 0x4F5BFF), Color(hex: 0x8B3DFF), Color(hex: 0xFF3D8B)],
                                     startPoint: .topLeading, endPoint: .bottomTrailing)
    static let night = LinearGradient(colors: [Color(hex: 0x1B1F5E), Color(hex: 0x5B2DD6), Color(hex: 0xB531C9)],
                                      startPoint: .topLeading, endPoint: .bottomTrailing)
    static let button = LinearGradient(colors: [Color(hex: 0x5B67FF), Color(hex: 0x8B3DFF), Color(hex: 0xE0399A)],
                                       startPoint: .leading, endPoint: .trailing)
    static let avatar = LinearGradient(colors: [Color(hex: 0xFFB36B), Color(hex: 0xFF5D8F), Color(hex: 0x8B3DFF)],
                                       startPoint: .topLeading, endPoint: .bottomTrailing)
    static let accents: [Color] = [Color(hex: 0x4F5BFF), Color(hex: 0x8B3DFF), Color(hex: 0xFF3D8B),
                                   Color(hex: 0x00B8D9), Color(hex: 0xFF7A1A), Color(hex: 0x00B37A)]

    static func accent(_ c: Color) -> LinearGradient {
        LinearGradient(colors: [c.opacity(0.75), c], startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

// MARK: - Spatial surfaces

/// Floating glass panel: frosted fill, light rim, soft depth shadow.
struct GlassModifier: ViewModifier {
    @EnvironmentObject var theme: ThemeStore
    var radius: CGFloat
    var depth: CGFloat
    var tint: Color?

    func body(content: Content) -> some View {
        let dark = theme.dark
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        let fill: Color = tint ?? (dark ? Color(hex: 0x1B2052, alpha: 0.78) : Color.white.opacity(0.72))
        let rim = LinearGradient(
            colors: dark ? [Color(hex: 0xB7BCFF, alpha: 0.40), Color.white.opacity(0.06), Color(hex: 0xB7BCFF, alpha: 0.22)]
                : [Color.white.opacity(0.95), Color.white.opacity(0.25), Color.white.opacity(0.6)],
            startPoint: .topLeading, endPoint: .bottomTrailing
        )
        let sheen = LinearGradient(colors: [Color.white.opacity(dark ? 0.08 : 0.35), Color.white.opacity(0)],
                                   startPoint: .top, endPoint: .center)
        return content
            .background(
                ZStack {
                    shape.fill(.ultraThinMaterial)
                    shape.fill(fill)
                    shape.fill(sheen)
                }
            )
            .overlay(shape.strokeBorder(rim, lineWidth: 1.2))
            .shadow(color: (dark ? Color.black : Color(hex: 0x3B2DB8)).opacity(dark ? 0.45 : 0.22),
                    radius: depth, x: 0, y: depth * 0.55)
    }
}

/// Lit (gradient) surface that glows in its own colour.
struct LitModifier: ViewModifier {
    var radius: CGFloat
    var gradient: LinearGradient
    var glow: Color

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return content
            .background(
                ZStack {
                    shape.fill(gradient)
                    shape.fill(LinearGradient(colors: [Color.white.opacity(0.30), Color.white.opacity(0)],
                                              startPoint: .top, endPoint: .center))
                }
            )
            .overlay(shape.strokeBorder(Color.white.opacity(0.45), lineWidth: 1))
            .shadow(color: glow.opacity(0.5), radius: 16, x: 0, y: 10)
    }
}

extension View {
    func glass(_ radius: CGFloat = 26, depth: CGFloat = 14, tint: Color? = nil) -> some View {
        modifier(GlassModifier(radius: radius, depth: depth, tint: tint))
    }

    func lit(_ radius: CGFloat = 26, _ gradient: LinearGradient = Brand.hero, glow: Color = Color(hex: 0x8B3DFF)) -> some View {
        modifier(LitModifier(radius: radius, gradient: gradient, glow: glow))
    }
}

/// Press effect: the panel sinks back into the scene.
struct SinkButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.95 : 1)
            .opacity(configuration.isPressed ? 0.9 : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.6), value: configuration.isPressed)
    }
}

// MARK: - Scene background

/// Airy gradient, glowing light orbs and a faint perspective floor grid.
struct SceneBackground: View {
    @EnvironmentObject var theme: ThemeStore

    var body: some View {
        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            ZStack {
                theme.p.background
                Circle().fill(Color(hex: 0x8B3DFF, alpha: 0.35)).frame(width: w * 1.2, height: w * 1.2).blur(radius: 70)
                    .position(x: w * 0.95, y: h * 0.06)
                Circle().fill(Color(hex: 0x00B8D9, alpha: 0.28)).frame(width: w * 1.1, height: w * 1.1).blur(radius: 70)
                    .position(x: -w * 0.1, y: h * 0.42)
                Circle().fill(Color(hex: 0xFF3D8B, alpha: 0.26)).frame(width: w * 1.1, height: w * 1.1).blur(radius: 70)
                    .position(x: w * 1.0, y: h * 0.8)
                FloorGrid(color: theme.dark ? Color(hex: 0xB7BCFF, alpha: 0.07) : Color(hex: 0x262B6B, alpha: 0.06))
            }
        }
        .ignoresSafeArea()
    }
}

private struct FloorGrid: View {
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let horizon = size.height * 0.7
            let vp = CGPoint(x: size.width / 2, y: horizon)
            var path = Path()
            for i in -8...8 {
                path.move(to: vp)
                path.addLine(to: CGPoint(x: size.width / 2 + CGFloat(i) * size.width * 0.22, y: size.height))
            }
            var k: CGFloat = 1
            while true {
                let y = horizon + (size.height - horizon) * (k * k) / 64
                if y > size.height { break }
                path.move(to: CGPoint(x: 0, y: y))
                path.addLine(to: CGPoint(x: size.width, y: y))
                k += 1
            }
            ctx.stroke(path, with: .color(color), lineWidth: 1)
        }
    }
}
