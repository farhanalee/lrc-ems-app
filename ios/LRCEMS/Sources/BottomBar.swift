import SwiftUI

/// 5-slot glass bar: Home · Vehicles · [centre button] · Leaves · Profile.
/// Centre button = Login when signed out, "+" Quick create when signed in.
struct BottomBar: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Binding var quickOpen: Bool

    var body: some View {
        ZStack(alignment: .top) {
            HStack(spacing: 0) {
                TabItem(tab: .home, icon: "house.fill", label: "Home")
                TabItem(tab: .vehicles, icon: "car.fill", label: "Vehicles")
                VStack {
                    Spacer()
                    Text(app.user == nil ? "Login" : (quickOpen ? "Close" : "Create"))
                        .font(.system(size: 11, weight: .heavy))
                        .foregroundColor(theme.p.violet)
                        .padding(.bottom, 8)
                }
                .frame(width: 84)
                TabItem(tab: .leaves, icon: "calendar", label: "Leaves")
                TabItem(tab: .profile, icon: "person.crop.circle.fill", label: "Profile")
            }
            .padding(.horizontal, 6)
            .frame(height: 72)
            .glass(30, depth: 18)
            .padding(.top, 28)

            CenterButton(signedIn: app.user != nil, open: quickOpen) {
                if app.user == nil {
                    app.showLogin = true
                } else {
                    withAnimation(.spring(response: 0.35, dampingFraction: 0.75)) { quickOpen.toggle() }
                }
            }
        }
        .frame(height: 100)
        .padding(.horizontal, 12)
        .padding(.bottom, 4)
    }
}

private struct TabItem: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    let tab: AppTab
    let icon: String
    let label: String

    var body: some View {
        let selected = app.tab == tab
        Button(action: {
            withAnimation(.spring(response: 0.3, dampingFraction: 0.7)) { app.tab = tab }
        }) {
            VStack(spacing: 3) {
                Image(systemName: icon)
                    .font(.system(size: 19, weight: .bold))
                    .frame(width: 50, height: 30)
                    .background(Capsule().fill(selected ? theme.p.blueSoft : Color.clear))
                    .offset(y: selected ? -2 : 0)
                Text(label).font(.system(size: 11, weight: selected ? .heavy : .semibold)).lineLimit(1)
            }
            .foregroundColor(selected ? theme.p.blue : theme.p.muted)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct CenterButton: View {
    @EnvironmentObject var theme: ThemeStore
    let signedIn: Bool
    let open: Bool
    let action: () -> Void
    @State private var pulse = false

    var body: some View {
        ZStack {
            if !open {
                Circle()
                    .fill(Brand.hero)
                    .frame(width: 62, height: 62)
                    .scaleEffect(pulse ? 1.38 : 1)
                    .opacity(pulse ? 0 : 0.5)
            }
            Circle()
                .fill(theme.dark ? Color(hex: 0x1B2052, alpha: 0.95) : Color.white.opacity(0.85))
                .overlay(Circle().strokeBorder(theme.dark ? Color(hex: 0xB7BCFF, alpha: 0.4) : Color.white, lineWidth: 1.2))
                .frame(width: 72, height: 72)
            Button(action: action) {
                Image(systemName: signedIn ? "plus" : "lock.open.fill")
                    .font(.system(size: signedIn ? 28 : 22, weight: .bold))
                    .foregroundColor(.white)
                    .rotationEffect(.degrees(signedIn && open ? 135 : 0))
                    .frame(width: 58, height: 58)
                    .background(Circle().fill(Brand.button))
                    .overlay(Circle().strokeBorder(Color.white.opacity(0.5), lineWidth: 1))
                    .shadow(color: Color(hex: 0x8B3DFF).opacity(0.6), radius: 12, x: 0, y: 8)
            }
            .buttonStyle(SinkButtonStyle())
            .accessibilityLabel(signedIn ? "Quick create" : "Login")
        }
        .frame(width: 72, height: 72)
        .onAppear {
            withAnimation(.easeOut(duration: 1.8).repeatForever(autoreverses: false)) { pulse = true }
        }
    }
}

/// Panel above the bar with create actions the user is allowed to use.
struct QuickPanel: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Binding var quickOpen: Bool

    private struct Item: Identifiable {
        let title: String
        let icon: String
        let color: Color
        let run: () -> Void
        var id: String { title }
    }

    private var items: [Item] {
        var list: [Item] = [Item(title: "Apply Leave", icon: "calendar.badge.plus", color: Color(hex: 0x00B37A)) {
            app.showLeaveForm = true
        }]
        let creates: [(String, String, String, String, Color)] = [
            ("Add Vehicle", "plus.circle.fill", "exempted-vehicle.php", "vehicles_add", Color(hex: 0x4F5BFF)),
            ("New Pass", "qrcode", "vehicle_pass.php", "vehicle_pass", Color(hex: 0x8B3DFF)),
            ("Add Employee", "person.badge.plus", "add-employee.php", "employees", Color(hex: 0x00B8D9)),
            ("Add User", "shield.lefthalf.filled", "add-admin.php", "users", Color(hex: 0xFF3D8B)),
            ("New Banner", "photo.on.rectangle", "app-banners.php", "app_banners", Color(hex: 0xFF7A1A)),
            ("Send Notice", "megaphone.fill", "app-notifications.php", "app_notify", Color(hex: 0x4F5BFF)),
        ]
        for c in creates where app.can(c.3) {
            let title = c.0
            let page = c.2
            list.append(Item(title: title, icon: c.1, color: c.4) {
                app.portalPage = PortalPage(title: title, path: page)
            })
        }
        return list
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Quick create").font(.system(size: 19, weight: .black)).foregroundColor(theme.p.ink)
            Text("Only what your permissions allow").font(.system(size: 12)).foregroundColor(theme.p.muted)
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 3), spacing: 14) {
                ForEach(items) { item in
                    Button(action: {
                        withAnimation { quickOpen = false }
                        item.run()
                    }) {
                        VStack(spacing: 7) {
                            Image(systemName: item.icon)
                                .font(.system(size: 22, weight: .bold))
                                .foregroundColor(.white)
                                .frame(width: 54, height: 54)
                                .lit(19, Brand.accent(item.color), glow: item.color)
                            Text(item.title).font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.ink).lineLimit(1)
                        }
                    }
                    .buttonStyle(SinkButtonStyle())
                }
            }
            .padding(.top, 12)
        }
        .padding(18)
        .glass(30, depth: 18)
        .padding(.horizontal, 12)
        .padding(.bottom, 8)
    }
}
