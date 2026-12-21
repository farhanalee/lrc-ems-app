import SwiftUI

struct LeaveSearchView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore

    @State private var query = ""
    @State private var result: LeaveSearchResult?
    @State private var loading = false
    @State private var error: String?

    private var trimmed: String { query.trimmingCharacters(in: .whitespaces) }

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 16) {
                header
                if let e = error {
                    ErrorBox(message: e) { Task { await search(fresh: true) } }
                }
                if loading && result == nil {
                    HStack {
                        Spacer()
                        ProgressView()
                        Spacer()
                    }
                    .padding(30)
                } else if let r = result {
                    results(r)
                } else if error == nil {
                    EmptyStateView(icon: "calendar", title: "Search employee leaves",
                                   text: "Type at least 2 letters of the employee name to see the leave history.")
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 130)
        }
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await search(fresh: true) }
        // opened from a leave card / notification for one employee
        .onAppear { takeQuery() }
        .onChange(of: app.leaveQuery) { _ in takeQuery() }
        .task(id: trimmed) {
            guard trimmed.count >= 2 else {
                result = nil
                return
            }
            try? await Task.sleep(nanoseconds: 500_000_000)
            if Task.isCancelled { return }
            await search(fresh: false)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Leave Search").font(.system(size: 24, weight: .black))
                    Text("Employee leave history").font(.system(size: 13)).opacity(0.9)
                }
                Spacer()
                GlassOrb().frame(width: 44, height: 44)
            }
            .foregroundColor(.white)
            HStack(spacing: 10) {
                Image(systemName: "person.fill").font(.system(size: 16, weight: .bold)).foregroundColor(Color(hex: 0x8B3DFF))
                TextField("Employee name", text: $query)
                    .font(.system(size: 17, weight: .bold))
                    .foregroundColor(Color(hex: 0x0E1236))
                    .textInputAutocapitalization(.words)
                    .autocorrectionDisabled(true)
                    .submitLabel(.search)
                    .onSubmit { Task { await search(fresh: false) } }
                if !query.isEmpty {
                    Button(action: { query = "" }) {
                        Image(systemName: "xmark.circle.fill").foregroundColor(Color(hex: 0x5E6590))
                    }
                }
            }
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color.white))
        }
        .padding(18)
        .lit(30, Brand.night)
        .padding(.top, 10)
    }

    @ViewBuilder
    private func results(_ r: LeaveSearchResult) -> some View {
        if let p = r.profile {
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 12) {
                    EmployeePhotoView(name: p.name, photo: p.photo.isEmpty ? (r.leaves.first { !$0.photo.isEmpty }?.photo ?? "") : p.photo, size: 66)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(p.name).font(.system(size: 18, weight: .black)).foregroundColor(theme.p.ink)
                        Text([p.designation, p.department].filter { !$0.isEmpty }.joined(separator: " · "))
                            .font(.system(size: 13)).foregroundColor(theme.p.muted)
                    }
                    Spacer()
                }
                HStack(spacing: 10) {
                    statBox("\(p.totalLeaves)", "Leaves", theme.p.blue)
                    statBox(p.totalDays.isEmpty ? "0" : p.totalDays, "Days", theme.p.violet)
                }
                if !p.lastLeave.isEmpty {
                    InfoRow(label: "Last leave", value: p.lastLeave, icon: "clock.fill")
                }
                if p.stale {
                    Pill(text: "No leave in the last 4 months", color: theme.p.amber, soft: theme.p.amberSoft, icon: "info.circle.fill")
                }
            }
            .padding(16)
            .glass(26)
        }
        // running / next leave: live countdown (days, hours, minutes, seconds)
        if let live = r.leaves.first(where: { LeaveClock(from: $0.from, to: $0.to).phase == .active })
            ?? r.leaves.filter({ LeaveClock(from: $0.from, to: $0.to).phase == .upcoming })
                .min(by: { LeaveClock(from: $0.from, to: $0.to).remaining < LeaveClock(from: $1.from, to: $1.to).remaining }) {
            LeaveCountdownPanel(from: live.from, to: live.to)
        }
        if r.leaves.isEmpty {
            EmptyStateView(icon: "person.fill.questionmark", title: "No leaves found",
                           text: "No leave entries for \"\(trimmed)\".")
        } else {
            SectionTitle(title: "History", trailing: "\(r.leaves.count)")
                .padding(.top, 4)
            ForEach(r.leaves) { l in
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        Text(l.reason.isEmpty ? "Leave" : l.reason).font(.system(size: 15, weight: .heavy)).foregroundColor(theme.p.ink)
                        Spacer()
                        let phase = LeaveClock(from: l.from, to: l.to).phase
                        if phase == .active || phase == .upcoming {
                            LeaveCountdownPill(from: l.from, to: l.to)
                        } else if !l.days.isEmpty {
                            Pill(text: "\(l.days) day" + (l.days == "1" ? "" : "s"), color: theme.p.blue, soft: theme.p.blueSoft)
                        }
                    }
                    HStack(spacing: 6) {
                        Image(systemName: "calendar").font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.violet)
                        Text(Fmt.range(l.from, l.to)).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.ink2)
                    }
                    if !l.nextSchedule.isEmpty {
                        Text("Next schedule: \(l.nextSchedule)").font(.system(size: 12)).foregroundColor(theme.p.muted)
                    }
                    if l.lateComer {
                        Pill(text: "Late comer", color: theme.p.red, soft: theme.p.redSoft, icon: "exclamationmark.circle.fill")
                    }
                }
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .glass(22, depth: 8)
            }
        }
    }

    private func takeQuery() {
        if let q = app.leaveQuery, !q.isEmpty {
            query = q
            app.leaveQuery = nil
        }
    }

    private func statBox(_ value: String, _ label: String, _ color: Color) -> some View {
        VStack(spacing: 2) {
            Text(value).font(.system(size: 22, weight: .black)).foregroundColor(color)
            Text(label).font(.system(size: 12, weight: .semibold)).foregroundColor(theme.p.muted)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))
    }

    private func search(fresh: Bool) async {
        guard trimmed.count >= 2 else { return }
        loading = true
        defer { loading = false }
        do {
            result = try await API.shared.searchLeaves(trimmed, fresh: fresh)
            error = nil
        } catch {
            self.error = error.localizedDescription
        }
    }
}
