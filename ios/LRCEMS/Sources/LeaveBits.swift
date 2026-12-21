import SwiftUI

// MARK: - Dates

/// Reads leave dates in whatever format the portal sends them.
enum LeaveDates {
    private static let formats = [
        "yyyy-MM-dd", "dd-MM-yyyy", "d-M-yyyy", "dd/MM/yyyy", "d/M/yyyy", "dd.MM.yyyy",
        "dd-MMM-yyyy", "d-MMM-yyyy", "dd MMM yyyy", "d MMM yyyy", "dd MMM, yyyy", "MMM d, yyyy", "MMMM d, yyyy",
        "d MMMM yyyy", "dd MMMM yyyy", "EEE, dd MMM yyyy", "EEEE, d MMMM yyyy", "yyyy/MM/dd",
    ]
    private static let parsers: [DateFormatter] = formats.map { f in
        let d = DateFormatter()
        d.locale = Locale(identifier: "en_US_POSIX")
        d.dateFormat = f
        d.isLenient = false
        return d
    }

    static func parse(_ raw: String) -> Date? {
        var s = raw.trimmingCharacters(in: .whitespaces)
        if s.count > 10, s.dropFirst(4).first == "-" { s = String(s.prefix(10)) } // "2026-12-18 10:00:00"
        if s.isEmpty { return nil }
        for p in parsers {
            if let d = p.date(from: s) { return Calendar.current.startOfDay(for: d) }
        }
        let cap = s.capitalized // "18-dec-2026"
        if cap != s {
            for p in parsers { if let d = p.date(from: cap) { return Calendar.current.startOfDay(for: d) } }
        }
        return nil
    }

    static let pretty: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US")
        f.dateFormat = "EEE, d MMM"
        return f
    }()
}

enum LeavePhase { case upcoming, active, over, unknown }

/// Where a leave stands right now. The leave runs from the start of `start` until midnight after `end`.
struct LeaveClock {
    let phase: LeavePhase
    let start: Date?
    let end: Date?
    /// Seconds left until the leave ends (active) or starts (upcoming).
    let remaining: TimeInterval
    let totalDays: Int
    /// Leave days left, today included (active only).
    let daysLeft: Int
    let progress: Double

    var returnDate: Date? { end.flatMap { Calendar.current.date(byAdding: .day, value: 1, to: $0) } }

    init(from: String, to: String, now: Date = Date()) {
        let cal = Calendar.current
        let s = LeaveDates.parse(from) ?? LeaveDates.parse(to)
        var e = LeaveDates.parse(to) ?? s
        if let s0 = s, let e0 = e, e0 < s0 { e = s0 }
        guard let start = s, let end = e, let endAt = cal.date(byAdding: .day, value: 1, to: end) else {
            phase = .unknown; self.start = nil; self.end = nil; remaining = 0; totalDays = 0; daysLeft = 0; progress = 0
            return
        }
        self.start = start
        self.end = end
        totalDays = (cal.dateComponents([.day], from: start, to: end).day ?? 0) + 1
        if now < start {
            phase = .upcoming; remaining = start.timeIntervalSince(now); daysLeft = totalDays; progress = 0
        } else if now < endAt {
            phase = .active
            remaining = endAt.timeIntervalSince(now)
            daysLeft = (cal.dateComponents([.day], from: cal.startOfDay(for: now), to: end).day ?? 0) + 1
            progress = min(1, max(0, now.timeIntervalSince(start) / endAt.timeIntervalSince(start)))
        } else {
            phase = .over; remaining = 0; daysLeft = 0; progress = 1
        }
    }
}

/// "3d 4h", "5h 12m", "12m"
func shortDuration(_ t: TimeInterval) -> String {
    let s = Int(max(0, t))
    let d = s / 86_400, h = (s % 86_400) / 3600, m = (s % 3600) / 60
    if d > 0 { return "\(d)d \(h)h" }
    if h > 0 { return "\(h)h \(m)m" }
    return "\(max(m, 1))m"
}

/// "2d 05:12:33"
func clockText(_ t: TimeInterval) -> String {
    let s = Int(max(0, t))
    return String(format: "%dd %02d:%02d:%02d", s / 86_400, (s % 86_400) / 3600, (s % 3600) / 60, s % 60)
}

// MARK: - Photos

/// Employee photo lookup for leave cards: the portal's "photo" field first, otherwise (staff with the
/// Employees permission) the employee list - each name is looked up once and remembered.
@MainActor
final class EmployeePhotos {
    static let shared = EmployeePhotos()
    private var cache: [String: String] = [:]
    private var missed: [String: Date] = [:]
    private var pending: Set<String> = []

    private func key(_ name: String) -> String {
        name.lowercased().components(separatedBy: CharacterSet.alphanumerics.inverted).filter { !$0.isEmpty }.joined(separator: " ")
    }

    func remember(_ name: String, _ url: String) {
        if !name.isEmpty && !url.isEmpty {
            cache[key(name)] = url
            missed[key(name)] = nil
        }
    }

    func known(_ name: String) -> String? { cache[key(name)] }

    /// Best match by name: exact, then starts-with / contains, then the only result.
    private func pick(_ list: [(name: String, photo: String)], _ k: String) -> String? {
        let withPhoto = list.filter { !$0.photo.isEmpty }
        let m = withPhoto.first { key($0.name) == k }
            ?? withPhoto.first { key($0.name).hasPrefix(k) || k.hasPrefix(key($0.name)) }
            ?? withPhoto.first { key($0.name).contains(k) }
            ?? (withPhoto.count == 1 ? withPhoto.first : nil)
        return m?.photo
    }

    /// Photo sent with the leave -> employee list (Employees permission) -> leave search -> name suggestions.
    /// "No photo" is retried after 2 minutes (e.g. after login).
    func find(_ name: String, canSearch: Bool) async -> String? {
        let k = key(name)
        if k.count < 2 { return nil }
        if let v = cache[k] { return v }
        if let t = missed[k], Date().timeIntervalSince(t) < 120 { return nil }
        guard !pending.contains(k) else { return nil }
        pending.insert(k)
        defer { pending.remove(k) }
        var url: String?
        if canSearch, let list = try? await API.shared.employeePhotos(name) { url = pick(list, k) }
        if url == nil, let r = try? await API.shared.searchLeaves(name) {
            if let p = r.profile?.photo, !p.isEmpty { url = p } else { url = r.leaves.first { !$0.photo.isEmpty }?.photo }
        }
        if url == nil, let list = try? await API.shared.employeeSuggestionPhotos(name) { url = pick(list, k) }
        if let u = url { cache[k] = u; missed[k] = nil } else { missed[k] = Date() }
        return url
    }
}

/// Employee photo with initials while loading / when there is none. `onLeave` adds a glowing green ring.
struct EmployeePhotoView: View {
    @EnvironmentObject var app: AppState
    let name: String
    let photo: String
    var size: CGFloat = 46
    var onLeave = false
    var zoom = true

    @State private var url: String?
    @State private var glow = false
    @State private var viewer: ViewerItem?

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: size * 0.36, style: .continuous)
        ZStack(alignment: .bottomTrailing) {
            ZStack {
                shape.fill(Brand.avatar)
                Text(initialsOf(name)).font(.system(size: size * 0.34, weight: .black)).foregroundColor(.white)
                if let u = url, let link = URL(string: u) {
                    AsyncImage(url: link) { phase in
                        if let img = phase.image { img.resizable().scaledToFill() } else { Color.clear }
                    }
                }
            }
            .frame(width: size, height: size)
            .clipShape(shape)
            .overlay(shape.strokeBorder(onLeave ? Color(hex: 0x00B37A).opacity(glow ? 1 : 0.45) : Color.white.opacity(0.6), lineWidth: onLeave ? 2.5 : 1))
            .shadow(color: Color(hex: 0x8B3DFF).opacity(0.3), radius: 6, x: 0, y: 4)
            .onTapGesture { if zoom, let u = url { viewer = ViewerItem(url: u, title: name) } }
            if onLeave {
                Circle().fill(Color(hex: 0x00B37A)).frame(width: size * 0.26, height: size * 0.26)
                    .overlay(Circle().strokeBorder(Color.white, lineWidth: 2))
                    .offset(x: 3, y: 3)
            }
        }
        .task(id: name + "|" + photo) {
            if !photo.isEmpty {
                EmployeePhotos.shared.remember(name, photo)
                url = photo
            } else {
                url = EmployeePhotos.shared.known(name)
                // keep trying until a photo is found (lookups are cached, so this is cheap)
                while url == nil && !Task.isCancelled {
                    url = await EmployeePhotos.shared.find(name, canSearch: app.can("employees"))
                    if url == nil { try? await Task.sleep(nanoseconds: 125_000_000_000) }
                }
            }
        }
        .onAppear {
            if onLeave { withAnimation(.easeInOut(duration: 1.1).repeatForever(autoreverses: true)) { glow = true } }
        }
        .fullScreenCover(item: $viewer) { item in ImageViewer(url: item.url, title: item.title) }
    }
}

// MARK: - Countdown

/// Small pill: "Ends in 2d 5h" / "Starts in 3d" / "Back on duty".
struct LeaveCountdownPill: View {
    @EnvironmentObject var theme: ThemeStore
    let from: String
    let to: String
    var state = ""
    var days = ""

    var body: some View {
        TimelineView(.periodic(from: .now, by: 30)) { ctx in
            let c = LeaveClock(from: from, to: to, now: ctx.date)
            switch c.phase {
            case .active: Pill(text: "Ends in \(shortDuration(c.remaining))", color: theme.p.green, soft: theme.p.greenSoft, icon: "hourglass")
            case .upcoming: Pill(text: "Starts in \(shortDuration(c.remaining))", color: theme.p.blue, soft: theme.p.blueSoft, icon: "clock")
            case .over: Pill(text: "\(c.totalDays)d · Back on duty", color: theme.p.muted, soft: theme.p.line)
            case .unknown:
                let st = leaveStateStyle(state, theme.p)
                Pill(text: state.isEmpty ? (days.isEmpty ? "Leave" : "\(days)d") : st.text, color: st.color, soft: st.soft)
            }
        }
    }
}

/// Big live countdown for a running or upcoming leave: DAYS : HRS : MIN : SEC, progress and return date.
struct LeaveCountdownPanel: View {
    let from: String
    let to: String
    @State private var blink = false

    var body: some View {
        TimelineView(.periodic(from: .now, by: 1)) { ctx in
            let c = LeaveClock(from: from, to: to, now: ctx.date)
            if c.phase == .active || c.phase == .upcoming {
                panel(c)
            }
        }
    }

    private func panel(_ c: LeaveClock) -> some View {
        let active = c.phase == .active
        let s = Int(c.remaining)
        let grad = active
            ? LinearGradient(colors: [Color(hex: 0x00B37A), Color(hex: 0x00A3A3), Color(hex: 0x4F5BFF)], startPoint: .topLeading, endPoint: .bottomTrailing)
            : LinearGradient(colors: [Color(hex: 0x4F5BFF), Color(hex: 0x8B3DFF)], startPoint: .topLeading, endPoint: .bottomTrailing)
        return VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Circle().fill(Color.white).frame(width: 8, height: 8).opacity(blink ? 1 : 0.3)
                Text(active ? "ON LEAVE NOW · \(c.daysLeft) day\(c.daysLeft == 1 ? "" : "s") left" : "LEAVE STARTS SOON")
                    .font(.system(size: 12, weight: .heavy)).kerning(0.8)
                Spacer()
                Image(systemName: active ? "hourglass" : "clock").font(.system(size: 15, weight: .bold))
            }
            HStack(spacing: 8) {
                box(s / 86_400, "DAYS")
                box((s % 86_400) / 3600, "HRS")
                box((s % 3600) / 60, "MIN")
                box(s % 60, "SEC")
            }
            if active {
                GeometryReader { g in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color.white.opacity(0.25))
                        Capsule().fill(Color.white).frame(width: g.size.width * c.progress)
                    }
                }
                .frame(height: 8)
            }
            HStack(spacing: 6) {
                Image(systemName: "calendar.badge.checkmark").font(.system(size: 13, weight: .bold))
                if active, let end = c.end, let back = c.returnDate {
                    Text("Leave ends \(LeaveDates.pretty.string(from: end)) · back on duty \(LeaveDates.pretty.string(from: back))")
                } else if let st = c.start {
                    Text("Leave starts \(LeaveDates.pretty.string(from: st)) · \(c.totalDays) day\(c.totalDays == 1 ? "" : "s")")
                }
            }
            .font(.system(size: 12, weight: .semibold))
            .opacity(0.95)
        }
        .foregroundColor(.white)
        .padding(16)
        .background(RoundedRectangle(cornerRadius: 26, style: .continuous).fill(grad))
        .shadow(color: Color(hex: active ? 0x00B37A : 0x4F5BFF).opacity(0.4), radius: 12, x: 0, y: 8)
        .onAppear { withAnimation(.easeInOut(duration: 0.8).repeatForever(autoreverses: true)) { blink = true } }
    }

    private func box(_ v: Int, _ label: String) -> some View {
        VStack(spacing: 1) {
            Text(String(format: "%02d", max(0, v))).font(.system(size: 24, weight: .black, design: .monospaced))
            Text(label).font(.system(size: 9, weight: .heavy)).kerning(1).opacity(0.85)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Color.white.opacity(0.2)))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(Color.white.opacity(0.35), lineWidth: 1))
    }
}
