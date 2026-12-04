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
