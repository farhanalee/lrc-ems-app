# LRC EMS - Android app (native, Jetpack Compose, no WebView)

Talks to the portal API (`https://ems.lrcpk.com/api/`). Same database, users and permissions as the web portal.

## Without login (public)
- **Home**: header, banner slider (from the web), quick buttons, **Latest leaves** (recent 5, refreshes every minute), **Staff Login** button.
- **Vehicle Search**: status only (Exempted / 50% / Pending / resident pass).
- **Leave Search**: employee leave history.
- **Leave Form** button shows a lock: it opens Login first, then the form.

## After Staff Login (by permission - same as the portal)
| Permission on portal | In the app |
|---|---|
| Vehicle No. Search | Full vehicle details in search |
| View Vehicle Lists | All Vehicles (filters: All / Pending / Exempted / 50% / Approved) |
| Add New Vehicle | Add Vehicle form (photo + document) |
| Update / Approve / Delete | Approvals, edit, approve / unapprove, delete |
| Resident Vehicle Pass | Pass list, new pass, edit, delete, QR card, share |
| Pass Scan Monitor | Scan monitor (by day) |
| Employees | Employee list, detail, active/inactive, **Add Employee** (same fields + photos as portal) |
| Users & Permissions | Create / edit users, tick permissions, enable / disable / delete |
| App Banners | Add / edit / hide / reorder banners, schedule dates, slide time |
| Payroll, Letters, Departments, Complaints, Leave records | "Web Portal" button opens the portal in the browser |

admin and farhan (and any Super Admin) see everything.

## Build the APK
1. Android Studio (Ladybug or newer) > Open > this folder. Wait for Gradle sync (internet needed first time).
2. Build > Build APK(s) -> `app/build/outputs/apk/debug/app-debug.apk`
3. Play Store: Build > Generate Signed App Bundle (make your own keystore).

Server address: `app/build.gradle.kts` -> `BASE_URL`.

## Notifications and in-app updates
- Notifications: "New leave" (everyone) and "New vehicle added" (users with vehicle view permission), plus
  "Update available". The app checks the portal (`api/notify.php`) every 20 s while open and about every
  15 minutes in the background (WorkManager - Android's minimum; the phone may delay it to save battery).
  Code: `data/Notifications.kt`. Android 13+ asks the user to allow notifications on first start.
- Announcements: portal -> Administration -> App Notifications. Write a title + message, choose Everyone or
  staff only and what opens on tap (Home, vehicle list or a web link), Send. Phones show it like the other
  notifications (same timing). Permission: "App Notifications" (`app_notify`).
- Updates: every push to GitHub builds the APK, gives it a higher version (GitHub run number) and uploads it
  to the portal (`api/app_release.php`). When the app opens it asks `api/app_version.php`; if a newer version
  exists it shows "New version available - Update now" (download + Android installer). Profile has
  "Check for update". Code: `data/Updater.kt`, `ui/components/UpdateDialog.kt`.
- GitHub secrets needed (repo Settings -> Secrets and variables -> Actions):
  `EMS_KEYSTORE_B64`, `EMS_KEYSTORE_PASSWORD` (fixed signing key - without it updates cannot install over the
  old app) and `EMS_RELEASE_KEY` (same value as `includes/app-release-config.php` on the portal).

## Employees: CNIC / mobile format, official PDF
- Add employee form: CNIC shows as 45303-3913611-7 and mobile as 0304-5466951 while typing (dashes are added
  automatically, `ui/components/Formats.kt`). CNIC is saved with dashes; the mobile is saved as 11 digits
  (the database column `Phonenumber` is 11 characters) and always shown with the dash in the app and PDF.
- Employee detail: the record no longer shows the Status (0/1) line or salary. "Preview & download PDF" builds
  the official "Employee Record Form" (same layout as the portal print page: header, photo, details,
  education, signatures, confidential footer) - preview with zoom, Download (Downloads/LRC EMS), Share, Open.
  Code: `data/EmployeePdf.kt`.

## Swipe down to refresh
- Lists and details (Home, Vehicle / Leave search, Vehicles, Passes, Scans, Employees, Users, Banners, Profile,
  pass and employee details) reload when pulled down. Typing forms are not affected.

## Light / dark mode and auto refresh
- Home top bar: moon / sun button switches dark and light mode. The choice is saved on the phone; on first
  start the app follows the phone's own setting (`ThemeMode` in `ui/theme/Theme.kt`).
- Home refreshes by itself every 2 seconds (latest leaves + signed-in numbers), banners every 30 seconds.
  Polling pauses while the app is in the background.
- Vehicle Search: the vehicle photo is shown in full (no cropping) at its own shape; tap it for a full-screen
  viewer with pinch zoom.

## Design: Spatial
- Glass panels floating in depth: frosted translucent fill, light rim on the edge, soft coloured depth shadow.
- Scene background: airy gradient, glowing light orbs and a faint perspective floor grid.
- Lit gradient surfaces (hero, buttons, action icons) glow in their own colour; floating glass orbs as decoration.
- Action focused Home: two big hero action tiles (Vehicle Search, Leave Search) + section grid.
- Bottom menu bar (5 slots, `ui/components/BottomBar.kt`): Home · Vehicles · [centre FAB] · Leaves · Profile.
  Centre FAB (raised, glowing, breathing halo): Login when signed out; "+" when signed in, which opens a
  Quick create panel (Apply Leave, Add Vehicle, New Pass, Add Employee, Add User, New Banner - by permission).
  The Login button is no longer in the top bar.
- Bold heavy sans headings (Black weight, tight letter spacing).
- Design code: `ui/theme/Clay.kt` (`Modifier.clay`, `clayInset`, `clayPress`, `ClayBox` - names kept) and
  colours / type in `ui/theme/Theme.kt`.
- Banner slider (`ui/components/BannerSlider.kt`): endless loop, eased 0.9 s slide, side banners peek and scale,
  photo parallax, pauses while swiping.
