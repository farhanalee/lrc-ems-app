import SwiftUI
import PhotosUI
import UIKit

/* ============================ glass look ============================ */
struct GlassModifier: ViewModifier {
    var radius: CGFloat = 24
    var alpha: Double = 0.74
    var elevation: CGFloat = 10

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return content
            .background(shape.fill(Color.white.opacity(alpha)).background(shape.fill(.ultraThinMaterial)))
            .overlay(shape.stroke(Color.white.opacity(0.95), lineWidth: 1))
            .clipShape(shape)
            .shadow(color: Lrc.dark.opacity(0.16), radius: elevation * 0.7, x: 0, y: elevation * 0.35)
    }
}

extension View {
    func glass(radius: CGFloat = 24, alpha: Double = 0.74, elevation: CGFloat = 10) -> some View {
        modifier(GlassModifier(radius: radius, alpha: alpha, elevation: elevation))
    }

    /// Rounded white "card" background
    func card(radius: CGFloat = 20, border: Color = Lrc.gold.opacity(0.18), shadow: CGFloat = 3) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return self
            .background(shape.fill(Color.white))
            .overlay(shape.stroke(border, lineWidth: 1))
            .clipShape(shape)
            .shadow(color: Lrc.dark.opacity(0.10), radius: shadow * 1.6, x: 0, y: shadow * 0.7)
    }
}

/// Soft beige page with lime glow blobs behind the content.
struct AppBackground: View {
    var body: some View {
        ZStack(alignment: .topLeading) {
            Lrc.pageGradient
            blob(Lrc.lime.opacity(0.38), 320).offset(x: 190, y: -90)
            blob(Lrc.sand.opacity(0.22), 300).offset(x: -120, y: 330)
            blob(Lrc.lime.opacity(0.26), 280).offset(x: 160, y: 640)
        }
        .ignoresSafeArea()
    }

    private func blob(_ c: Color, _ size: CGFloat) -> some View {
        Circle()
            .fill(RadialGradient(colors: [c, .clear], center: .center, startRadius: 0, endRadius: size / 2))
            .frame(width: size, height: size)
    }
}

/// Decorative glass bubble used on gradient cards.
struct Bubble: View {
    let size: CGFloat
    var body: some View {
        Circle()
            .fill(RadialGradient(colors: [Color.white.opacity(0.55), Color.white.opacity(0.06)], center: .center, startRadius: 0, endRadius: size / 2))
            .overlay(Circle().stroke(Color.white.opacity(0.55), lineWidth: 1))
            .frame(width: size, height: size)
            .allowsHitTesting(false)
    }
}

/// 0 → 1 → 0 value that repeats (for pulsing dots / rings).
struct Pulsing<Content: View>: View {
    var period: Double = 1.6
    @ViewBuilder let content: (Double) -> Content

    var body: some View {
        TimelineView(.animation) { ctx in
            let t = ctx.date.timeIntervalSinceReferenceDate
            content((1 - cos(t / period * 2 * .pi)) / 2)
        }
    }
}

struct PressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .opacity(configuration.isPressed ? 0.88 : 1)
            .animation(.easeOut(duration: 0.15), value: configuration.isPressed)
    }
}

/* ============================ headings ============================ */
/// Section heading with the lime bar, e.g. "Quick actions".
struct SectionTitle: View {
    let text: String
    var trailing: String? = nil
    var live = false

    var body: some View {
        HStack(spacing: 0) {
            RoundedRectangle(cornerRadius: 4).fill(Lrc.limeGradient).frame(width: 5, height: 22)
            Text("  " + text).font(.lrc(19, .heavy)).foregroundColor(Lrc.ink)
            if live { LivePill().padding(.leading, 8) }
            Spacer()
            if let t = trailing { Text(t).font(.lrc(13, .bold)).foregroundColor(Lrc.muted) }
        }
        .padding(.horizontal, 18)
        .padding(.top, 20)
        .padding(.bottom, 10)
    }
}

struct LivePill: View {
    var text = "LIVE"
    var body: some View {
        HStack(spacing: 4) {
            Pulsing(period: 1.6) { v in
                Circle().fill(Lrc.sosRed.opacity(1 - 0.75 * v)).frame(width: 6, height: 6)
            }
            .frame(width: 6, height: 6)
            Text(text).font(.lrc(10.5, .heavy)).kerning(0.8).foregroundColor(Lrc.sosRed)
        }
        .padding(.horizontal, 9)
        .padding(.vertical, 3)
        .background(Capsule().fill(Color(hex: 0xFFE3E1)))
    }
}

/* ============================ screen frame ============================ */
struct ScreenFrame<Actions: View, Content: View>: View {
    let title: String
    var onBack: (() -> Void)?
    let actions: Actions
    let content: Content

    init(_ title: String, onBack: (() -> Void)? = nil, @ViewBuilder actions: () -> Actions, @ViewBuilder content: () -> Content) {
        self.title = title
        self.onBack = onBack
        self.actions = actions()
        self.content = content()
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 2) {
                if let back = onBack {
                    Button(action: back) {
                        Image(systemName: "chevron.left")
                            .font(.system(size: 19, weight: .bold))
                            .foregroundColor(Lrc.gold2)
                            .frame(width: 44, height: 44)
                            .contentShape(Rectangle())
                    }
                } else {
                    Spacer().frame(width: 14)
                }
                Text(title)
                    .font(.lrc(18, .heavy))
                    .foregroundColor(.white)
                    .lineLimit(1)
                Spacer(minLength: 4)
                actions
            }
            .padding(.horizontal, 6)
            .frame(height: 52)
            .background(Lrc.heroGradient.ignoresSafeArea(edges: .top))
            Lrc.goldGradient.frame(height: 2)
            content
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
        .background(Lrc.bg.ignoresSafeArea())
    }
}

extension ScreenFrame where Actions == EmptyView {
    init(_ title: String, onBack: (() -> Void)? = nil, @ViewBuilder content: () -> Content) {
        self.init(title, onBack: onBack, actions: { EmptyView() }, content: content)
    }
}

struct RefreshAction: View {
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Image(systemName: "arrow.clockwise")
                .font(.system(size: 17, weight: .bold))
                .foregroundColor(Lrc.gold2)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
    }
}

/* ============================ hero banner with the 3D globe ============================ */
struct Hero<Extra: View>: View {
    let eyebrow: String
    let title: String
    var subtitle: String? = nil
    var globe = true
    let extra: Extra

    init(_ eyebrow: String, _ title: String, _ subtitle: String? = nil, globe: Bool = true, @ViewBuilder extra: () -> Extra) {
        self.eyebrow = eyebrow
        self.title = title
        self.subtitle = subtitle
        self.globe = globe
        self.extra = extra()
    }

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
        return ZStack(alignment: .topTrailing) {
            if globe {
                Globe(size: 130).padding(.top, 4).padding(.trailing, 4)
            }
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 8) {
                    Circle().fill(Lrc.mint).frame(width: 8, height: 8)
                    Text(eyebrow.uppercased()).font(.lrc(11, .bold)).kerning(2).foregroundColor(Lrc.gold2)
                }
                Text(title)
                    .font(.lrc(25, .heavy))
                    .foregroundColor(.white)
                    .padding(.top, 8)
                    .padding(.trailing, globe ? 90 : 0)
                    .fixedSize(horizontal: false, vertical: true)
                if let s = subtitle, !s.isEmpty {
                    Text(s).font(.lrc(13.5)).foregroundColor(Color(hex: 0xE4E9CF)).padding(.top, 6)
                        .fixedSize(horizontal: false, vertical: true)
                }
                extra
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(Lrc.heroGradient)
        .clipShape(shape)
        .overlay(shape.stroke(Lrc.gold.opacity(0.35), lineWidth: 1))
        .padding(14)
    }
}

extension Hero where Extra == EmptyView {
    init(_ eyebrow: String, _ title: String, _ subtitle: String? = nil, globe: Bool = true) {
        self.init(eyebrow, title, subtitle, globe: globe, extra: { EmptyView() })
    }
}

/* ============================ cards ============================ */
struct SectionCard<Content: View>: View {
    var title: String? = nil
    let content: Content

    init(_ title: String? = nil, @ViewBuilder content: () -> Content) {
        self.title = title
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let t = title {
                HStack(spacing: 10) {
                    RoundedRectangle(cornerRadius: 4).fill(Lrc.goldGradient).frame(width: 4, height: 18)
                    Text(t).font(.lrc(16, .heavy)).foregroundColor(Lrc.green)
                }
                .padding(.bottom, 12)
            }
            content
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .card()
        .padding(.horizontal, 14)
        .padding(.vertical, 7)
    }
}

struct StatTile: View {
    let label: String
    let value: String
    let accent: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            RoundedRectangle(cornerRadius: 3).fill(accent).frame(width: 26, height: 3)
            Text(value).font(.lrc(26, .heavy)).foregroundColor(Lrc.green).lineLimit(1).minimumScaleFactor(0.6).padding(.top, 8)
            Text(label.uppercased()).font(.lrc(10.5, .bold)).kerning(1).foregroundColor(Lrc.muted).lineLimit(1)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(accent.opacity(0.45), lineWidth: 1))
    }
}

struct StatusChip: View {
    let status: String
    var body: some View {
        let c = Lrc.statusColor(status)
        return HStack(spacing: 6) {
            Circle().fill(c).frame(width: 7, height: 7)
            Text(Options.statusLabel(status).uppercased()).font(.lrc(10.5, .heavy)).kerning(0.8).foregroundColor(c == Lrc.muted ? .white : c)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 4)
        .background(Capsule().fill(Color(hex: 0x0E1A15)))
        .overlay(Capsule().stroke(c.opacity(0.6), lineWidth: 1))
    }
}

struct Tag: View {
    let text: String
    let bg: Color
    let fg: Color
    var body: some View {
        Text(text).font(.lrc(10.5, .bold)).foregroundColor(fg)
            .padding(.horizontal, 9).padding(.vertical, 3)
            .background(Capsule().fill(bg))
    }
}

struct InfoRow: View {
    let label: String
    let value: String
    var body: some View {
        if !value.trimmingCharacters(in: .whitespaces).isEmpty {
            VStack(alignment: .leading, spacing: 2) {
                Text(label.uppercased()).font(.lrc(10.5, .bold)).kerning(0.8).foregroundColor(Lrc.muted)
                Text(value).font(.lrc(15, .medium)).foregroundColor(Lrc.ink).textSelection(.enabled)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, 6)
            Lrc.line.frame(height: 1)
        }
    }
}

/* ============================ states ============================ */
struct LoadingView: View {
    var text = "Loading…"
    var body: some View {
        VStack(spacing: 12) {
            ProgressView().tint(Lrc.green2).scaleEffect(1.2)
            Text(text).foregroundColor(Lrc.muted)
        }
        .frame(maxWidth: .infinity)
        .padding(48)
    }
}

struct ErrorView: View {
    let message: String
    let onRetry: () -> Void
    var body: some View {
        SectionCard {
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: "exclamationmark.triangle.fill").foregroundColor(Lrc.red)
                Text(message).foregroundColor(Lrc.ink).fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: 0)
            }
            GreenButton("Try again", action: onRetry).padding(.top, 12)
        }
    }
}

struct EmptyNote: View {
    let text: String
    var body: some View {
        Text(text)
            .foregroundColor(Lrc.muted)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
            .padding(28)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white))
            .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(Lrc.line, lineWidth: 1))
            .padding(.horizontal, 14)
            .padding(.vertical, 8)
    }
}

/* ============================ buttons ============================ */
struct GoldButton: View {
    let title: String
    var icon: String? = nil
    var loading = false
    var enabled = true
    let action: () -> Void

    init(_ title: String, icon: String? = nil, loading: Bool = false, enabled: Bool = true, action: @escaping () -> Void) {
        self.title = title; self.icon = icon; self.loading = loading; self.enabled = enabled; self.action = action
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if loading {
                    ProgressView().tint(Lrc.dark)
                } else if let i = icon {
                    Image(systemName: i).font(.system(size: 16, weight: .bold))
                }
                Text(title).font(.lrc(15, .heavy)).lineLimit(1).minimumScaleFactor(0.75)
            }
            .foregroundColor(Lrc.dark)
            .padding(.horizontal, 12)
            .frame(maxWidth: .infinity)
            .frame(height: 52)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Lrc.gold.opacity(enabled && !loading ? 1 : 0.55)))
            .contentShape(Rectangle())
        }
        .buttonStyle(PressStyle())
        .disabled(!enabled || loading)
    }
}

struct GreenButton: View {
    let title: String
    var icon: String? = nil
    var loading = false
    var color: Color = Lrc.green2
    var height: CGFloat = 48
    let action: () -> Void

    init(_ title: String, icon: String? = nil, loading: Bool = false, color: Color = Lrc.green2, height: CGFloat = 48, action: @escaping () -> Void) {
        self.title = title; self.icon = icon; self.loading = loading; self.color = color; self.height = height; self.action = action
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                if loading {
                    ProgressView().tint(.white)
                } else if let i = icon {
                    Image(systemName: i).font(.system(size: 15, weight: .bold))
                }
                Text(title).font(.lrc(15, .bold)).lineLimit(1).minimumScaleFactor(0.75)
            }
            .foregroundColor(.white)
            .padding(.horizontal, 12)
            .frame(maxWidth: .infinity)
            .frame(height: height)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(color))
            .contentShape(Rectangle())
        }
        .buttonStyle(PressStyle())
        .disabled(loading)
    }
}

struct LineButton: View {
    let title: String
    var icon: String? = nil
    var color: Color = Lrc.green2
    var height: CGFloat = 44
    var expand = true
    let action: () -> Void

    init(_ title: String, icon: String? = nil, color: Color = Lrc.green2, height: CGFloat = 44, expand: Bool = true, action: @escaping () -> Void) {
        self.title = title; self.icon = icon; self.color = color; self.height = height; self.expand = expand; self.action = action
    }

    var body: some View {
        Button(action: action) {
            LineButtonLabel(title: title, icon: icon, color: color, height: height, expand: expand)
        }
        .buttonStyle(PressStyle())
    }
}

struct LineButtonLabel: View {
    let title: String
    var icon: String? = nil
    var color: Color = Lrc.green2
    var height: CGFloat = 44
    var expand = true

    var body: some View {
        HStack(spacing: 6) {
            if let i = icon { Image(systemName: i).font(.system(size: 14, weight: .bold)) }
            Text(title).font(.lrc(13, .bold)).lineLimit(1).minimumScaleFactor(0.75)
        }
        .foregroundColor(color)
        .padding(.horizontal, 12)
        .frame(maxWidth: expand ? .infinity : nil)
        .frame(height: height)
        .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(Color.white.opacity(0.6)))
        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(color.opacity(0.6), lineWidth: 1))
        .contentShape(Rectangle())
    }
}

struct FabButton: View {
    let text: String
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Image(systemName: "square.and.pencil").font(.system(size: 16, weight: .bold))
                Text(text).font(.lrc(15, .heavy))
            }
            .foregroundColor(Lrc.dark)
            .padding(.horizontal, 20)
            .padding(.vertical, 14)
            .background(Capsule().fill(Lrc.goldGradient))
            .shadow(color: Lrc.dark.opacity(0.25), radius: 8, x: 0, y: 4)
        }
        .buttonStyle(PressStyle())
    }
}

/// Small round icon button on glass (refresh etc.).
struct GlassIconButton: View {
    let icon: String
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(Lrc.green2)
                .frame(width: 42, height: 42)
                .background(Circle().fill(Color.white))
                .overlay(Circle().stroke(Lrc.line, lineWidth: 1))
        }
        .buttonStyle(PressStyle())
    }
}

/* ============================ form fields ============================ */
struct FieldBox: ViewModifier {
    var focused = false
    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: 14, style: .continuous)
        return content
            .padding(.horizontal, 14)
            .padding(.vertical, 13)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(shape.fill(focused ? Color.white : Color(hex: 0xFFFDF8)))
            .overlay(shape.stroke(focused ? Lrc.gold : Color(hex: 0xCFD9D4), lineWidth: focused ? 2 : 1))
    }
}

extension View {
    func fieldBox(focused: Bool = false) -> some View { modifier(FieldBox(focused: focused)) }
}

struct FieldLabel: View {
    let text: String
    var active = false
    var body: some View {
        Text(text).font(.lrc(12.5, .semibold)).foregroundColor(active ? Lrc.green2 : Lrc.muted)
    }
}

struct Field: View {
    let label: String
    @Binding var text: String
    var keyboard: UIKeyboardType = .default
    var minLines = 1
    var password = false
    var placeholder = ""
    @FocusState private var focused: Bool

    init(_ label: String, text: Binding<String>, keyboard: UIKeyboardType = .default, minLines: Int = 1, password: Bool = false, placeholder: String = "") {
        self.label = label
        self._text = text
        self.keyboard = keyboard
        self.minLines = minLines
        self.password = password
        self.placeholder = placeholder
    }

    private var plain: Bool { keyboard == .emailAddress || keyboard == .phonePad || keyboard == .numberPad || password }

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            FieldLabel(text: label, active: focused)
            input
                .focused($focused)
                .keyboardType(keyboard)
                .textInputAutocapitalization(plain ? .never : .sentences)
                .autocorrectionDisabled(plain)
                .font(.lrc(15.5))
                .foregroundColor(Lrc.ink)
                .fieldBox(focused: focused)
        }
        .padding(.vertical, 5)
    }

    @ViewBuilder private var input: some View {
        if password {
            SecureField(placeholder, text: $text)
        } else if minLines > 1 {
            TextField(placeholder, text: $text, axis: .vertical)
                .lineLimit(minLines...max(minLines, 14))
        } else {
            TextField(placeholder, text: $text)
        }
    }
}

/// Field that opens a menu of options.
struct SelectField: View {
    let label: String
    let value: String
    let options: [String]
    var display: (String) -> String = { $0 }
    let onSelect: (String) -> Void

    init(_ label: String, value: String, options: [String], display: @escaping (String) -> String = { $0 }, onSelect: @escaping (String) -> Void) {
        self.label = label; self.value = value; self.options = options; self.display = display; self.onSelect = onSelect
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            FieldLabel(text: label)
            Menu {
                ForEach(options, id: \.self) { o in
                    Button {
                        onSelect(o)
                    } label: {
                        if o == value {
                            Label(display(o), systemImage: "checkmark")
                        } else {
                            Text(display(o))
                        }
                    }
                }
            } label: {
                HStack {
                    Text(value.isEmpty && display(value).isEmpty ? "Select…" : display(value))
                        .font(.lrc(15.5))
                        .foregroundColor(value.isEmpty && display(value).isEmpty ? Lrc.muted : Lrc.ink)
                        .lineLimit(1)
                    Spacer(minLength: 4)
                    Image(systemName: "chevron.down").font(.system(size: 13, weight: .bold)).foregroundColor(Lrc.muted)
                }
                .fieldBox()
                .contentShape(Rectangle())
            }
        }
        .padding(.vertical, 5)
    }
}

private let ymd: DateFormatter = {
    let f = DateFormatter()
    f.calendar = Calendar(identifier: .gregorian)
    f.locale = Locale(identifier: "en_US_POSIX")
    f.dateFormat = "yyyy-MM-dd"
    return f
}()

private let hm: DateFormatter = {
    let f = DateFormatter()
    f.calendar = Calendar(identifier: .gregorian)
    f.locale = Locale(identifier: "en_US_POSIX")
    f.dateFormat = "HH:mm"
    return f
}()

func todayYMD() -> String { ymd.string(from: Date()) }

struct DateField: View {
    let label: String
    @Binding var value: String
    var clearable = false
    @State var open = false
    @State var temp = Date()

    init(_ label: String, value: Binding<String>, clearable: Bool = false) {
        self.label = label
        self._value = value
        self.clearable = clearable
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            FieldLabel(text: label)
            HStack {
                Text(value.isEmpty ? "Any" : value)
                    .font(.lrc(15.5))
                    .foregroundColor(value.isEmpty ? Lrc.muted : Lrc.ink)
                    .lineLimit(1)
                Spacer(minLength: 2)
                if clearable && !value.isEmpty {
                    Button { value = "" } label: {
                        Image(systemName: "xmark.circle.fill").foregroundColor(Lrc.muted)
                    }
                    .buttonStyle(.plain)
                } else {
                    Image(systemName: "calendar").foregroundColor(Lrc.muted)
                }
            }
            .fieldBox()
            .contentShape(Rectangle())
            .onTapGesture {
                temp = ymd.date(from: value) ?? Date()
                open = true
            }
        }
        .padding(.vertical, 5)
        .sheet(isPresented: $open) {
            PickerSheet(title: label, onDone: { value = ymd.string(from: temp); open = false }, onCancel: { open = false }) {
                DatePicker("", selection: $temp, displayedComponents: .date)
                    .datePickerStyle(.graphical)
                    .labelsHidden()
                    .tint(Lrc.green2)
            }
        }
    }
}

struct TimeField: View {
    let label: String
    @Binding var value: String
    @State var open = false
    @State var temp = Date()

    init(_ label: String, value: Binding<String>) {
        self.label = label
        self._value = value
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            FieldLabel(text: label)
            HStack {
                Text(value.isEmpty ? "--:--" : String(value.prefix(5)))
                    .font(.lrc(15.5))
                    .foregroundColor(value.isEmpty ? Lrc.muted : Lrc.ink)
                Spacer(minLength: 2)
                Image(systemName: "clock").foregroundColor(Lrc.muted)
            }
            .fieldBox()
            .contentShape(Rectangle())
            .onTapGesture {
                temp = hm.date(from: String(value.prefix(5))) ?? Date()
                open = true
            }
        }
        .padding(.vertical, 5)
        .sheet(isPresented: $open) {
            PickerSheet(title: label, onDone: { value = hm.string(from: temp); open = false }, onCancel: { open = false }) {
                DatePicker("", selection: $temp, displayedComponents: .hourAndMinute)
                    .datePickerStyle(.wheel)
                    .labelsHidden()
                    .frame(maxWidth: .infinity)
            }
        }
    }
}

struct PickerSheet<Content: View>: View {
    let title: String
    let onDone: () -> Void
    let onCancel: () -> Void
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: 8) {
            HStack {
                Button("Cancel", action: onCancel).foregroundColor(Lrc.muted)
                Spacer()
                Text(title).font(.lrc(16, .bold)).foregroundColor(Lrc.ink)
                Spacer()
                Button("Done", action: onDone).font(.lrc(16, .heavy)).foregroundColor(Lrc.green2)
            }
            .padding(.horizontal, 18)
            .padding(.top, 16)
            content().padding(.horizontal, 12)
            Spacer(minLength: 0)
        }
        .presentationDetents([.medium, .large])
    }
}

/// Multi-select chips (e.g. vehicles involved)
struct ChipSelector: View {
    let options: [String]
    let selected: Set<String>
    let onToggle: (String) -> Void

    var body: some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
            ForEach(options, id: \.self) { o in
                let on = selected.contains(o)
                Button { onToggle(o) } label: {
                    Text((on ? "✓  " : "") + o)
                        .font(.lrc(13, on ? .bold : .medium))
                        .foregroundColor(on ? Lrc.dark : Lrc.ink)
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 11)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(RoundedRectangle(cornerRadius: 12).fill(on ? Lrc.gold2 : Color(hex: 0xFBF8F0)))
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(on ? Lrc.gold : Lrc.line, lineWidth: 1))
                }
                .buttonStyle(.plain)
            }
        }
    }
}

struct StarPicker: View {
    @Binding var value: Int
    var body: some View {
        HStack(spacing: 6) {
            ForEach(1...5, id: \.self) { i in
                Text("★")
                    .font(.system(size: 34))
                    .foregroundColor(i <= value ? Lrc.gold : Color(hex: 0xD5DED9))
                    .onTapGesture { value = i }
            }
        }
    }
}

struct Stars: View {
    let value: Int
    var body: some View {
        let v = max(0, min(5, value))
        return Text(String(repeating: "★", count: v) + String(repeating: "☆", count: 5 - v))
            .font(.lrc(16))
            .kerning(2)
            .foregroundColor(Lrc.gold)
    }
}

/* ============================ remote images ============================ */
struct RemoteImage: View {
    let url: URL?
    var fit = false

    var body: some View {
        AsyncImage(url: url, transaction: Transaction(animation: .easeIn(duration: 0.25))) { phase in
            switch phase {
            case .success(let img):
                if fit {
                    img.resizable().scaledToFit()
                } else {
                    img.resizable().scaledToFill()
                }
            case .failure:
                Color(hex: 0xEAE3D0).overlay(Image(systemName: "photo").foregroundColor(Lrc.muted))
            default:
                Color(hex: 0xEAE3D0).overlay(ProgressView().tint(Lrc.green2))
            }
        }
    }
}

/// Fills its frame with a remote picture (cropped).
struct FillImage: View {
    let url: URL?
    var body: some View {
        Color.clear
            .overlay(RemoteImage(url: url))
            .clipped()
    }
}

/// Swipeable photo gallery with "1 / 3" counter.
struct ImagePager: View {
    let images: [Img]
    var aspect: CGFloat = 4.0 / 3.0
    @State var page = 0

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            TabView(selection: $page) {
                ForEach(Array(images.enumerated()), id: \.offset) { idx, img in
                    RemoteImage(url: Api.imageURL(img.path), fit: true)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .tag(idx)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            if images.count > 1 {
                Text("\(page + 1) / \(images.count)")
                    .font(.lrc(12, .bold))
                    .foregroundColor(.white)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(Capsule().fill(Color.black.opacity(0.6)))
                    .padding(12)
            }
        }
        .aspectRatio(aspect, contentMode: .fit)
        .frame(maxWidth: .infinity)
        .background(Color(hex: 0x0B1410))
    }
}

/* ============================ photos: existing (server) + new (camera / gallery) ============================ */
struct PhotoPickerView: View {
    @Binding var newPhotos: [NewPhoto]
    var existing: [Img] = []
    @Binding var removed: Set<Int>
    var single = false
    var stampRd = false                       // write the RD on photos taken with the camera
    var manualRd = ""                         // RD selected in the form, used when GPS gives none
    var onRd: (String) -> Void = { _ in }     // RD found by GPS while taking a photo
    var onBusy: (Bool) -> Void = { _ in }

    @State var stamping = false
    @State var items: [PhotosPickerItem] = []
    @State var camera = false
    @State var busy = false

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 10) {
                Button {
                    openCamera()
                } label: {
                    LineButtonLabel(title: stampRd ? "RD Camera" : "Camera", icon: "camera.fill")
                }
                .buttonStyle(PressStyle())
                PhotosPicker(selection: $items, maxSelectionCount: single ? 1 : 10, matching: .images) {
                    LineButtonLabel(title: "Gallery", icon: "photo.on.rectangle")
                }
                .buttonStyle(PressStyle())
            }
            if stampRd {
                Text("RD Camera writes the RD, date and GPS position on the photo. It is also saved in Photos (LRC).").font(.lrc(12)).foregroundColor(Lrc.muted).padding(.top, 6)
            }
            if stamping {
                Text("Getting GPS and writing the RD on the photo…").font(.lrc(12)).foregroundColor(Lrc.green2).padding(.top, 6)
            }
            if busy {
                Text("Preparing photos…").font(.lrc(12)).foregroundColor(Lrc.muted).padding(.top, 6)
            }
            if !existing.isEmpty || !newPhotos.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(existing) { img in existingThumb(img) }
                        ForEach(newPhotos) { p in newThumb(p) }
                    }
                }
                .padding(.top, 10)
                Text("\(existing.count - removed.count + newPhotos.count) photo(s) · first photo is the cover")
                    .font(.lrc(12)).foregroundColor(Lrc.muted).padding(.top, 6)
            }
        }
        .onChange(of: items) { list in
            guard !list.isEmpty else { return }
            busy = true
            onBusy(true)
            Task {
                var out: [NewPhoto] = []
                for it in list {
                    if let d = try? await it.loadTransferable(type: Data.self), let p = await PhotoTools.compress(data: d) {
                        out.append(p)
                    }
                }
                if out.count < list.count { toast("Some photos could not be read.") }
                add(out)
                items = []
                busy = false
                onBusy(false)
            }
        }
        .fullScreenCover(isPresented: $camera) {
            CameraPicker { img in
                if stampRd { stamp(img) } else if let p = PhotoTools.compress(img) { add([p]) }
            }
            .ignoresSafeArea()
        }
    }

    private func openCamera() {
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            toast("Camera is not available on this device.")
            return
        }
        guard stampRd else {
            camera = true
            return
        }
        Task {
            await Gps.shared.askPermission()
            camera = true
        }
    }

    private func stamp(_ img: UIImage) {
        let taken = Date()
        stamping = true
        onBusy(true)
        Task {
            let info = await RdStamp.detect(manualRd: manualRd, taken: taken)
            if let p = PhotoTools.compress(img, stamp: info) {
                add([p])
                if let rd = info.gpsRd { onRd(rd) }
                if !info.hasRd { toast(RdStamp.notFound) }
                Task { await Gallery.save(p.data, name: RdStamp.fileName(info, taken: taken), quiet: !info.hasRd) }
            } else {
                toast("The photo could not be read. Please take it again.")
            }
            stamping = false
            onBusy(false)
        }
    }

    private func add(_ list: [NewPhoto]) {
        guard !list.isEmpty else { return }
        if single { newPhotos = [list[0]] } else { newPhotos.append(contentsOf: list) }
    }

    private func existingThumb(_ img: Img) -> some View {
        let gone = removed.contains(img.id)
        return ZStack(alignment: .bottom) {
            FillImage(url: Api.imageURL(img.path)).opacity(gone ? 0.3 : 1)
            Text(gone ? "Undo" : "Remove")
                .font(.lrc(11, .bold)).foregroundColor(.white)
                .frame(maxWidth: .infinity).padding(3)
                .background(gone ? Lrc.green2 : Lrc.red.opacity(0.85))
        }
        .frame(width: 92, height: 92)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .onTapGesture {
            guard img.id > 0 else { return }
            if gone { removed.remove(img.id) } else { removed.insert(img.id) }
        }
    }

    private func newThumb(_ p: NewPhoto) -> some View {
        ZStack {
            Image(uiImage: p.image).resizable().scaledToFill().frame(width: 92, height: 92).clipped()
            VStack {
                HStack {
                    Spacer()
                    Button { newPhotos.removeAll { $0.id == p.id } } label: {
                        Image(systemName: "xmark").font(.system(size: 12, weight: .bold)).foregroundColor(.white)
                            .frame(width: 26, height: 26).background(Circle().fill(Color.black.opacity(0.6)))
                    }
                    .buttonStyle(.plain)
                }
                Spacer()
                HStack {
                    Text("NEW").font(.lrc(9, .heavy)).foregroundColor(Lrc.dark)
                        .padding(.horizontal, 5).padding(.vertical, 1)
                        .background(RoundedRectangle(cornerRadius: 6).fill(Lrc.gold))
                    Spacer()
                }
            }
            .padding(4)
        }
        .frame(width: 92, height: 92)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }
}

struct CameraPicker: UIViewControllerRepresentable {
    let onImage: (UIImage) -> Void
    @Environment(\.dismiss) var dismiss

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let p = UIImagePickerController()
        p.sourceType = .camera
        p.delegate = context.coordinator
        return p
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let parent: CameraPicker
        init(_ p: CameraPicker) { parent = p }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let img = info[.originalImage] as? UIImage { parent.onImage(img) }
            parent.dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            parent.dismiss()
        }
    }
}

/* ============================ helpers ============================ */
/// Two-letter avatar from a name ("Farhan Ali" -> "FA").
func initialsOf(_ name: String) -> String {
    let parts = name.split(whereSeparator: { $0.isWhitespace }).map(String.init)
    if parts.isEmpty { return "?" }
    if parts.count == 1 { return String(parts[0].prefix(2)).uppercased() }
    return (String(parts[0].prefix(1)) + String(parts[1].prefix(1))).uppercased()
}

/// Bool binding for "item != nil" (used for confirm dialogs).
func isPresent<T>(_ b: Binding<T?>) -> Binding<Bool> {
    Binding(get: { b.wrappedValue != nil }, set: { if !$0 { b.wrappedValue = nil } })
}

extension Binding where Value == String {
    /// Transforms every typed value (e.g. digits only, uppercase).
    func transform(_ f: @escaping (String) -> String) -> Binding<String> {
        Binding(get: { self.wrappedValue }, set: { self.wrappedValue = f($0) })
    }
}

/// Hides the keyboard.
func endEditing() {
    UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
}
