import SwiftUI

/// Leave form (login required) - saves to the same leave register as the portal and the Android app.
struct LeaveFormView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var designation = ""
    @State private var department = ""
    @State private var types: [String] = defaultLeaveTypes
    @State private var type = ""
    @State private var from = Date()
    @State private var to = Date()
    @State private var lateComer = false
    @State private var suggestions: [EmployeeSuggestion] = []
    @State private var picked = ""
    @State private var saving = false
    @State private var error: String?
    @State private var savedMessage: String?

    private var days: Int {
        let a = Calendar.current.startOfDay(for: from)
        let b = Calendar.current.startOfDay(for: to)
        return (Calendar.current.dateComponents([.day], from: a, to: b).day ?? 0) + 1
    }

    var body: some View {
        ZStack {
            SceneBackground()
            if let msg = savedMessage {
                success(msg)
            } else {
                ScrollView(showsIndicators: false) {
                    VStack(spacing: 16) {
                        header
                        employeeCard
                        leaveCard
                        if let e = error { ErrorBox(message: e) }
                        GradientButton(title: "Submit leave", icon: "paperplane.fill", loading: saving) {
                            Task { await submit() }
                        }
                    }
                    .padding(16)
                    .padding(.bottom, 30)
                }
                .scrollDismissesKeyboard(.interactively)
            }
        }
        .preferredColorScheme(theme.dark ? .dark : .light)
        .task {
            let list = await API.shared.leaveTypes()
            types = list
            if type.isEmpty { type = list.first ?? "" }
        }
        .task(id: name) {
            // employee name suggestions while typing
            let q = name.trimmingCharacters(in: .whitespaces)
            if q.count < 2 || q == picked {
                suggestions = []
                return
            }
            try? await Task.sleep(nanoseconds: 350_000_000)
            if Task.isCancelled { return }
            suggestions = Array(((try? await API.shared.employeeSuggestions(q)) ?? []).prefix(6))
        }
    }

    private var header: some View {
        HStack(spacing: 12) {
            CircleIconButton(icon: "xmark", tint: theme.p.ink) { dismiss() }
            VStack(alignment: .leading, spacing: 1) {
                Text("Apply leave").font(.system(size: 22, weight: .black)).foregroundColor(theme.p.ink)
                Text("Saved to the leave register").font(.system(size: 12)).foregroundColor(theme.p.muted)
            }
            Spacer()
        }
        .padding(12)
        .glass(26, depth: 10)
    }

    private var employeeCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionTitle(title: "Employee")
            GlassField(placeholder: "Employee name *", text: $name, icon: "person.fill", capitalization: .words)
            if !suggestions.isEmpty {
                VStack(spacing: 0) {
                    ForEach(suggestions) { s in
                        Button(action: { pick(s) }) {
                            HStack(spacing: 10) {
                                Avatar(initials: initialsOf(s.name), size: 34)
                                VStack(alignment: .leading, spacing: 1) {
                                    Text(s.name).font(.system(size: 14, weight: .bold)).foregroundColor(theme.p.ink)
                                    Text([s.designation, s.department].filter { !$0.isEmpty }.joined(separator: " · "))
                                        .font(.system(size: 11)).foregroundColor(theme.p.muted)
                                }
                                Spacer()
                            }
                            .padding(.vertical, 7)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 4)
                .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))
            }
            GlassField(placeholder: "Designation", text: $designation, icon: "briefcase.fill", capitalization: .words)
            GlassField(placeholder: "Department", text: $department, icon: "building.2.fill", capitalization: .words)
        }
        .padding(16)
        .glass(26)
    }

    private var leaveCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            SectionTitle(title: "Leave")
            HStack {
                Image(systemName: "tag.fill").foregroundColor(theme.p.violet).frame(width: 22)
                Text("Leave type").font(.system(size: 14, weight: .semibold)).foregroundColor(theme.p.muted)
                Spacer()
                Picker("Leave type", selection: $type) {
                    ForEach(types, id: \.self) { t in Text(t).tag(t) }
                }
                .pickerStyle(.menu)
                .tint(theme.p.blue)
            }
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))

            HStack {
                Image(systemName: "calendar").foregroundColor(theme.p.violet).frame(width: 22)
                DatePicker("From", selection: $from, displayedComponents: .date)
                    .font(.system(size: 14, weight: .semibold))
            }
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))
            .onChange(of: from) { newValue in
                if to < newValue { to = newValue }
            }

            HStack {
                Image(systemName: "calendar.badge.clock").foregroundColor(theme.p.violet).frame(width: 22)
                DatePicker("To", selection: $to, in: from..., displayedComponents: .date)
                    .font(.system(size: 14, weight: .semibold))
            }
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))

            HStack {
                Pill(text: "\(max(days, 1)) day" + (days == 1 ? "" : "s"), color: theme.p.blue, soft: theme.p.blueSoft, icon: "sum")
                Spacer()
            }

            Toggle(isOn: $lateComer) {
                VStack(alignment: .leading, spacing: 1) {
                    Text("Late comer").font(.system(size: 15, weight: .bold)).foregroundColor(theme.p.ink)
                    Text("Mark if the employee came late").font(.system(size: 12)).foregroundColor(theme.p.muted)
                }
            }
            .tint(theme.p.violet)
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(theme.p.field))
        }
        .padding(16)
        .glass(26)
    }

    private func success(_ msg: String) -> some View {
        VStack(spacing: 16) {
            Spacer()
            Image(systemName: "checkmark").font(.system(size: 40, weight: .black)).foregroundColor(.white)
                .frame(width: 96, height: 96)
                .lit(48, Brand.accent(Color(hex: 0x00B37A)), glow: Color(hex: 0x00B37A))
            Text("Leave saved").font(.system(size: 26, weight: .black)).foregroundColor(theme.p.ink)
            Text(msg).font(.system(size: 14)).foregroundColor(theme.p.muted).multilineTextAlignment(.center)
            GradientButton(title: "Apply another", icon: "plus") { reset() }
                .padding(.top, 10)
            GlassButton(title: "Close", icon: "xmark") { dismiss() }
            Spacer()
        }
        .padding(24)
    }

    private func pick(_ s: EmployeeSuggestion) {
        picked = s.name
        name = s.name
        if !s.designation.isEmpty { designation = s.designation }
        if !s.department.isEmpty { department = s.department }
        suggestions = []
    }

    private func reset() {
        name = ""
        designation = ""
        department = ""
        picked = ""
        lateComer = false
        from = Date()
        to = Date()
        error = nil
        savedMessage = nil
    }

    private func submit() async {
        let n = name.trimmingCharacters(in: .whitespaces)
        if n.isEmpty {
            error = "Employee name is required."
            return
        }
        if type.isEmpty {
            error = "Select a leave type."
            return
        }
        saving = true
        error = nil
        defer { saving = false }
        do {
            let msg = try await API.shared.submitLeave(
                empName: n, designation: designation.trimmingCharacters(in: .whitespaces),
                department: department.trimmingCharacters(in: .whitespaces),
                from: Dates.api.string(from: from), to: Dates.api.string(from: to),
                reason: type, lateComer: lateComer
            )
            withAnimation(.spring()) { savedMessage = "\(n) · \(type) · \(max(days, 1)) day(s)\n\(msg)" }
        } catch {
            self.error = error.localizedDescription
        }
    }
}
