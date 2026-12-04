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
