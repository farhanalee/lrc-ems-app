# LRC EMS - iPhone app

Native SwiftUI app (iOS 16+), same design and portal API as the Android app.

## Build
GitHub builds it on a Mac: `.github/workflows/build-ios.yml` (runs when `ios/**` changes, or "Run workflow").
Result: artifact **LRC-EMS-iOS** with `LRC-EMS-iOS.ipa` (unsigned).

## Install on an iPhone
- Without an Apple Developer account: install the .ipa with **Sideloadly** (Windows/Mac) using your Apple ID.
  Free Apple ID apps stop opening after 7 days - install again with Sideloadly.
  On the iPhone: Settings > General > VPN & Device Management > trust your Apple ID; iOS 16+: Settings >
  Privacy & Security > Developer Mode on.
- With an Apple Developer account (99 USD/year): signed builds for TestFlight / App Store (signing can be added
  to the workflow).

## Code
- `LRCEMS/Sources/Theme.swift` - Spatial glass design, light / dark mode
- `API.swift`, `Models.swift` - portal API (same endpoints as Android)
- `AppState.swift`, `RootView.swift`, `BottomBar.swift` - app shell, 5-slot bottom menu with centre button
- `HomeView.swift`, `VehicleSearchView.swift`, `LeaveSearchView.swift`, `LoginView.swift`, `LeaveFormView.swift`,
  `ProfileView.swift` - screens
- `Notifier.swift` - new leave / vehicle / portal message notifications (while open every 20 s, in the
  background when iOS allows it)
- Staff sections (vehicle list, passes, employees, users, banners, notifications) open the portal page inside
  the app (`PortalView.swift`).
