import SwiftUI
import UIKit

struct JobRef: Identifiable { let id: Int }

enum AppTab: Hashable {
    case home, vehicles, leaves, profile
}

/// A portal page opened inside the app (staff sections).
struct PortalPage: Identifiable {
    let title: String
    let path: String
    var id: String { path }
    var url: URL? { URL(string: API.base + "admin/" + path) }
}

/// Staff sections - shown by permission (same list as the Android quick actions).
struct StaffLink: Identifiable {
    let title: String
    let icon: String
    let page: String
    let perm: String?
    let color: Color
    var id: String { page + title }
}

let staffLinks: [StaffLink] = [
    StaffLink(title: "All Vehicles", icon: "car.2.fill", page: "vehicles.php", perm: "vehicles_view", color: Color(hex: 0x4F5BFF)),
    StaffLink(title: "Add Vehicle", icon: "plus.circle.fill", page: "exempted-vehicle.php", perm: "vehicles_add", color: Color(hex: 0x00B37A)),
    StaffLink(title: "Vehicle Passes", icon: "qrcode", page: "vehicle_pass.php", perm: "vehicle_pass", color: Color(hex: 0x8B3DFF)),
    StaffLink(title: "Pass Scans", icon: "qrcode.viewfinder", page: "vehicle_pass_scan_history.php", perm: "vehicle_pass_monitor", color: Color(hex: 0x00B8D9)),
    StaffLink(title: "Employees", icon: "person.3.fill", page: "emplist.php", perm: "employees", color: Color(hex: 0xFF7A1A)),
    StaffLink(title: "Add Employee", icon: "person.badge.plus", page: "add-employee.php", perm: "employees", color: Color(hex: 0xFF3D8B)),
    StaffLink(title: "Leave Records", icon: "calendar", page: "leave-section.php", perm: "leaves", color: Color(hex: 0x4F5BFF)),
    StaffLink(title: "Users", icon: "shield.lefthalf.filled", page: "manage-admin.php", perm: "users", color: Color(hex: 0x8B3DFF)),
    StaffLink(title: "App Banners", icon: "photo.on.rectangle", page: "app-banners.php", perm: "app_banners", color: Color(hex: 0x00B8D9)),
    StaffLink(title: "Send Notice", icon: "megaphone.fill", page: "app-notifications.php", perm: "app_notify", color: Color(hex: 0xFF3D8B)),
    StaffLink(title: "Dashboard", icon: "square.grid.2x2.fill", page: "dashboard.php", perm: nil, color: Color(hex: 0x00B37A)),
]

@MainActor
final class AppState: ObservableObject {
    @Published var user: User?
    @Published var tab: AppTab = .home
    @Published var showLogin = false
    @Published var showLeaveForm = false
    @Published var portalPage: PortalPage?
    @Published var toast: String?
    @Published var showCareers = false
    @Published var jobRef: JobRef?
    @Published var showNotifications = false
    /// Leave Search opens with this name (tap on a leave on Home / a leave notification).
    @Published var leaveQuery: String?

    private var afterLogin: (() -> Void)?
    private var toastTask: Task<Void, Never>?

    init() {
        if API.shared.token != nil, let d = UserDefaults.standard.dictionary(forKey: "ems_user") {
            user = User(J(d))
        }
        API.shared.onUnauthorized = { [weak self] in
            Task { @MainActor in
                self?.clearLogin(message: "Your login has expired. Please log in again.")
            }
        }
    }

    func can(_ p: String) -> Bool { user?.can(p) ?? false }

    func visibleStaffLinks() -> [StaffLink] {
        guard let u = user else { return [] }
        return staffLinks.filter { link in
            guard let p = link.perm else { return true }
            return u.can(p)
        }
    }

    /// Runs `then` now when signed in, otherwise after a successful login.
    func requireLogin(_ then: @escaping () -> Void) {
        if user != nil {
            then()
        } else {
            afterLogin = then
            showLogin = true
        }
    }

    func signedIn(token: String, user: User) {
        API.shared.token = token
        UserDefaults.standard.set(user.dictionary, forKey: "ems_user")
        Notifier.resetVehicles()
        self.user = user
        showLogin = false
        let next = afterLogin
        afterLogin = nil
        if let next = next {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { next() }
        }
        show("Welcome, \(user.firstName)")
    }

    func refreshUser() async {
        guard user != nil else { return }
        if let fresh = try? await API.shared.me() {
            user = fresh
            UserDefaults.standard.set(fresh.dictionary, forKey: "ems_user")
        }
    }

    /// Logout button: tell the server, then forget the login on this phone.
    func logout() {
        Task {
            await API.shared.logout()
            self.clearLogin(message: "You have logged out.")
        }
    }

    func clearLogin(message: String?) {
        API.shared.token = nil
        UserDefaults.standard.removeObject(forKey: "ems_user")
        Notifier.resetVehicles()
        user = nil
        tab = .home
        if let m = message { show(m) }
    }

    func openPortal(_ link: StaffLink) {
        portalPage = PortalPage(title: link.title, path: link.page)
    }

    /// Opens what a notification (or a card) points to.
    func openTarget(_ open: String, link: String = "") {
        if open.hasPrefix("job:") {
            if let id = Int(open.dropFirst(4)) { jobRef = JobRef(id: id) } else { showCareers = true }
        } else if open.hasPrefix("leave:") {
            leaveQuery = String(open.dropFirst(6))
            tab = .leaves
        } else {
            switch open {
            case "careers": showCareers = true
            case "notifications": showNotifications = true
            case "leaves": tab = .leaves
            case "vehicles":
                if can("vehicles_view") { portalPage = PortalPage(title: "All Vehicles", path: "vehicles.php") } else { tab = .vehicles }
            case "link":
                if let url = URL(string: link), link.hasPrefix("http") { UIApplication.shared.open(url) }
            default: tab = .home
            }
        }
    }

    func show(_ message: String) {
        toastTask?.cancel()
        withAnimation(.spring()) { toast = message }
        toastTask = Task {
            try? await Task.sleep(nanoseconds: 2_600_000_000)
            if !Task.isCancelled {
                withAnimation(.easeOut) { self.toast = nil }
            }
        }
    }
}
