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
                    EmptyStateView(icon: "car.fill", title: "Search a vehicle",
                                   text: "Type the vehicle number, e.g. LES-1234, to see if it is exempted or 50% discounted.")
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 130)
        }
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await search() }
        .task(id: key) {
            // search while typing (short pause first)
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
        }
        .padding(18)
        .lit(30, Brand.hero)
        .padding(.top, 10)
    }

    @ViewBuilder
    private func results(_ r: VehicleSearchResult) -> some View {
        if r.vehicles.isEmpty && r.passes.isEmpty {
            EmptyStateView(icon: "xmark.octagon.fill", title: "Not found",
                           text: "\(query.uppercased()) is not in the exempted / discounted list.")
        }
        ForEach(r.vehicles) { v in
            VehicleCard(vehicle: v) { url in
                viewer = ViewerItem(url: url, title: v.vehicleNo)
            }
        }
        if !r.passes.isEmpty {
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
                }
                .padding(12)
                .glass(22, depth: 8)
            }
        }
    }

    private func search() async {
        guard key.count >= 2 else { return }
        loading = true
        defer { loading = false }
        do {
            let r = try await API.shared.searchVehicles(query.trimmingCharacters(in: .whitespaces))
            result = r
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
    let openPhoto: (String) -> Void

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
                if vehicle.hasDetails {
                    InfoRow(label: "Referee", value: vehicle.referee, icon: "person.fill")
                    InfoRow(label: "Driver / Owner", value: vehicle.driver, icon: "steeringwheel")
                    InfoRow(label: "Mobile", value: vehicle.mobile, icon: "phone.fill")
                    InfoRow(label: "Added", value: vehicle.createdAt, icon: "calendar")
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
