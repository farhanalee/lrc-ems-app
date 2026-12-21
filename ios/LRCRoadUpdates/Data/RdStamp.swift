import CoreLocation
import Photos
import UIKit

/// Writes the RD (chainage), date/time and GPS position on a photo taken with the app camera (same as Android).
enum RdStamp {
    /// A GPS fix worse than this cannot give a trustworthy RD, so it is not used.
    static let maxAccuracy = 200.0
    static let notFound = "RD was not found for this photo. Turn ON GPS (precise location) and take it again on the Link Road."

    struct Info {
        let headline: String    // big text: "RD 7+600"
        let lines: [String]     // small text below it
        let gpsRd: String?      // RD found by GPS, used to fill the form
        let hasRd: Bool         // false when the photo could not be given any RD
    }

    /// Photo file name, e.g. "LRC_RD-7-600_20261221_085612.jpg" ("LRC_20261221_085612.jpg" when there is no RD).
    static func fileName(_ info: Info, taken: Date) -> String {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.dateFormat = "yyyyMMdd_HHmmss"
        let rd = info.hasRd ? info.headline.replacingOccurrences(of: "[^A-Za-z0-9]+", with: "-", options: .regularExpression) + "_" : ""
        return "LRC_" + rd + df.string(from: taken) + ".jpg"
    }

    /// Finds the RD for a photo taken just now. manualRd = RD already selected in the form ("" if none).
    @MainActor
    static func detect(manualRd: String, taken: Date) async -> Info {
        if case .ok(let l) = await Gps.shared.current() {
            return build(lat: l.coordinate.latitude, lng: l.coordinate.longitude, accuracy: l.horizontalAccuracy, manualRd: manualRd, taken: taken)
        }
        return build(lat: nil, lng: nil, accuracy: 0, manualRd: manualRd, taken: taken)
    }

    static func build(lat: Double?, lng: Double?, accuracy: Double, manualRd: String, taken: Date) -> Info {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.dateFormat = "dd MMM yyyy, hh:mm a"
        let time = df.string(from: taken)
        let road = "N5–M9 Link Road, Karachi"
        let manual = manualRd.trimmingCharacters(in: .whitespaces)
        guard let lat = lat, let lng = lng, accuracy <= maxAccuracy else {
            if !manual.isEmpty {
                return Info(headline: "RD " + manual, lines: [road, time, "RD selected manually, no GPS"], gpsRd: nil, hasRd: true)
            }
            return Info(headline: "RD NOT AVAILABLE", lines: [road, time, "No GPS location"], gpsRd: nil, hasRd: false)
        }
        let gps = String(format: "GPS %.5f, %.5f (±%d m)", lat, lng, Int(accuracy))
        let hit = Rd.locate(lat, lng)
        if hit.onRoad {
            return Info(headline: "RD " + hit.rounded, lines: [road, time, gps], gpsRd: hit.rounded, hasRd: true)
        }
        if !manual.isEmpty {
            return Info(headline: "RD " + manual, lines: [road + " (RD selected manually)", time, gps], gpsRd: nil, hasRd: true)
        }
        let km = String(format: "%.1f", hit.distance / 1000)
        return Info(headline: "OFF LINK ROAD", lines: ["Nearest RD \(hit.rounded), \(km) km away", time, gps], gpsRd: nil, hasRd: false)
    }

    /// Draws the band across the top of the photo, inside a UIGraphicsImageRenderer block.
    static func draw(_ info: Info, size: CGSize) {
        let w = size.width
        let u = min(size.width, size.height) / 100
        let band = 24 * u
        UIColor(red: 30 / 255, green: 46 / 255, blue: 14 / 255, alpha: 0.8).setFill()
        UIBezierPath(rect: CGRect(x: 0, y: 0, width: w, height: band)).fill()
        UIColor(red: 166 / 255, green: 211 / 255, blue: 60 / 255, alpha: 1).setFill()
        UIBezierPath(rect: CGRect(x: 0, y: band, width: w, height: 0.8 * u)).fill()

        var right = w - 4 * u
        if let logo = UIImage(named: "Logo") {
            let r = 9 * u
            let cx = w - 4 * u - r
            let cy = band / 2
            UIColor.white.setFill()
            UIBezierPath(ovalIn: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r)).fill()
            let h = r * 0.92
            logo.draw(in: CGRect(x: cx - h, y: cy - h, width: 2 * h, height: 2 * h))
            right = cx - r - 3 * u
        }
        let left = 4 * u
        // y = text baseline (same numbers as Android)
        func text(_ s: String, _ fontSize: CGFloat, _ y: CGFloat, _ color: UIColor, _ weight: UIFont.Weight) {
            var font = UIFont.systemFont(ofSize: fontSize, weight: weight)
            let tw = (s as NSString).size(withAttributes: [.font: font]).width
            if tw > right - left { font = UIFont.systemFont(ofSize: fontSize * (right - left) / tw, weight: weight) }
            (s as NSString).draw(at: CGPoint(x: left, y: y - font.ascender), withAttributes: [.font: font, .foregroundColor: color])
        }
        text(info.headline, 8 * u, 9 * u, UIColor(red: 200 / 255, green: 236 / 255, blue: 110 / 255, alpha: 1), .bold)
        for (i, s) in info.lines.enumerated() {
            text(s, 3.3 * u, (13.4 + CGFloat(i) * 4.2) * u, .white, i == 0 ? .bold : .regular)
        }
    }
}

/// Saves photos in the iPhone Photos app, album "LRC".
enum Gallery {
    static let album = "LRC"

    /// quiet = true skips the success message (used when another message is already on screen).
    static func save(_ data: Data, name: String, quiet: Bool) async {
        let access = await PHPhotoLibrary.requestAuthorization(for: .readWrite)
        guard access == .authorized || access == .limited else {
            toast("Photo was not saved in Photos. Please allow Photos access in iPhone Settings.")
            return
        }
        // an app can only make / open an album with full access; with limited access the photo goes to Recents
        let useAlbum = access == .authorized
        let existing = useAlbum ? findAlbum() : nil
        do {
            try await PHPhotoLibrary.shared().performChanges {
                let options = PHAssetResourceCreationOptions()
                options.originalFilename = name
                let asset = PHAssetCreationRequest.forAsset()
                asset.addResource(with: .photo, data: data, options: options)
                guard useAlbum, let photo = asset.placeholderForCreatedAsset else { return }
                let target = existing.flatMap { PHAssetCollectionChangeRequest(for: $0) }
                    ?? PHAssetCollectionChangeRequest.creationRequestForAssetCollection(withTitle: album)
                target.addAssets([photo] as NSArray)
            }
            if !quiet { toast(useAlbum ? "Photo saved in Photos, album LRC." : "Photo saved in Photos.") }
        } catch {
            toast("Photo could not be saved in Photos.")
        }
    }

    private static func findAlbum() -> PHAssetCollection? {
        let o = PHFetchOptions()
        o.predicate = NSPredicate(format: "title = %@", album)
        return PHAssetCollection.fetchAssetCollections(with: .album, subtype: .any, options: o).firstObject
    }
}

/// Photo handed over from the RD Camera screen to a new accident entry / road update.
enum PendingPhoto {
    struct Item {
        let photo: NewPhoto
        let rd: String?
    }

    private static var item: Item?
    static func put(_ photo: NewPhoto, rd: String?) { item = Item(photo: photo, rd: rd) }
    static func take() -> Item? {
        let i = item
        item = nil
        return i
    }
}
