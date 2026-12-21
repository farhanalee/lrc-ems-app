import SwiftUI
import UIKit

/// Take a photo with the RD written on it, then share it or start a new update / accident entry with it.
struct RdCameraScreen: View {
    let onBack: () -> Void
    let onUse: (Route) -> Void

    @State var photo: NewPhoto?
    @State var file: URL?
    @State var rd: String?
    @State var camera = false
    @State var busy = false

    var body: some View {
        ScreenFrame("RD Camera", onBack: onBack) {
            ScrollView {
                VStack(spacing: 0) {
                    Hero("Site photograph", "Photo with RD", "The RD, date, time and GPS position are written on the photo.", globe: false) {
                        VStack(alignment: .leading, spacing: 8) {
                            GoldButton(photo == nil ? "Open camera" : "Take another photo", icon: "camera.fill", loading: busy) { openCamera() }
                            if busy {
                                Text("Getting GPS and writing the RD on the photo…").font(.lrc(12)).foregroundColor(Lrc.gold2)
                            }
                        }
                        .padding(.top, 14)
                    }
                    if let p = photo { result(p) }
                }
                .padding(.bottom, 28)
            }
        }
        .fullScreenCover(isPresented: $camera) {
            CameraPicker { img in stamp(img) }
                .ignoresSafeArea()
        }
    }

    private func result(_ p: NewPhoto) -> some View {
        SectionCard(rd.map { "RD " + $0 } ?? "Photo") {
            Image(uiImage: p.image).resizable().scaledToFit()
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .padding(.bottom, 12)
            VStack(spacing: 8) {
                GreenButton("Use in new road update", icon: "wrench.and.screwdriver.fill") { use(p, .updateEdit(0)) }
                GreenButton("Use in new accident entry", icon: "plus") { use(p, .entry(0)) }
                if let f = file {
                    ShareLink(item: f) { LineButtonLabel(title: "Share photo", icon: "square.and.arrow.up") }
                        .buttonStyle(PressStyle())
                }
            }
            .disabled(busy)
        }
    }

    private func use(_ p: NewPhoto, _ route: Route) {
        PendingPhoto.put(p, rd: rd)
        onUse(route)
    }

    private func openCamera() {
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            toast("Camera is not available on this device.")
            return
        }
        Task {
            await Gps.shared.askPermission()
            camera = true
        }
    }

    private func stamp(_ img: UIImage) {
        let taken = Date()
        busy = true
        Task {
            let info = await RdStamp.detect(manualRd: "", taken: taken)
            if let p = PhotoTools.compress(img, stamp: info) {
                photo = p
                rd = info.gpsRd
                let f = FileManager.default.temporaryDirectory.appendingPathComponent(RdStamp.fileName(info, taken: taken))
                file = (try? p.data.write(to: f, options: .atomic)) == nil ? nil : f
                if !info.hasRd { toast(RdStamp.notFound) }
                Task { await Gallery.save(p.data, name: RdStamp.fileName(info, taken: taken), quiet: !info.hasRd) }
            } else {
                toast("The photo could not be read. Please take it again.")
            }
            busy = false
        }
    }
}
