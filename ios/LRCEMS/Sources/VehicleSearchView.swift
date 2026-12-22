import SwiftUI

struct ViewerItem: Identifiable {
    let url: String
    let title: String
    var id: String { url }
}

struct VehicleSearchView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore

    @State private var query = ""
    @State private var result: VehicleSearchResult?
    @State private var loading = false
    @State private var error: String?
    @State private var viewer: ViewerItem?
    @State private var recent: [String] = RecentPlates.load()
    @State private var filter = "all"
    @State private var expanded: Int?

    private var key: String { query.filter { $0.isLetter || $0.isNumber } }

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 16) {
                header
                if let e = error {
                    ErrorBox(message: e) { Task { await search() } }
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
                    HowItWorks()
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 130)
        }
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await search() }
        .task(id: key) {
            // search while typing (short pause first)
            filter = "all"
            expanded = nil
            guard key.count >= 2 else {
                result = nil
                return
            }
            try? await Task.sleep(nanoseconds: 450_000_000)
            if Task.isCancelled { return }
            await search()
        }
        .fullScreenCover(item: $viewer) { item in
            ImageViewer(url: item.url, title: item.title)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Vehicle Search").font(.system(size: 24, weight: .black))
                    Text("Exempted / 50% discounted status").font(.system(size: 13)).opacity(0.9)
                }
                Spacer()
                GlassOrb().frame(width: 44, height: 44)
            }
            .foregroundColor(.white)
            HStack(spacing: 10) {
                Image(systemName: "magnifyingglass").font(.system(size: 17, weight: .bold)).foregroundColor(Color(hex: 0x8B3DFF))
                TextField("Vehicle number", text: $query)
                    .font(.system(size: 20, weight: .black, design: .monospaced))
                    .foregroundColor(Color(hex: 0x0E1236))
                    .textInputAutocapitalization(.characters)
                    .autocorrectionDisabled(true)
                    .submitLabel(.search)
                    .onSubmit { Task { await search() } }
                if !query.isEmpty {
                    Button(action: { query = "" }) {
                        Image(systemName: "xmark.circle.fill").foregroundColor(Color(hex: 0x5E6590))
                    }
                }
            }
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color.white))
            if !recent.isEmpty && key.count < 2 {
                HStack {
                    Label("Recent", systemImage: "clock.arrow.circlepath").font(.system(size: 12, weight: .bold))
                    Spacer()
                    Button("Clear") { RecentPlates.clear(); recent = [] }.font(.system(size: 12, weight: .heavy))
                }
                .foregroundColor(.white)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(recent, id: \.self) { p in
                            Button(action: { query = p }) {
                                Text(p).font(.system(size: 13, weight: .heavy, design: .monospaced)).foregroundColor(.white)
                                    .padding(.horizontal, 12).padding(.vertical, 7)
                                    .background(Capsule().fill(Color.white.opacity(0.22)))
                            }
                        }
                    }
                }
            }
            HStack(spacing: 10) {
                legend(Color(hex: 0x7EE0B4), "Exempted")
                legend(Color(hex: 0xFFCF70), "50%")
                legend(Color(hex: 0xB9A6FF), "Pending")
                legend(Color(hex: 0x9EC2FF), "Pass")
            }
        }
        .padding(18)
        .lit(30, Brand.hero)
        .padding(.top, 10)
    }

    private func legend(_ c: Color, _ t: String) -> some View {
        HStack(spacing: 5) {
            Circle().fill(c).frame(width: 9, height: 9)
            Text(t).font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.85))
        }
    }

    private func norm(_ s: String) -> String { s.uppercased().filter { $0.isLetter || $0.isNumber } }

    @ViewBuilder
    private func results(_ r: VehicleSearchResult) -> some View {
        let total = r.vehicles.count + r.passes.count
        let exactV = r.vehicles.first { norm($0.vehicleNo) == norm(key) }
        let exactP = r.passes.first { norm($0.vehicleNo) == norm(key) }
        let v0: Vehicle? = exactV ?? (total == 1 ? r.vehicles.first : nil)
        let p0: ResidentPass? = v0 == nil ? (exactP ?? (total == 1 ? r.passes.first : nil)) : nil

        if total == 0 {
            Verdict(plate: query, color: theme.p.red, soft: theme.p.redSoft, icon: "nosign", title: "NOT IN LIST",
                    note: "No exemption, 50% or resident pass for this number - normal toll / challan applies.")
        } else {
            // big answer first: exact match (or the only result)
            if let v = v0 {
                let st = vehicleStatusStyle(v.status, v.statusText, theme.p)
                Verdict(plate: v.vehicleNo, color: st.color, soft: st.soft, icon: st.icon, title: st.text.uppercased(),
                        note: statusNote(v.status) + (exactP != nil ? " · also has a resident pass" : ""))
            } else if let p = p0 {
                Verdict(plate: p.vehicleNo, color: theme.p.blue, soft: theme.p.blueSoft, icon: "checkmark.shield.fill", title: "RESIDENT PASS",
                        note: "Valid local resident pass" + (p.holderName.isEmpty ? "" : " · \(p.holderName)"))
            }
            Text(v0 != nil || p0 != nil ? "All matches (\(total))" : "\(total) match\(total == 1 ? "" : "es") for \"\(query.uppercased())\"")
                .font(.system(size: 17, weight: .heavy)).foregroundColor(theme.p.ink).padding(.top, 4)
            if total > 1 { filterChips(r, total: total) }

            let vehicles: [Vehicle] = filter == "pass" ? [] : (filter == "all" ? r.vehicles : r.vehicles.filter { $0.status == filter })
            ForEach(vehicles) { v in
                let open = total == 1 || expanded == v.id || (expanded == nil && v.id == v0?.id)
                if open {
                    VehicleCard(vehicle: v, onClose: total > 1 ? { withAnimation { expanded = -1 } } : nil) { url in
                        viewer = ViewerItem(url: url, title: v.vehicleNo)
                    }
                } else {
                    CompactRow(vehicle: v) { withAnimation(.spring()) { expanded = v.id } }
                }
            }
            if !r.passes.isEmpty && (filter == "all" || filter == "pass") {
                SectionTitle(title: "Resident passes", trailing: "\(r.passes.count)")
                    .padding(.top, 6)
                ForEach(r.passes) { p in
                    HStack(spacing: 12) {
                        Image(systemName: "qrcode").font(.system(size: 20, weight: .bold)).foregroundColor(.white)
                            .frame(width: 46, height: 46).lit(16, Brand.accent(Color(hex: 0x8B3DFF)))
                        VStack(alignment: .leading, spacing: 3) {
                            PlateChip(number: p.vehicleNo)
                            Text([p.holderName, p.issueDate.isEmpty ? "" : "Issued \(p.issueDate)"].filter { !$0.isEmpty }.joined(separator: " · "))
                                .font(.system(size: 12)).foregroundColor(theme.p.muted)
                        }
                        Spacer()
                        Pill(text: "Valid pass", color: theme.p.green, soft: theme.p.greenSoft, icon: "checkmark.shield.fill")
                    }
                    .padding(12)
                    .glass(22, depth: 8)
                }
            }
        }
    }

    private func statusNote(_ status: String) -> String {
        switch status {
        case "exempted": return "No toll / challan for this vehicle"
        case "discounted": return "Only 50% challan applies"
        case "pending": return pendingVehicleNote
        default: return "No concession selected"
        }
    }

    private func filterChips(_ r: VehicleSearchResult, total: Int) -> some View {
        let all: [(String, String, Int)] = [
            ("all", "All", total),
            ("exempted", "Exempted", r.vehicles.filter { $0.status == "exempted" }.count),
            ("discounted", "50%", r.vehicles.filter { $0.status == "discounted" }.count),
            ("pending", "Pending", r.vehicles.filter { $0.status == "pending" }.count),
            ("pass", "Pass", r.passes.count),
        ]
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(all.filter { $0.0 == "all" || $0.2 > 0 }, id: \.0) { c in
                    let sel = filter == c.0
                    Button(action: { withAnimation { filter = c.0; expanded = nil } }) {
                        Text("\(c.1) · \(c.2)").font(.system(size: 13, weight: .heavy))
                            .foregroundColor(sel ? .white : theme.p.ink2)
                            .padding(.horizontal, 14).padding(.vertical, 8)
                            .background(Capsule().fill(sel ? AnyShapeStyle(Brand.button) : AnyShapeStyle(theme.p.card)))
                            .overlay(Capsule().strokeBorder(theme.p.line, lineWidth: sel ? 0 : 1))
                    }
                }
            }
            .padding(.vertical, 2)
        }
    }

    private func search() async {
        guard key.count >= 2 else { return }
        loading = true
        defer { loading = false }
        do {
            let r = try await API.shared.searchVehicles(query.trimmingCharacters(in: .whitespaces))
            result = r
            // remember numbers that were found (not every half-typed number)
            if key.count >= 4 && (!r.vehicles.isEmpty || !r.passes.isEmpty) { recent = RecentPlates.add(query) }
            error = nil
        } catch {
            self.error = error.localizedDescription
        }
    }
}

/// Vehicle result: the whole photo (no cropping) at its own shape; tap for full screen with zoom.
private struct VehicleCard: View {
    @EnvironmentObject var theme: ThemeStore
    let vehicle: Vehicle
    var onClose: (() -> Void)? = nil
    let openPhoto: (String) -> Void
    @Environment(\.openURL) private var openURL

    var body: some View {
        let st = vehicleStatusStyle(vehicle.status, vehicle.statusText, theme.p)
        VStack(alignment: .leading, spacing: 0) {
            ZStack(alignment: .topLeading) {
                if let img = vehicle.image {
                    AsyncImage(url: URL(string: img)) { phase in
                        if let image = phase.image {
                            image.resizable().scaledToFit()
                        } else if phase.error != nil {
                            photoPlaceholder("Photo not available")
                        } else {
                            ProgressView().frame(maxWidth: .infinity).frame(height: 180)
                        }
                    }
                    .frame(maxWidth: .infinity)
                    .frame(maxHeight: 420)
                    .background(theme.dark ? Color(hex: 0x0E1236) : Color(hex: 0xEDEFFA))
                    .onTapGesture { openPhoto(img) }
                    .overlay(alignment: .bottomTrailing) {
                        Image(systemName: "arrow.up.left.and.arrow.down.right")
                            .font(.system(size: 13, weight: .bold)).foregroundColor(.white)
                            .frame(width: 34, height: 34)
                            .background(Circle().fill(Color(hex: 0x0E1236, alpha: 0.6)))
                            .padding(10)
                            .allowsHitTesting(false)
                    }
                } else {
                    photoPlaceholder(nil)
                }
                Pill(text: st.text, color: st.color, soft: st.soft, icon: st.icon).padding(12)
            }
            VStack(alignment: .leading, spacing: 8) {
                PlateChip(number: vehicle.vehicleNo.isEmpty ? "-" : vehicle.vehicleNo, large: true)
                if vehicle.status == "pending" {
                    Text(pendingVehicleNote).font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.red)
                        .fixedSize(horizontal: false, vertical: true)
                }
                if vehicle.hasDetails {
                    InfoRow(label: "Referee", value: vehicle.referee, icon: "person.fill")
                    InfoRow(label: "Driver / Owner", value: vehicle.driver, icon: "steeringwheel")
                    InfoRow(label: "Mobile", value: vehicle.mobile, icon: "phone.fill")
                    InfoRow(label: "Added", value: vehicle.createdAt, icon: "calendar")
                }
                let digits = vehicle.mobile.filter { $0.isNumber }
                if digits.count >= 10 || onClose != nil {
                    HStack(spacing: 10) {
                        if digits.count >= 10 {
                            GlassButton(title: "Call", icon: "phone.fill", tint: theme.p.green) {
                                if let url = URL(string: "tel:" + digits) { openURL(url) }
                            }
                        }
                        if let close = onClose {
                            GlassButton(title: "Close", icon: "chevron.up", tint: theme.p.muted, action: close)
                        }
                    }
                    .padding(.top, 4)
                }
            }
            .padding(16)
        }
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .glass(28)
    }

    private func photoPlaceholder(_ text: String?) -> some View {
        VStack(spacing: 6) {
            Image(systemName: "car.fill").font(.system(size: 46, weight: .bold)).foregroundColor(Color(hex: 0xA9B8D0))
            if let t = text { Text(t).font(.system(size: 12)).foregroundColor(Color(hex: 0xA9B8D0)) }
        }
        .frame(maxWidth: .infinity)
        .frame(height: 170)
        .background(theme.dark ? Color(hex: 0x0E1236) : Color(hex: 0xEDEFFA))
    }
}

/// Full-screen photo: fitted to the screen, pinch to zoom, drag to move, double-tap to reset.
struct ImageViewer: View {
    @Environment(\.dismiss) private var dismiss
    let url: String
    let title: String

    @State private var scale: CGFloat = 1
    @State private var lastScale: CGFloat = 1
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero

    var body: some View {
        ZStack {
            Color(hex: 0x050716).ignoresSafeArea()
            AsyncImage(url: URL(string: url)) { phase in
                if let image = phase.image {
                    image.resizable().scaledToFit()
                } else if phase.error != nil {
                    Text("Photo not available").foregroundColor(.white)
                } else {
                    ProgressView().tint(.white)
                }
            }
            .scaleEffect(scale)
            .offset(offset)
            .gesture(
                MagnificationGesture()
                    .onChanged { v in scale = min(5, max(1, lastScale * v)) }
                    .onEnded { _ in
                        lastScale = scale
                        if scale == 1 {
                            offset = .zero
                            lastOffset = .zero
                        }
                    }
                    .simultaneously(with:
                        DragGesture()
                            .onChanged { v in
                                if scale > 1 {
                                    offset = CGSize(width: lastOffset.width + v.translation.width,
                                                    height: lastOffset.height + v.translation.height)
                                }
                            }
                            .onEnded { _ in lastOffset = offset }
                    )
            )
            .onTapGesture(count: 2) {
                withAnimation(.spring()) {
                    scale = scale > 1 ? 1 : 2.5
                    lastScale = scale
                    offset = .zero
                    lastOffset = .zero
                }
            }

            VStack {
                HStack {
                    Text(title).font(.system(size: 17, weight: .heavy)).foregroundColor(.white)
                    Spacer()
                    Button(action: { dismiss() }) {
                        Image(systemName: "xmark").font(.system(size: 16, weight: .bold)).foregroundColor(.white)
                            .frame(width: 44, height: 44).background(Circle().fill(Color.white.opacity(0.2)))
                    }
                }
                .padding(16)
                Spacer()
                Text("Pinch to zoom · double-tap").font(.system(size: 12)).foregroundColor(.white.opacity(0.6)).padding(.bottom, 16)
            }
        }
    }
}


/// Last searches kept on the phone.
enum RecentPlates {
    private static let key = "recent_plates"
    static func load() -> [String] { UserDefaults.standard.stringArray(forKey: key) ?? [] }
    static func add(_ plate: String) -> [String] {
        let p = plate.trimmingCharacters(in: .whitespaces).uppercased()
        let n = p.filter { $0.isLetter || $0.isNumber }
        let list = Array(([p] + load().filter { $0.filter { $0.isLetter || $0.isNumber } != n }).prefix(8))
        UserDefaults.standard.set(list, forKey: key)
        return list
    }
    static func clear() { UserDefaults.standard.removeObject(forKey: key) }
}

/// The big, easy-to-read answer for the searched number.
private struct Verdict: View {
    @EnvironmentObject var theme: ThemeStore
    let plate: String
    let color: Color
    let soft: Color
    let icon: String
    let title: String
    let note: String

    var body: some View {
        VStack(spacing: 14) {
            HStack(spacing: 14) {
                Image(systemName: icon).font(.system(size: 28, weight: .bold)).foregroundColor(.white)
                    .frame(width: 58, height: 58)
                    .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(color))
                    .shadow(color: color.opacity(0.5), radius: 10, x: 0, y: 6)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).font(.system(size: 22, weight: .black)).foregroundColor(color).lineLimit(2).minimumScaleFactor(0.7)
                    Text(note).font(.system(size: 13)).foregroundColor(theme.p.ink2)
                }
                Spacer(minLength: 0)
            }
            if !plate.isEmpty { PlateChip(number: plate, large: true) }
        }
        .padding(18)
        .frame(maxWidth: .infinity)
        .background(RoundedRectangle(cornerRadius: 28, style: .continuous).fill(soft))
        .overlay(RoundedRectangle(cornerRadius: 28, style: .continuous).strokeBorder(color.opacity(0.35), lineWidth: 1.2))
    }
}

/// One-line result when there are several matches; tap to open the full card.
private struct CompactRow: View {
    @EnvironmentObject var theme: ThemeStore
    let vehicle: Vehicle
    let action: () -> Void

    var body: some View {
        let st = vehicleStatusStyle(vehicle.status, vehicle.statusText, theme.p)
        Button(action: action) {
            VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 16, style: .continuous).fill(st.soft)
                    if let img = vehicle.image, let url = URL(string: img) {
                        AsyncImage(url: url) { ph in
                            if let i = ph.image { i.resizable().scaledToFill() } else { Image(systemName: st.icon).foregroundColor(st.color) }
                        }
                    } else {
                        Image(systemName: st.icon).font(.system(size: 22, weight: .bold)).foregroundColor(st.color)
                    }
                }
                .frame(width: 52, height: 52)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                VStack(alignment: .leading, spacing: 2) {
                    Text(vehicle.vehicleNo.isEmpty ? "•••• ••••" : vehicle.vehicleNo)
                        .font(.system(size: 17, weight: .black, design: .monospaced)).foregroundColor(theme.p.ink).lineLimit(1)
                    let who = [vehicle.driver, vehicle.referee].first { !$0.isEmpty }
                    Text(who ?? "Tap for details").font(.system(size: 12)).foregroundColor(theme.p.muted).lineLimit(1)
                }
                Spacer(minLength: 6)
                Pill(text: st.text, color: st.color, soft: st.soft, icon: st.icon)
            }
            if vehicle.status == "pending" {
                Text(pendingVehicleNote).font(.system(size: 12, weight: .bold)).foregroundColor(theme.p.red)
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
            }
            }
            .padding(12)
            .glass(22, depth: 8)
        }
        .buttonStyle(SinkButtonStyle())
    }
}

/// Shown before typing: how to search and what the colours mean.
private struct HowItWorks: View {
    @EnvironmentObject var theme: ThemeStore

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("How to search").font(.system(size: 17, weight: .heavy)).foregroundColor(theme.p.ink)
            Text("Type the full number or only a part of it (e.g. 1234). Results appear while you type.")
                .font(.system(size: 13)).foregroundColor(theme.p.muted)
            row(theme.p.green, theme.p.greenSoft, "checkmark.seal.fill", "Exempted", "No toll / challan")
            row(theme.p.amber, theme.p.amberSoft, "percent", "50% Discounted", "Only half challan")
            row(theme.p.violet, theme.p.violetSoft, "clock.fill", "Pending", "Exemption letter required")
            row(theme.p.blue, theme.p.blueSoft, "checkmark.shield.fill", "Resident pass", "Local resident vehicle")
            row(theme.p.red, theme.p.redSoft, "nosign", "Not in list", "Normal toll / challan")
        }
        .padding(16)
        .glass(26)
    }

    private func row(_ c: Color, _ soft: Color, _ icon: String, _ t: String, _ note: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: icon).font(.system(size: 14, weight: .bold)).foregroundColor(c)
                .frame(width: 34, height: 34).background(RoundedRectangle(cornerRadius: 12).fill(soft))
            Text(t).font(.system(size: 14, weight: .bold)).foregroundColor(theme.p.ink)
            Spacer()
            Text(note).font(.system(size: 12)).foregroundColor(theme.p.muted)
        }
    }
}
