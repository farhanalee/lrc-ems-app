import SwiftUI

@main
struct LRCEMSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var delegate
    @StateObject private var app = AppState()
    @StateObject private var theme = ThemeStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(app)
                .environmentObject(theme)
        }
        // iOS wakes the app now and then in the background to check for new leaves / vehicles / messages
        .backgroundTask(.appRefresh(Notifier.refreshTaskId)) {
            Notifier.scheduleRefresh()
            await Notifier.shared.check()
        }
    }
}
