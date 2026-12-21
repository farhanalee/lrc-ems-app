import SwiftUI

/// Job openings from careers.lrcpk.com - open for everyone (no login).
struct CareersView: View {
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""
    @State private var data: JobList?
    @State private var loading = false
    @State private var error: String?

    private var trimmed: String { query.trimmingCharacters(in: .whitespaces) }

    var body: some View {
        NavigationStack {
            ZStack {
                SceneBackground()
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 14) {
                        header
                        if let e = error, data == nil {
                            ErrorBox(message: e) { Task { await load() } }
                        } else if let d = data {
                            if d.jobs.isEmpty {
                                EmptyStateView(icon: "briefcase", title: trimmed.isEmpty ? "No open positions right now" : "No matching jobs",
                                               text: trimmed.isEmpty ? "New openings appear here as soon as HR posts them - you also get a notification."
                                                                     : "Try another word, e.g. TBO, Toll, Karachi.")
                            } else {
                                if trimmed.isEmpty && (!d.heroTitle.isEmpty || !d.heroText.isEmpty) {
                                    VStack(alignment: .leading, spacing: 4) {
                                        if !d.heroTitle.isEmpty { Text(d.heroTitle).font(.system(size: 16, weight: .black)).foregroundColor(theme.p.violet) }
                                        if !d.heroText.isEmpty { Text(d.heroText).font(.system(size: 13)).foregroundColor(theme.p.ink2) }
                                    }
                                    .padding(16)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(theme.p.violetSoft))
                                }
                                ForEach(d.jobs) { j in
                                    NavigationLink(destination: JobDetailView(id: j.id, initial: j)) { JobCard(job: j) }
                                        .buttonStyle(SinkButtonStyle())
                                }
                            }
                        } else {
                            HStack { Spacer(); ProgressView(); Spacer() }.padding(30)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 40)
                }
                .scrollDismissesKeyboard(.interactively)
                .refreshable { await load() }
            }
            .navigationBarHidden(true)
        }
        .preferredColorScheme(theme.dark ? .dark : .light)
        .task(id: trimmed) {
            if data == nil { data = Careers.cached }
            if !trimmed.isEmpty { try? await Task.sleep(nanoseconds: 350_000_000) }
            if Task.isCancelled { return }
            await load()
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button(action: { dismiss() }) {
                    Image(systemName: "chevron.down").font(.system(size: 17, weight: .bold)).foregroundColor(Color(hex: 0x4F5BFF))
                        .frame(width: 42, height: 42).background(Circle().fill(Color.white))
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text("Careers at LRC").font(.system(size: 24, weight: .black))
                    Text(data.map { "\($0.jobs.count) open job\($0.jobs.count == 1 ? "" : "s")" + ($0.seats > 0 ? " · \($0.seats) vacancies" : "") } ?? "Job openings · apply online")
                        .font(.system(size: 13)).opacity(0.9)
                }
                Spacer()
                if loading { ProgressView().tint(.white) }
            }
            .foregroundColor(.white)
            HStack(spacing: 10) {
                Image(systemName: "magnifyingglass").font(.system(size: 16, weight: .bold)).foregroundColor(Color(hex: 0x8B3DFF))
                TextField("Search job, department or city", text: $query)
                    .font(.system(size: 16, weight: .bold)).foregroundColor(Color(hex: 0x0E1236))
                    .autocorrectionDisabled(true)
                if !query.isEmpty {
                    Button(action: { query = "" }) { Image(systemName: "xmark.circle.fill").foregroundColor(Color(hex: 0x5E6590)) }
                }
            }
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color.white))
        }
        .padding(18)
        .lit(30, LinearGradient(colors: [Color(hex: 0xFF7A1A), Color(hex: 0xFF3D8B), Color(hex: 0x8B3DFF)], startPoint: .topLeading, endPoint: .bottomTrailing), glow: Color(hex: 0xFF3D8B))
        .padding(.top, 12)
    }

    private func load() async {
        loading = true
        defer { loading = false }
        do {
            data = try await Careers.jobs(trimmed)
            error = nil
        } catch {
            self.error = error.localizedDescription
        }
    }
}

private struct JobCard: View {
    @EnvironmentObject var theme: ThemeStore
    let job: Job

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                if !job.jobType.isEmpty { Pill(text: job.jobType, color: theme.p.blue, soft: theme.p.blueSoft) }
                Spacer()
                if let d = job.deadlineText {
                    let urgent = (job.daysLeft ?? 99) <= 3
                    Pill(text: d, color: urgent ? theme.p.red : theme.p.amber, soft: urgent ? theme.p.redSoft : theme.p.amberSoft, icon: "timer")
                }
            }
            Text(job.title).font(.system(size: 19, weight: .black)).foregroundColor(theme.p.ink).multilineTextAlignment(.leading).lineLimit(2)
            JobMeta(job: job)
            if !job.description.isEmpty {
                Text(job.description.replacingOccurrences(of: "\n", with: " "))
                    .font(.system(size: 13)).foregroundColor(theme.p.muted).lineLimit(2).multilineTextAlignment(.leading)
            }
            HStack {
                Text("View details & apply").font(.system(size: 14, weight: .heavy))
                Spacer()
                Image(systemName: "arrow.right").font(.system(size: 14, weight: .bold))
            }
            .foregroundColor(theme.p.blue)
            .padding(.horizontal, 14).padding(.vertical, 11)
            .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(theme.p.blueSoft))
        }
        .padding(16)
        .glass(24, depth: 10)
    }
}

private struct JobMeta: View {
    @EnvironmentObject var theme: ThemeStore
    let job: Job

    var body: some View {
        HStack(spacing: 12) {
            if !job.department.isEmpty { item("building.2.fill", job.department) }
            if !job.location.isEmpty { item("mappin.circle.fill", job.location) }
            item("person.2.fill", job.vacancies)
        }
    }

    private func item(_ icon: String, _ t: String) -> some View {
        HStack(spacing: 4) {
            Image(systemName: icon).font(.system(size: 11, weight: .bold)).foregroundColor(theme.p.muted)
            Text(t).font(.system(size: 12.5, weight: .semibold)).foregroundColor(theme.p.ink2).lineLimit(1)
        }
    }
}

struct JobDetailView: View {
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    let id: Int
    var initial: Job? = nil
    /// Opened on its own (from Home or a notification) - shows a close button.
    var standalone = false

    @State private var job: Job?
    @State private var error: String?

    var body: some View {
        ZStack(alignment: .bottom) {
            SceneBackground()
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 14) {
                    header
                    if let e = error, job == nil {
                        ErrorBox(message: e) { Task { await load() } }
                    } else if let j = job {
                        VStack(spacing: 2) {
                            fact("Department", j.department, "building.2.fill")
                            fact("Location", j.location, "mappin.circle.fill")
                            fact("Qualification", j.qualification, "graduationcap.fill")
                            fact("Experience", j.experience, "clock.arrow.circlepath")
                            fact("Last date to apply", j.lastDate.isEmpty ? "Open until filled" : j.lastDate, "calendar")
                            fact("Posted", String(j.createdAt.prefix(10)), "calendar.badge.plus")
                        }
                        .padding(16)
                        .glass(24, depth: 10)
                        if !j.description.isEmpty { block("About the job", j.description) }
                        if !j.requirements.isEmpty { block("Requirements", j.requirements) }
                        Text("Apply online: fill your name, CNIC, mobile and address, and upload your CV (PDF / Word, max 5 MB). You get a reference number after applying.")
                            .font(.system(size: 12)).foregroundColor(theme.p.muted).padding(.horizontal, 6)
                    } else {
                        HStack { Spacer(); ProgressView(); Spacer() }.padding(30)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 120)
            }
            if let j = job {
                HStack(spacing: 10) {
                    if let url = URL(string: j.shareUrl) {
                        ShareLink(item: url, message: Text("Job opening at LRC: \(j.title)" + (j.location.isEmpty ? "" : " · \(j.location)"))) {
                            Label("Share", systemImage: "square.and.arrow.up")
                                .font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.blue)
                                .frame(maxWidth: .infinity).padding(.vertical, 16)
                                .glass(20, depth: 8)
                        }
                        .frame(width: 120)
                    }
                    GradientButton(title: j.open ? "Apply Now" : "Applications closed", icon: "arrow.up.right.square.fill", enabled: j.open) {
                        if let url = URL(string: j.applyUrl) { openURL(url) }
                    }
                }
                .padding(16)
            }
        }
        .navigationBarHidden(true)
        .preferredColorScheme(theme.dark ? .dark : .light)
        .task {
            if job == nil { job = initial ?? Careers.cached?.jobs.first { $0.id == id } }
            await load()
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top) {
                Button(action: { dismiss() }) {
                    Image(systemName: standalone ? "xmark" : "chevron.left").font(.system(size: 16, weight: .bold)).foregroundColor(Color(hex: 0x4F5BFF))
                        .frame(width: 42, height: 42).background(Circle().fill(Color.white))
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(job?.title ?? "Job details").font(.system(size: 22, weight: .black)).lineLimit(3)
                    if let j = job {
                        Text([j.department, j.location].filter { !$0.isEmpty }.joined(separator: " · ")).font(.system(size: 13)).opacity(0.9)
                    }
                }
                Spacer()
            }
            if let j = job {
                HStack(spacing: 8) {
                    if !j.jobType.isEmpty { Pill(text: j.jobType, color: .white, soft: Color.white.opacity(0.22)) }
                    Pill(text: j.vacancies, color: .white, soft: Color.white.opacity(0.22))
                    if let d = j.deadlineText { Pill(text: d, color: .white, soft: Color.white.opacity(0.22), icon: "timer") }
                }
            }
        }
        .foregroundColor(.white)
        .padding(18)
        .lit(30, Brand.hero)
        .padding(.top, 12)
    }

    @ViewBuilder
    private func fact(_ label: String, _ value: String, _ icon: String) -> some View {
        if !value.isEmpty { InfoRow(label: label, value: value, icon: icon) }
    }

    private func block(_ title: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(.system(size: 17, weight: .heavy)).foregroundColor(theme.p.ink)
            Text(body.trimmingCharacters(in: .whitespacesAndNewlines)).font(.system(size: 14)).foregroundColor(theme.p.ink2).lineSpacing(3)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .glass(24, depth: 10)
    }

    private func load() async {
        do {
            job = try await Careers.job(id)
            error = nil
        } catch {
            if job == nil { self.error = error.localizedDescription }
        }
    }
}
