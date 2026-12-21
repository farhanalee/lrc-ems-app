import SwiftUI

/// One row in the in-app notification list (Facebook style).
/// type: leave | vehicle | message | job | update · open: home | leaves | vehicles | careers | job:<id> | leave:<name> | link
struct InboxItem: Identifiable, Codable, Equatable {
    let id: String
    let type: String
    let title: String
    let body: String
    let time: Date
    let open: String
    var link: String = ""
    var photo: String = ""
    var name: String = ""
    var read: Bool = false
}

/// Every notification the app showed (last 150) with read / unread, saved on the phone.
@MainActor
final class InboxStore: ObservableObject {
    static let shared = InboxStore()
    private let key = "ems_inbox"

    @Published private(set) var items: [InboxItem] = []
    /// Newest item that arrived while the app is open (slide-down pop-up).
    @Published var popup: InboxItem?
    /// "You have N new notifications" bar after opening the app.
    @Published var openBanner = 0
    var appActive = true

    var unread: Int { items.filter { !$0.read }.count }

    init() { load() }

    func load() {
        if let data = UserDefaults.standard.data(forKey: key),
           let list = try? JSONDecoder().decode([InboxItem].self, from: data) {
            items = list.sorted { $0.time > $1.time }
        }
    }

    private func save() {
        items = Array(items.sorted { $0.time > $1.time }.prefix(150))
        if let data = try? JSONEncoder().encode(items) { UserDefaults.standard.set(data, forKey: key) }
    }

    func add(_ new: [InboxItem]) {
        let ids = Set(items.map { $0.id })
        let fresh = new.filter { !ids.contains($0.id) }
        if fresh.isEmpty { return }
        items.append(contentsOf: fresh)
        save()
        if appActive, let newest = fresh.filter({ !$0.read }).max(by: { $0.time < $1.time }) {
            withAnimation(.spring()) { popup = newest }
        }
    }

    func markRead(_ id: String) {
        guard let i = items.firstIndex(where: { $0.id == id }), !items[i].read else { return }
        items[i].read = true
        save()
    }

    func markAllRead() {
        for i in items.indices { items[i].read = true }
        save()
    }

    func remove(_ id: String) {
        items.removeAll { $0.id == id }
        save()
    }
}

// MARK: - helpers

private func kind(_ type: String) -> (icon: String, color: Color) {
    switch type {
    case "leave": return ("calendar", Color(hex: 0x00A86F))
    case "vehicle": return ("car.fill", Color(hex: 0x4F5BFF))
    case "job": return ("briefcase.fill", Color(hex: 0xFF7A1A))
    case "update": return ("arrow.down.app.fill", Color(hex: 0x8B3DFF))
    default: return ("megaphone.fill", Color(hex: 0xE0399A))
    }
}

/// "Just now", "5m", "3h", "2d", "12 Dec" - like Facebook.
func timeAgo(_ d: Date, now: Date = Date()) -> String {
    let s = Int(now.timeIntervalSince(d))
    if s < 60 { return "Just now" }
    if s < 3600 { return "\(s / 60)m" }
    if s < 86_400 { return "\(s / 3600)h" }
    if s < 7 * 86_400 { return "\(s / 86_400)d" }
    let f = DateFormatter()
    f.locale = Locale(identifier: "en_US")
    f.dateFormat = "d MMM"
    return f.string(from: d)
}

private let fbBlue = Color(hex: 0x1877F2)

/// Round picture (employee photo for leaves, coloured icon otherwise) with a small type badge.
struct NotificationAvatar: View {
    @EnvironmentObject var theme: ThemeStore
    let item: InboxItem
    var size: CGFloat = 56

    var body: some View {
        let k = kind(item.type)
        ZStack(alignment: .bottomTrailing) {
            if item.type == "leave" && !item.name.isEmpty {
                EmployeePhotoView(name: item.name, photo: item.photo, size: size, zoom: false)
            } else {
                Image(systemName: k.icon).font(.system(size: size * 0.4, weight: .bold)).foregroundColor(k.color)
                    .frame(width: size, height: size)
                    .background(Circle().fill(k.color.opacity(0.16)))
            }
            Image(systemName: k.icon).font(.system(size: size * 0.2, weight: .bold)).foregroundColor(.white)
                .frame(width: size * 0.42, height: size * 0.42)
                .background(Circle().fill(k.color))
                .overlay(Circle().strokeBorder(theme.p.card, lineWidth: 2.5))
                .offset(x: 4, y: 4)
        }
        .frame(width: size + 4, height: size + 4, alignment: .topLeading)
    }
}

// MARK: - Notifications screen

struct NotificationsView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @ObservedObject var inbox = InboxStore.shared
    @Environment(\.dismiss) private var dismiss
    @State private var onlyUnread = false

    var body: some View {
        let shown = onlyUnread ? inbox.items.filter { !$0.read } : inbox.items
        let fresh = shown.filter { !$0.read }
        let earlier = shown.filter { $0.read }
        ZStack {
            SceneBackground()
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 4) {
                    header
                    if shown.isEmpty {
                        EmptyStateView(icon: "bell.slash.fill", title: onlyUnread ? "No unread notifications" : "No notifications yet",
                                       text: "New leaves, new vehicles, job openings and office messages will appear here.")
                            .padding(.top, 20)
                    }
                    TimelineView(.periodic(from: .now, by: 60)) { ctx in
                        VStack(alignment: .leading, spacing: 4) {
                            if !fresh.isEmpty {
                                label("New")
                                ForEach(fresh) { row($0, now: ctx.date) }
                            }
                            if !earlier.isEmpty {
                                label("Earlier")
                                ForEach(earlier) { row($0, now: ctx.date) }
                            }
                        }
                    }
                }
                .padding(.horizontal, 10)
                .padding(.bottom, 40)
            }
        }
        .preferredColorScheme(theme.dark ? .dark : .light)
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Button(action: { dismiss() }) {
                    Image(systemName: "chevron.left").font(.system(size: 17, weight: .bold)).foregroundColor(Color(hex: 0x4F5BFF))
                        .frame(width: 42, height: 42).background(Circle().fill(Color.white))
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text("Notifications").font(.system(size: 24, weight: .black))
                    Text(inbox.unread > 0 ? "\(inbox.unread) new" : "You're all caught up").font(.system(size: 13)).opacity(0.9)
                }
                Spacer()
            }
            HStack(spacing: 8) {
                chip("All", !onlyUnread) { onlyUnread = false }
                chip(inbox.unread > 0 ? "Unread (\(inbox.unread))" : "Unread", onlyUnread) { onlyUnread = true }
                Spacer()
                if inbox.unread > 0 {
                    Button(action: { inbox.markAllRead() }) {
                        Label("Mark all read", systemImage: "checkmark.circle.fill")
                            .font(.system(size: 12, weight: .bold))
                            .padding(.horizontal, 12).padding(.vertical, 8)
                            .background(Capsule().fill(Color.white.opacity(0.22)))
                    }
                }
            }
        }
        .foregroundColor(.white)
        .padding(18)
        .lit(30, Brand.hero)
        .padding(.horizontal, 6)
        .padding(.top, 10)
    }

    private func chip(_ t: String, _ sel: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(t).font(.system(size: 13, weight: .heavy))
                .foregroundColor(sel ? Color(hex: 0x4F5BFF) : .white)
                .padding(.horizontal, 14).padding(.vertical, 8)
                .background(Capsule().fill(sel ? Color.white : Color.white.opacity(0.22)))
        }
    }

    private func label(_ t: String) -> some View {
        Text(t).font(.system(size: 18, weight: .black)).foregroundColor(theme.p.ink).padding(.leading, 10).padding(.top, 16).padding(.bottom, 4)
    }

    private func row(_ n: InboxItem, now: Date) -> some View {
        HStack(spacing: 12) {
            NotificationAvatar(item: n)
            VStack(alignment: .leading, spacing: 2) {
                Text(n.title).font(.system(size: 15, weight: n.read ? .semibold : .heavy)).foregroundColor(theme.p.ink).lineLimit(2)
                if !n.body.isEmpty { Text(n.body).font(.system(size: 13)).foregroundColor(theme.p.ink2).lineLimit(2) }
                Text(timeAgo(n.time, now: now)).font(.system(size: 12, weight: n.read ? .regular : .bold))
                    .foregroundColor(n.read ? theme.p.muted : fbBlue)
            }
            Spacer(minLength: 4)
            VStack(spacing: 8) {
                Button(action: { withAnimation { inbox.remove(n.id) } }) {
                    Image(systemName: "xmark").font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.muted).frame(width: 28, height: 28)
                }
                if !n.read { Circle().fill(fbBlue).frame(width: 11, height: 11) }
            }
        }
        .padding(10)
        .background(RoundedRectangle(cornerRadius: 20, style: .continuous)
            .fill(n.read ? (theme.dark ? Color(hex: 0x1B2052) : Color.white) : (theme.dark ? Color(hex: 0x1F2A66) : Color(hex: 0xE7F0FF))))
        .contentShape(Rectangle())
        .onTapGesture {
            inbox.markRead(n.id)
            dismiss()
            let open = n.open, link = n.link
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { app.openTarget(open, link: link) }
        }
    }
}

// MARK: - pop-ups

/// New notification while the app is open: card slides down from the top for 5 s (tap to open, swipe up to close).
struct InboxPopupView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @ObservedObject var inbox = InboxStore.shared

    var body: some View {
        VStack {
            if let n = inbox.popup {
                HStack(spacing: 10) {
                    NotificationAvatar(item: n, size: 46)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(n.title).font(.system(size: 14, weight: .heavy)).foregroundColor(theme.p.ink).lineLimit(2)
                        if !n.body.isEmpty { Text(n.body).font(.system(size: 12)).foregroundColor(theme.p.ink2).lineLimit(1) }
                        Text("Just now · tap to open").font(.system(size: 11, weight: .bold)).foregroundColor(fbBlue)
                    }
                    Spacer()
                    Button(action: { withAnimation { inbox.popup = nil } }) {
                        Image(systemName: "xmark").font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.muted).frame(width: 28, height: 28)
                    }
                }
                .padding(12)
                .background(RoundedRectangle(cornerRadius: 24, style: .continuous).fill(theme.dark ? Color(hex: 0x1B2052) : Color.white))
                .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).strokeBorder(theme.p.line, lineWidth: 1))
                .shadow(color: Color.black.opacity(theme.dark ? 0.5 : 0.18), radius: 16, x: 0, y: 8)
                .padding(.horizontal, 12)
                .padding(.top, 6)
                .onTapGesture {
                    withAnimation { inbox.popup = nil }
                    inbox.markRead(n.id)
                    app.openTarget(n.open, link: n.link)
                }
                .gesture(DragGesture().onEnded { v in if v.translation.height < -10 { withAnimation { inbox.popup = nil } } })
                .transition(.move(edge: .top).combined(with: .opacity))
                .task(id: n.id) {
                    try? await Task.sleep(nanoseconds: 5_000_000_000)
                    if inbox.popup?.id == n.id { withAnimation { inbox.popup = nil } }
                }
            } else if inbox.openBanner > 0 {
                let count = inbox.openBanner
                HStack(spacing: 12) {
                    Image(systemName: "bell.badge.fill").font(.system(size: 22, weight: .bold))
                    VStack(alignment: .leading, spacing: 1) {
                        Text("You have \(count) new notification\(count == 1 ? "" : "s")").font(.system(size: 15, weight: .heavy))
                        Text("Tap to see them").font(.system(size: 12)).opacity(0.9)
                    }
                    Spacer()
                    Button(action: { withAnimation { inbox.openBanner = 0 } }) {
                        Image(systemName: "xmark").font(.system(size: 12, weight: .bold)).frame(width: 28, height: 28)
                    }
                }
                .foregroundColor(.white)
                .padding(.horizontal, 16).padding(.vertical, 14)
                .background(RoundedRectangle(cornerRadius: 24, style: .continuous).fill(fbBlue))
                .shadow(color: fbBlue.opacity(0.4), radius: 12, x: 0, y: 8)
                .padding(.horizontal, 12)
                .padding(.top, 6)
                .onTapGesture {
                    withAnimation { inbox.openBanner = 0 }
                    app.showNotifications = true
                }
                .transition(.move(edge: .top).combined(with: .opacity))
                .task {
                    try? await Task.sleep(nanoseconds: 6_000_000_000)
                    withAnimation { inbox.openBanner = 0 }
                }
            }
            Spacer()
        }
        .animation(.spring(), value: inbox.popup?.id)
        .animation(.spring(), value: inbox.openBanner)
    }
}

/// Bell with a red unread counter (Facebook style); wiggles when something new arrives.
struct NotificationBell: View {
    @EnvironmentObject var theme: ThemeStore
    @ObservedObject var inbox = InboxStore.shared
    let action: () -> Void
    @State private var angle: Double = 0
    @State private var last = 0

    var body: some View {
        let unread = inbox.unread
        CircleIconButton(icon: "bell.fill", tint: theme.p.blue, action: action)
            .rotationEffect(.degrees(angle), anchor: .top)
            .overlay(alignment: .topTrailing) {
                if unread > 0 {
                    Text(unread > 99 ? "99+" : "\(unread)")
                        .font(.system(size: unread > 9 ? 9 : 10, weight: .heavy)).foregroundColor(.white)
                        .padding(.horizontal, 5)
                        .frame(minWidth: 19, minHeight: 19)
                        .background(Capsule().fill(Color(hex: 0xE41E3F)))
                        .overlay(Capsule().strokeBorder(Color.white, lineWidth: 1.5))
                        .offset(x: 5, y: -4)
                }
            }
            .onChange(of: unread) { n in
                if n > last {
                    withAnimation(.easeInOut(duration: 0.09).repeatCount(5, autoreverses: true)) { angle = 16 }
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { withAnimation { angle = 0 } }
                }
                last = n
            }
            .onAppear { last = unread }
    }
}
