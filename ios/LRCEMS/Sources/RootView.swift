import SwiftUI

extension Notification.Name {
    /// A notification was tapped: userInfo["open"] = home | leaves | vehicles
    static let emsOpen = Notification.Name("ems.open")
}

struct RootView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.scenePhase) private var scenePhase
    @State private var quickOpen = false
    @State private var active = true

    var body: some View {
        ZStack(alignment: .bottom) {
            SceneBackground()

            Group {
                switch app.tab {
                case .home: HomeView()
                case .vehicles: VehicleSearchView()
                case .leaves: LeaveSearchView()
                case .profile: ProfileView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            if quickOpen {
                Color.black.opacity(0.35)
                    .ignoresSafeArea()
                    .onTapGesture { withAnimation { quickOpen = false } }
                    .transition(.opacity)
            }

            VStack(spacing: 0) {
                if quickOpen && app.user != nil {
                    QuickPanel(quickOpen: $quickOpen)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
                BottomBar(quickOpen: $quickOpen)
            }

            if let t = app.toast {
                VStack {
                    ToastView(text: t).padding(.top, 8)
                    Spacer()
                }
                .transition(.move(edge: .top).combined(with: .opacity))
                .allowsHitTesting(false)
            }
        }
        .preferredColorScheme(theme.dark ? .dark : .light)
        .onChange(of: app.user) { _ in quickOpen = false }
        .onChange(of: app.tab) { _ in quickOpen = false }
        .fullScreenCover(isPresented: $app.showLogin) {
            LoginView().environmentObject(app).environmentObject(theme)
        }
        .fullScreenCover(isPresented: $app.showLeaveForm) {
            LeaveFormView().environmentObject(app).environmentObject(theme)
        }
        .sheet(item: $app.portalPage) { page in
            PortalView(page: page).ignoresSafeArea()
        }
        .onReceive(NotificationCenter.default.publisher(for: .emsOpen)) { note in
            let open = (note.userInfo?["open"] as? String) ?? "home"
            switch open {
            case "vehicles":
                if app.can("vehicles_view") {
                    app.portalPage = PortalPage(title: "All Vehicles", path: "vehicles.php")
                } else {
                    app.tab = .vehicles
                }
            default:
                app.tab = .home
            }
        }
        .onChange(of: scenePhase) { phase in
            active = phase == .active
            if phase == .background { Notifier.scheduleRefresh() }
        }
        // new leaves / vehicles / portal messages: check every 20 s while the app is open
        .task {
            await Notifier.shared.requestPermission()
            await app.refreshUser()
            while !Task.isCancelled {
                if active { await Notifier.shared.check() }
                try? await Task.sleep(nanoseconds: 20_000_000_000)
            }
        }
    }
}
