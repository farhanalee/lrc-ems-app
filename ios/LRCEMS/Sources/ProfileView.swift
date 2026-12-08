import SwiftUI
import UIKit
import UserNotifications

struct ProfileView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.openURL) private var openURL
    @State private var notifyStatus = "Checking…"
    @State private var confirmLogout = false

    private var version: String {
        let v = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0"
        let b = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "1"
        return "\(v) (\(b))"
    }

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 16) {
                if let u = app.user {
                    userCard(u)
                    permissionsCard(u)
                } else {
                    guestCard
                }
                settingsCard
                if app.user != nil {
                    GlassButton(title: "Logout", icon: "rectangle.portrait.and.arrow.right", tint: theme.p.red) {
                        confirmLogout = true
                    }
                }
                Text("LRC EMS for iPhone · Developed by Farhan Ali Mangi\n0304-5466951 · Farhanalee26@gmail.com")
                    .font(.system(size: 11)).foregroundColor(theme.p.muted).multilineTextAlignment(.center)
                    .padding(.top, 4)
            }
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 130)
        }
        .refreshable {
            await app.refreshUser()
            await loadNotifyStatus()
        }
        .task { await loadNotifyStatus() }
        .confirmationDialog("Logout from this iPhone?", isPresented: $confirmLogout, titleVisibility: .visible) {
            Button("Logout", role: .destructive) { app.logout() }
            Button("Cancel", role: .cancel) {}
        }
    }

    private func userCard(_ u: User) -> some View {
        VStack(spacing: 10) {
            Avatar(initials: u.initials, size: 78)
            Text(u.fullname).font(.system(size: 22, weight: .black)).foregroundColor(.white)
            Text("@\(u.username)").font(.system(size: 13, weight: .semibold)).foregroundColor(.white.opacity(0.85))
            HStack(spacing: 8) {
                Pill(text: u.role, color: .white, soft: Color.white.opacity(0.22), icon: "checkmark.shield.fill")
                if u.superAdmin {
                    Pill(text: "Full access", color: .white, soft: Color.white.opacity(0.22), icon: "star.fill")
                }
            }
            if !u.email.isEmpty {
                Text(u.email).font(.system(size: 12)).foregroundColor(.white.opacity(0.85))
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 24)
        .overlay(alignment: .topTrailing) { GlassOrb().frame(width: 50, height: 50).padding(12) }
        .lit(30, Brand.hero)
    }

    private func permissionsCard(_ u: User) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionTitle(title: "Your access", trailing: u.superAdmin ? "All" : "\(u.permissions.count)")
            if u.superAdmin {
                Text("You can open every section of the portal and the app.")
                    .font(.system(size: 13)).foregroundColor(theme.p.muted)
            } else if u.permissions.isEmpty {
                Text("No sections yet. Ask the administrator for access.")
                    .font(.system(size: 13)).foregroundColor(theme.p.muted)
            } else {
                FlowChips(items: u.permissions.map { permissionLabel($0) })
            }
        }
        .padding(16)
        .glass(26)
    }

    private var guestCard: some View {
        VStack(spacing: 12) {
            Image(systemName: "person.crop.circle.badge.questionmark")
                .font(.system(size: 40, weight: .bold)).foregroundColor(.white)
            Text("You are not logged in").font(.system(size: 20, weight: .black)).foregroundColor(.white)
            Text("Login to apply leave and open your staff sections.")
                .font(.system(size: 13)).foregroundColor(.white.opacity(0.9)).multilineTextAlignment(.center)
            Button(action: { app.showLogin = true }) {
                Text("Staff Login").font(.system(size: 15, weight: .heavy)).foregroundColor(Color(hex: 0x5B2DD6))
                    .padding(.horizontal, 26).padding(.vertical, 12)
                    .background(Capsule().fill(Color.white))
            }
            .buttonStyle(SinkButtonStyle())
        }
        .frame(maxWidth: .infinity)
        .padding(24)
        .lit(30, Brand.night)
    }

    private var settingsCard: some View {
        VStack(alignment: .leading, spacing: 6) {
            SectionTitle(title: "Settings")
            Toggle(isOn: Binding(get: { theme.dark }, set: { v in withAnimation { theme.dark = v } })) {
                Label("Dark mode", systemImage: theme.dark ? "moon.fill" : "sun.max.fill")
                    .font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.ink)
            }
            .tint(theme.p.violet)
            .padding(.vertical, 6)

            Button(action: openNotificationSettings) {
                HStack {
                    Label("Notifications", systemImage: "bell.fill")
                        .font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.ink)
                    Spacer()
                    Text(notifyStatus).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.muted)
                    Image(systemName: "chevron.right").font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.muted)
                }
                .padding(.vertical, 6)
            }
            .buttonStyle(.plain)

            if app.user != nil {
                Button(action: { app.portalPage = PortalPage(title: "Portal", path: "dashboard.php") }) {
                    HStack {
                        Label("Open portal", systemImage: "globe")
                            .font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.ink)
                        Spacer()
                        Image(systemName: "chevron.right").font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.muted)
                    }
                    .padding(.vertical, 6)
                }
                .buttonStyle(.plain)
            }

            InfoRow(label: "App version", value: version, icon: "info.circle.fill")
            InfoRow(label: "Server", value: "ems.lrcpk.com", icon: "cloud.fill")
        }
        .padding(16)
        .glass(26)
    }

    private func loadNotifyStatus() async {
        let s = await UNUserNotificationCenter.current().notificationSettings()
        switch s.authorizationStatus {
        case .authorized, .provisional, .ephemeral: notifyStatus = "On"
        case .denied: notifyStatus = "Off - tap to allow"
        default: notifyStatus = "Not asked yet"
        }
    }

    private func openNotificationSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
    }
}

/// Simple wrapping chips (iOS 16 has no built-in flow layout).
private struct FlowChips: View {
    @EnvironmentObject var theme: ThemeStore
    let items: [String]

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 140), spacing: 8)], alignment: .leading, spacing: 8) {
            ForEach(items, id: \.self) { item in
                Text(item)
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(theme.p.blue)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                    .padding(.horizontal, 10).padding(.vertical, 7)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Capsule().fill(theme.p.blueSoft))
            }
        }
    }
}

/// Readable names for permission keys (same catalog as the portal).
func permissionLabel(_ key: String) -> String {
    let names: [String: String] = [
        "vehicle_search": "Vehicle No. Search", "vehicles_view": "View Vehicle Lists", "vehicles_add": "Add New Vehicle",
        "vehicles_edit": "Update / Approve / Delete", "vehicle_pass": "Resident Vehicle Pass", "vehicle_pass_monitor": "Pass Scan Monitor",
        "employees": "Employees", "complaints": "Employee Complaints", "payroll": "Payroll", "departments": "Departments",
        "letters": "Employee Letters", "leaves": "Leave Records", "users": "Users & Permissions", "app_banners": "App Banners",
        "app_notify": "App Notifications",
    ]
    return names[key] ?? key.replacingOccurrences(of: "_", with: " ").capitalized
}
