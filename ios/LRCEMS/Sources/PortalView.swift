import SafariServices
import SwiftUI

/// Opens a portal page inside the app (staff sections). Login there once; Safari remembers it.
struct PortalView: UIViewControllerRepresentable {
    let page: PortalPage

    func makeUIViewController(context: Context) -> SFSafariViewController {
        let url = page.url ?? URL(string: API.base)!
        let config = SFSafariViewController.Configuration()
        config.barCollapsingEnabled = true
        let vc = SFSafariViewController(url: url, configuration: config)
        vc.preferredControlTintColor = UIColor(red: 0.545, green: 0.239, blue: 1, alpha: 1)
        vc.dismissButtonStyle = .done
        return vc
    }

    func updateUIViewController(_ uiViewController: SFSafariViewController, context: Context) {}
}
