import BackgroundTasks
import Foundation
import UIKit
import UserNotifications

/// Phone notifications for new leaves, new vehicles and messages sent from the portal.
/// Same rules as the Android app: the first check only remembers what exists, later checks notify new items.
@MainActor
final class Notifier {
    static let shared = Notifier()
    nonisolated static let refreshTaskId = "pk.lrc.ems.refresh"

    private var busy = false
    private let store = UserDefaults.standard

    func requestPermission() async {
        let center = UNUserNotificationCenter.current()
        let settings = await center.notificationSettings()
        if settings.authorizationStatus == .notDetermined {
            _ = try? await center.requestAuthorization(options: [.alert, .sound, .badge])
        }
    }

    func check() async {
        if busy { return }
        busy = true
        defer { busy = false }
        let inbox = InboxStore.shared
        var items: [InboxItem] = []
        let now = Date()
        // job openings are checked even if the EMS feed fails
        defer { inbox.add(items) }
        await checkJobs(now: now, into: &items)
        guard let feed = try? await API.shared.notifyFeed() else { return }
        for l in feed.leaves { EmployeePhotos.shared.remember(l.name, l.photo) }
        func leaveItem(_ l: FeedLeave, _ t: Date, read: Bool) -> InboxItem {
            InboxItem(id: "leave:" + l.key, type: "leave", title: "\(l.name) is going on leave",
                      body: [l.designation, Fmt.range(l.from, l.to), l.reason].filter { !$0.isEmpty }.joined(separator: " · "),
                      time: t, open: "leave:" + l.name, photo: l.photo, name: l.name, read: read)
        }

        // ---- leaves ----
        let keys = feed.leaves.map { $0.key }.filter { !$0.isEmpty }
        if let seen = store.stringArray(forKey: "n_leave_keys") {
            if !keys.isEmpty {
                let fresh = feed.leaves.filter { !$0.key.isEmpty && !seen.contains($0.key) }
                for (i, l) in fresh.enumerated() { items.append(leaveItem(l, now.addingTimeInterval(-Double(i)), read: false)) }
                if fresh.count == 1, let l = fresh.first {
                    let parts = [l.designation, Fmt.range(l.from, l.to), l.reason].filter { !$0.isEmpty }
                    post(id: "leave-" + l.key, title: "New leave: \(l.name)", body: parts.joined(separator: " · "), open: "leave:" + l.name)
                } else if fresh.count > 1 {
                    post(id: "leaves-\(Date().timeIntervalSince1970)", title: "\(fresh.count) new leave entries",
                         body: fresh.map { $0.name }.joined(separator: ", "), open: "leaves")
                }
                var merged = keys
                for k in seen where !keys.contains(k) { merged.append(k) }
                store.set(Array(merged.prefix(60)), forKey: "n_leave_keys")
            }
        } else {
            store.set(keys, forKey: "n_leave_keys")
            // first start: fill the list with the current leaves (already read)
            for (i, l) in feed.leaves.filter({ !$0.key.isEmpty }).prefix(10).enumerated() {
                items.append(leaveItem(l, now.addingTimeInterval(-Double(i + 1) * 60), read: true))
            }
        }

        // ---- vehicles (only users who may see them) ----
        if let vehicles = feed.vehicles {
            let maxId = vehicles.map { $0.id }.max() ?? 0
            let last = (store.object(forKey: "n_vehicle_last") as? Int) ?? -1
            if last >= 0 {
                let fresh = vehicles.filter { $0.id > last }.sorted { $0.id < $1.id }
                for (i, v) in fresh.enumerated() {
                    items.append(InboxItem(id: "vehicle:\(v.id)", type: "vehicle", title: "New vehicle added: \(v.vehicleNo)",
                                           body: v.statusText.isEmpty ? "Tap to see the vehicle list" : v.statusText,
                                           time: now.addingTimeInterval(Double(i)), open: "vehicles", name: v.vehicleNo))
                }
                if fresh.count == 1, let v = fresh.first {
                    post(id: "vehicle-\(v.id)", title: "New vehicle added: \(v.vehicleNo)",
                         body: v.statusText.isEmpty ? "Tap to see the vehicle list" : v.statusText, open: "vehicles")
                } else if fresh.count > 1 {
                    post(id: "vehicles-\(maxId)", title: "\(fresh.count) new vehicles added",
                         body: fresh.map { $0.vehicleNo }.joined(separator: ", "), open: "vehicles")
                }
            }
            if maxId > last { store.set(maxId, forKey: "n_vehicle_last") }
        }

        // ---- messages written in the portal (App Notifications page) ----
        let maxMsg = feed.messages.map { $0.id }.max() ?? 0
        let lastMsg = (store.object(forKey: "n_msg_last") as? Int) ?? -1
        if lastMsg >= 0 {
            for m in feed.messages.filter({ $0.id > lastMsg }).sorted(by: { $0.id < $1.id }) {
                items.append(InboxItem(id: "msg:\(m.id)", type: "message", title: m.title, body: m.body, time: now,
                                       open: m.open.isEmpty ? "home" : m.open, link: m.open == "link" ? m.link : ""))
                post(id: "msg-\(m.id)", title: m.title, body: m.body, open: m.open.isEmpty ? "home" : m.open,
                     link: m.open == "link" ? m.link : "")
            }
        }
        if lastMsg < 0 || maxMsg > lastMsg { store.set(max(maxMsg, 0), forKey: "n_msg_last") }
    }

    /// New job openings on careers.lrcpk.com (everyone).
    private func checkJobs(now: Date, into items: inout [InboxItem]) async {
        guard let jobs = try? await Careers.jobs().jobs else { return }
        let maxJob = jobs.map { $0.id }.max() ?? 0
        let last = (store.object(forKey: "n_job_last") as? Int) ?? -1
        func line(_ j: Job) -> String {
            let parts = [j.department, j.location, j.lastDate.isEmpty ? "" : "Apply by \(j.lastDate)"].filter { !$0.isEmpty }
            return parts.isEmpty ? "Tap to see details and apply" : parts.joined(separator: " · ")
        }
        func item(_ j: Job, _ t: Date, _ read: Bool) -> InboxItem {
            InboxItem(id: "job:\(j.id)", type: "job", title: "New job opening: \(j.title)", body: line(j), time: t, open: "job:\(j.id)", name: j.title, read: read)
        }
        if last < 0 {
            for (i, j) in jobs.prefix(5).enumerated() { items.append(item(j, now.addingTimeInterval(-Double(i + 20) * 60), true)) }
        } else {
            let fresh = jobs.filter { $0.id > last }.sorted { $0.id < $1.id }
            for (i, j) in fresh.enumerated() { items.append(item(j, now.addingTimeInterval(Double(i)), false)) }
            if fresh.count == 1, let j = fresh.first {
                post(id: "job-\(j.id)", title: "New job opening: \(j.title)", body: line(j), open: "job:\(j.id)")
            } else if fresh.count > 1 {
                post(id: "jobs-\(maxJob)", title: "\(fresh.count) new job openings", body: fresh.map { $0.title }.joined(separator: ", "), open: "careers")
            }
        }
        if last < 0 || maxJob > last { store.set(max(maxJob, 0), forKey: "n_job_last") }
    }

    private func post(id: String, title: String, body: String, open: String, link: String = "") {
        // app is open: the in-app pop-up (Facebook style) shows it instead
        if InboxStore.shared.appActive && UIApplication.shared.applicationState == .active { return }
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default
        content.userInfo = ["open": open, "link": link]
        let request = UNNotificationRequest(identifier: id, content: content, trigger: nil)
        UNUserNotificationCenter.current().add(request) { _ in }
    }

    /// Forget the vehicle cursor on login / logout so a different user does not get old items.
    static func resetVehicles() {
        UserDefaults.standard.removeObject(forKey: "n_vehicle_last")
    }

    /// Ask iOS to wake the app in the background (iOS decides when - often every 15 min to a few hours).
    nonisolated static func scheduleRefresh() {
        let req = BGAppRefreshTaskRequest(identifier: refreshTaskId)
        req.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
        try? BGTaskScheduler.shared.submit(req)
    }
}

/// Shows notifications while the app is open, and handles taps.
final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification,
                                withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse,
                                withCompletionHandler completionHandler: @escaping () -> Void) {
        let info = response.notification.request.content.userInfo
        let open = (info["open"] as? String) ?? "home"
        let link = (info["link"] as? String) ?? ""
        DispatchQueue.main.async {
            if !link.isEmpty, let url = URL(string: link), link.hasPrefix("http") {
                UIApplication.shared.open(url)
            } else {
                NotificationCenter.default.post(name: .emsOpen, object: nil, userInfo: ["open": open])
            }
        }
        completionHandler()
    }
}
