import SwiftUI

struct HomeView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore

    @State private var banners: [Banner] = []
    @State private var interval = 4
    @State private var leaves: [RecentLeave] = []
    @State private var leavesTime = ""
    @State private var leavesError: String?
    @State private var info: HomeInfo?
    @State private var jobs: JobList?

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 18) {
                HomeTopBar()
                greeting
                BannerSlider(banners: banners, interval: interval)
                if let stats = info?.stats {
                    StatsRow(stats: stats, activeStaff: info?.activeStaff)
                }
                QuickActions()
                // only when there is at least one open job (closed / past last date hidden)
                if let j = jobs, !j.jobs.isEmpty { HiringStrip(list: j) }
                latestLeaves
                Text("© LRC (Private) Ltd. · Developed by Farhan Ali Mangi")
                    .font(.system(size: 11)).foregroundColor(theme.p.muted)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 6)
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 130)
        }
        .refreshable { await loadAll(bannersToo: true) }
        .task {
            await loadBanners()
            await loadJobs()
        }
        // latest leaves + numbers refresh every 2 seconds while Home is open; banners every 30 seconds
        .task(id: app.user?.username ?? "-") {
            var tick = 0
            while !Task.isCancelled {
                await loadAll(bannersToo: tick > 0 && tick % 15 == 0)
                tick += 1
                try? await Task.sleep(nanoseconds: 2_000_000_000)
            }
        }
    }

    private var greeting: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(Dates.longDay.string(from: Date()).uppercased())
                .font(.system(size: 10.5, weight: .heavy)).kerning(1).foregroundColor(theme.p.muted)
            if let u = app.user {
                Text("\(Dates.greeting()), \(u.firstName)")
                    .font(.system(size: 32, weight: .black)).kerning(-1.2).foregroundColor(theme.p.ink)
                    .lineLimit(2).minimumScaleFactor(0.7)
                Pill(text: u.role + (u.superAdmin ? " · Full access" : ""), color: theme.p.violet, soft: theme.p.violetSoft, icon: "checkmark.shield.fill")
                    .padding(.top, 4)
            } else {
                Text("Assalam-o-Alaikum")
                    .font(.system(size: 32, weight: .black)).kerning(-1.2).foregroundColor(theme.p.ink)
                Text("Check vehicle status and employee leaves.")
                    .font(.system(size: 14)).foregroundColor(theme.p.muted)
            }
        }
        .padding(.horizontal, 6)
        .padding(.top, 4)
    }

    private var latestLeaves: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Text("Latest leaves").font(.system(size: 20, weight: .heavy)).foregroundColor(theme.p.ink)
                Pill(text: "LIVE", color: theme.p.red, soft: theme.p.redSoft, icon: "dot.radiowaves.left.and.right")
                Spacer()
            }
            Text(leavesTime.isEmpty ? "Recent 5 entries" : "Recent 5 entries · updated \(leavesTime)")
                .font(.system(size: 12)).foregroundColor(theme.p.muted)
            if let e = leavesError, leaves.isEmpty {
                ErrorBox(message: e) { Task { await loadAll(bannersToo: false) } }
            } else if leaves.isEmpty {
                HStack {
                    Spacer()
                    ProgressView()
                    Spacer()
                }
                .padding(20)
            } else {
                ForEach(Array(leaves.prefix(5).enumerated()), id: \.element.id) { i, l in
                    Button(action: { app.openTarget("leave:" + l.name) }) { LeaveRow(leave: l, highlight: i == 0) }
                        .buttonStyle(.plain)
                }
            }
        }
        .padding(16)
        .glass(26)
    }

    private func loadJobs() async {
        if jobs == nil { jobs = Careers.cached }
        if let j = try? await Careers.jobs(), j != jobs { jobs = j }
    }

    private func loadBanners() async {
        if let result = try? await API.shared.banners("home") {
            interval = result.0
            if result.1 != banners { banners = result.1 }
        }
    }

    private func loadAll(bannersToo: Bool) async {
        if bannersToo {
            await loadBanners()
            await loadJobs()
        }
        do {
            let l = try await API.shared.recentLeaves(limit: 20)
            if l != leaves { withAnimation(.easeInOut) { leaves = l } }
            leavesError = nil
            leavesTime = Dates.clock.string(from: Date())
        } catch {
            leavesError = error.localizedDescription
        }
        if app.user != nil {
            if let h = try? await API.shared.home(), h != info { info = h }
        } else {
            info = nil
        }
    }
}

private struct HomeTopBar: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore

    var body: some View {
        HStack(spacing: 10) {
            Image("Logo").resizable().scaledToFit()
                .padding(4)
                .frame(width: 46, height: 46)
                .glass(16, depth: 6)
            VStack(alignment: .leading, spacing: 1) {
                Text("LRC EMS").font(.system(size: 19, weight: .heavy)).foregroundColor(theme.p.ink)
                Text("LINK ROAD COMPANY").font(.system(size: 9.5, weight: .bold)).kerning(1.4).foregroundColor(theme.p.muted)
            }
            Spacer()
            // notifications bell with unread badge (like Facebook)
            NotificationBell { app.showNotifications = true }
            // light / dark mode switch
            CircleIconButton(icon: theme.dark ? "sun.max.fill" : "moon.fill",
                             tint: theme.dark ? Color(hex: 0xFFC233) : Color(hex: 0x8B3DFF)) {
                withAnimation(.easeInOut(duration: 0.4)) { theme.dark.toggle() }
            }
            if let u = app.user {
                Button(action: { app.tab = .profile }) { Avatar(initials: u.initials) }
                    .buttonStyle(SinkButtonStyle())
            }
        }
        .padding(10)
        .glass(30, depth: 12)
        .padding(.top, 6)
    }
}

private struct StatsRow: View {
    @EnvironmentObject var theme: ThemeStore
    let stats: VehicleStats
    let activeStaff: Int?

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                stat("Vehicles", stats.total, "car.fill", theme.p.blue)
                stat("Exempted", stats.exempted, "checkmark.seal.fill", theme.p.green)
                stat("50% off", stats.discounted, "percent", theme.p.amber)
                stat("Pending", stats.pending, "clock.fill", theme.p.violet)
                if let a = activeStaff { stat("Active staff", a, "person.3.fill", theme.p.red) }
            }
            .padding(.vertical, 8)
            .padding(.horizontal, 2)
        }
    }

    private func stat(_ label: String, _ value: Int, _ icon: String, _ color: Color) -> some View {
        HStack(spacing: 10) {
            Image(systemName: icon).font(.system(size: 15, weight: .bold)).foregroundColor(color)
            VStack(alignment: .leading, spacing: 0) {
                Text("\(value)").font(.system(size: 18, weight: .black)).foregroundColor(theme.p.ink)
                Text(label).font(.system(size: 11, weight: .semibold)).foregroundColor(theme.p.muted)
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 10)
        .glass(20, depth: 8)
    }
}

private struct QuickActions: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            SectionTitle(title: app.user == nil ? "Quick actions" : "Your sections")
            HStack(spacing: 12) {
                HeroAction(title: "Vehicle Search", icon: "magnifyingglass", gradient: Brand.hero) { app.tab = .vehicles }
                HeroAction(title: "Leave Search", icon: "calendar", gradient: Brand.night) { app.tab = .leaves }
            }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 12), count: 3), spacing: 12) {
                Tile(title: "Leave Form", icon: "calendar.badge.plus", color: Color(hex: 0x00B37A), locked: app.user == nil) {
                    app.requireLogin { app.showLeaveForm = true }
                }
                Tile(title: "Careers", icon: "briefcase.fill", color: Color(hex: 0xFF7A1A), locked: false) {
                    app.showCareers = true
                }
                ForEach(app.visibleStaffLinks()) { link in
                    Tile(title: link.title, icon: link.icon, color: link.color, locked: false) { app.openPortal(link) }
                }
            }
        }
    }
}

private struct HeroAction: View {
    let title: String
    let icon: String
    let gradient: LinearGradient
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading) {
                HStack {
                    Image(systemName: icon).font(.system(size: 21, weight: .bold))
                        .frame(width: 46, height: 46)
                        .background(RoundedRectangle(cornerRadius: 16).fill(Color.white.opacity(0.22)))
                        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color.white.opacity(0.5), lineWidth: 1))
                    Spacer()
                    GlassOrb().frame(width: 30, height: 30)
                }
                Spacer()
                HStack {
                    Text(title).font(.system(size: 17, weight: .black)).multilineTextAlignment(.leading)
                    Spacer()
                    Image(systemName: "arrow.right").font(.system(size: 16, weight: .bold))
                }
            }
            .foregroundColor(.white)
            .padding(15)
            .frame(maxWidth: .infinity)
            .frame(height: 128)
            .lit(28, gradient)
        }
        .buttonStyle(SinkButtonStyle())
    }
}

private struct Tile: View {
    @EnvironmentObject var theme: ThemeStore
    let title: String
    let icon: String
    let color: Color
    let locked: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 9) {
                Image(systemName: icon).font(.system(size: 21, weight: .bold)).foregroundColor(.white)
                    .frame(width: 50, height: 50)
                    .lit(18, Brand.accent(color), glow: color)
                Text(title).font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.ink)
                    .lineLimit(2).multilineTextAlignment(.center).minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14).padding(.horizontal, 4)
            .glass(22, depth: 10)
            .overlay(alignment: .topTrailing) {
                if locked {
                    Image(systemName: "lock.fill").font(.system(size: 10, weight: .bold)).foregroundColor(.white)
                        .frame(width: 22, height: 22).background(Circle().fill(Color(hex: 0x262B6B)))
                        .padding(6)
                }
            }
        }
        .buttonStyle(SinkButtonStyle())
    }
}

struct LeaveRow: View {
    @EnvironmentObject var theme: ThemeStore
    let leave: RecentLeave
    var highlight = false

    var body: some View {
        let clock = LeaveClock(from: leave.from, to: leave.to)
        HStack(spacing: 12) {
            EmployeePhotoView(name: leave.name, photo: leave.photo, size: 46,
                              onLeave: clock.phase == .active || (clock.phase == .unknown && leave.state == "on_leave"))
            VStack(alignment: .leading, spacing: 2) {
                Text(leave.name).font(.system(size: 15, weight: .heavy)).foregroundColor(theme.p.ink).lineLimit(1)
                Text([leave.reason, Fmt.range(leave.from, leave.to)].filter { !$0.isEmpty }.joined(separator: " · "))
                    .font(.system(size: 12)).foregroundColor(theme.p.muted).lineLimit(1)
            }
            Spacer(minLength: 6)
            LeaveCountdownPill(from: leave.from, to: leave.to, state: leave.state, days: leave.days)
        }
        .contentShape(Rectangle())
        .padding(10)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(highlight ? theme.p.violetSoft.opacity(0.6) : Color.clear)
        )
    }
}

/// Banner slider: changes from the portal (App Banners), smooth slide, auto-advance.
struct BannerSlider: View {
    @EnvironmentObject var theme: ThemeStore
    let banners: [Banner]
    let interval: Int
    @State private var index = 0
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(spacing: 8) {
            TabView(selection: $index) {
                if banners.isEmpty {
                    DefaultSlide().tag(0)
                } else {
                    ForEach(Array(banners.enumerated()), id: \.element.id) { i, b in
                        BannerCard(banner: b)
                            .tag(i)
                            .onTapGesture {
                                if let url = URL(string: b.link), b.link.hasPrefix("http") { openURL(url) }
                            }
                    }
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .frame(height: 188)

            if banners.count > 1 {
                HStack(spacing: 7) {
                    ForEach(0..<banners.count, id: \.self) { i in
                        Capsule()
                            .fill(i == index ? theme.p.blue : theme.p.muted.opacity(0.35))
                            .frame(width: i == index ? 24 : 8, height: 8)
                    }
                }
                .animation(.spring(), value: index)
            }
        }
        .task(id: banners.count) {
            if index >= max(banners.count, 1) { index = 0 }
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: UInt64(max(interval, 3)) * 1_000_000_000)
                if Task.isCancelled { break }
                if banners.count > 1 {
                    withAnimation(.easeInOut(duration: 0.9)) { index = (index + 1) % banners.count }
                }
            }
        }
    }
}

private struct BannerCard: View {
    let banner: Banner

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            AsyncImage(url: URL(string: banner.image)) { phase in
                if let img = phase.image {
                    img.resizable().scaledToFill()
                } else if phase.error != nil {
                    Brand.hero
                } else {
                    ZStack {
                        Brand.hero
                        ProgressView().tint(.white)
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()

            if !banner.title.isEmpty || !banner.subtitle.isEmpty {
                LinearGradient(colors: [Color.black.opacity(0), Color.black.opacity(0.6)], startPoint: .center, endPoint: .bottom)
                VStack(alignment: .leading, spacing: 2) {
                    if !banner.title.isEmpty {
                        Text(banner.title).font(.system(size: 18, weight: .black)).foregroundColor(.white)
                    }
                    if !banner.subtitle.isEmpty {
                        Text(banner.subtitle).font(.system(size: 13)).foregroundColor(.white.opacity(0.9))
                    }
                }
                .padding(16)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 28, style: .continuous).strokeBorder(Color.white.opacity(0.45), lineWidth: 1))
        .padding(.horizontal, 2)
        .padding(.vertical, 6)
    }
}

private struct DefaultSlide: View {
    var body: some View {
        HStack(spacing: 16) {
            Image("Logo").resizable().scaledToFit()
                .padding(8)
                .frame(width: 70, height: 70)
                .background(RoundedRectangle(cornerRadius: 22).fill(Color.white))
            VStack(alignment: .leading, spacing: 4) {
                Text("LRC (Private) Ltd.").font(.system(size: 20, weight: .black))
                Text("Employee & Vehicle Management").font(.system(size: 13))
                Pill(text: "Link Road Company", color: Color(hex: 0x0E6B4C), soft: Color(hex: 0x7EE0B4))
                    .padding(.top, 4)
            }
            .foregroundColor(.white)
            Spacer()
        }
        .padding(20)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .overlay(alignment: .topTrailing) {
            GlassOrb().frame(width: 54, height: 54).padding(10)
        }
        .lit(28, Brand.hero)
        .padding(.horizontal, 2)
        .padding(.vertical, 6)
    }
}


/// "We're hiring!" strip with the newest job openings.
private struct HiringStrip: View {
    @EnvironmentObject var app: AppState
    let list: JobList

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 10) {
                Image(systemName: "briefcase.fill").font(.system(size: 19, weight: .bold))
                    .frame(width: 40, height: 40).background(RoundedRectangle(cornerRadius: 14).fill(Color.white.opacity(0.22)))
                VStack(alignment: .leading, spacing: 1) {
                    Text("We're hiring!").font(.system(size: 17, weight: .black))
                    Text("\(list.jobs.count) open job\(list.jobs.count == 1 ? "" : "s")" + (list.seats > 0 ? " · \(list.seats) vacancies" : ""))
                        .font(.system(size: 12, weight: .semibold)).opacity(0.92)
                }
                Spacer()
                Button("See all") { app.showCareers = true }.font(.system(size: 13, weight: .heavy))
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(list.jobs.prefix(8)) { j in
                        Button(action: { app.jobRef = JobRef(id: j.id) }) {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(j.title).font(.system(size: 14, weight: .heavy)).lineLimit(2).multilineTextAlignment(.leading)
                                if !j.location.isEmpty {
                                    Label(j.location, systemImage: "mappin").font(.system(size: 11)).opacity(0.9).lineLimit(1)
                                }
                                Text(j.deadlineText.map { $0 == "Closed" ? $0 : $0 + " to apply" } ?? j.jobType)
                                    .font(.system(size: 11, weight: .bold)).lineLimit(1)
                            }
                            .frame(width: 160, alignment: .leading)
                            .padding(12)
                            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(0.18)))
                            .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Color.white.opacity(0.35), lineWidth: 1))
                        }
                        .buttonStyle(SinkButtonStyle())
                    }
                }
            }
        }
        .foregroundColor(.white)
        .padding(16)
        .lit(28, LinearGradient(colors: [Color(hex: 0xFF7A1A), Color(hex: 0xFF3D8B), Color(hex: 0x8B3DFF)], startPoint: .topLeading, endPoint: .bottomTrailing), glow: Color(hex: 0xFF3D8B))
    }
}
