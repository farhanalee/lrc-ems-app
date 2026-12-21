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

## Update: same as Android - Careers, leave photo + countdown, vehicle search, Facebook-style notifications
- Careers (no login): Home "Careers" tile + "We're hiring!" strip; job list with search, job detail, Apply Now (opens the
  online form), Share. Reads `https://careers.lrcpk.com/api/jobs.php`. Code: `CareersView.swift`, `Careers` in `API.swift`.
- Leaves: employee photo, Home "On leave now" cards with live countdown (days hh:mm:ss), "Ends in 2d 5h" pills, big
  DAYS : HRS : MIN : SEC countdown in Leave Search; tap a leave to open that employee's history. Code: `LeaveBits.swift`.
- Vehicle Search: big answer card (EXEMPTED / 50% / PENDING / RESIDENT PASS / NOT IN LIST), recent searches, filter
  chips, short rows for many matches, Call button, colour guide.
- Notifications: bell with red unread count, Notifications screen (New / Earlier, photo + badge, "5m", blue dot,
  Mark all read), slide-down pop-up while the app is open, "You have N new notifications" bar on opening. New job
  openings are notified too. Code: `Inbox.swift`, `Notifier.swift`.
- Later change: "On leave now" removed, hiring strip only with open jobs, solid (not see-through) notification pop-up.
