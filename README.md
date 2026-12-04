# LRC EMS - Android app (native, Jetpack Compose)

Native Android app for the EMS portal (no WebView). It talks to the portal's JSON API
(`https://ems.lrcpk.com/api/`) with the same users and permissions as the website.

## Screens
| Tab | What it does |
|---|---|
| Login | Separate sign-in screen. Uses portal username/password, keeps you signed in (60-day token). |
| Home | Greeting, **banner slider** (changed from the web), quick actions, vehicle numbers (if allowed). |
| Vehicle | Live vehicle no. search: Exempted / 50% / Pending cards, photo, details, resident passes. Needs the "Vehicle No. Search" permission. |
| Leaves | Employee leave search: profile card (total leaves, total days, last leave), 4-month warning, leave history cards. |
| Leave Form | **Banner slider** on top + leave form: employee auto-suggest, designation/department auto-fill, date pickers, total days, leave type, late comer. Saves to the same Google Sheet as the web form. |
| Profile | Account, permissions, logout. |

## Build the APK
1. Install **Android Studio** (Ladybug or newer).
2. File > Open > select this `LRC-EMS-App` folder. Let Gradle sync (needs internet the first time).
3. Run on a phone: press the green Run button.
4. APK for sharing: **Build > Build App Bundle(s) / APK(s) > Build APK(s)** ->
   `app/build/outputs/apk/debug/app-debug.apk`.
5. For Play Store: **Build > Generate Signed App Bundle / APK** and create your own keystore (keep it safe).

## Settings
- Server address: `app/build.gradle.kts` -> `BASE_URL` (default `https://ems.lrcpk.com/`).
- App name: `app/src/main/res/values/strings.xml`. Icon: `res/drawable/lrc_logo.png`.

## Change the banner slider from the web
Portal > Administration > **App Banners** (`admin/app-banners.php`). Add / hide / reorder images and choose
where each shows: Everywhere, Home screen, Leave form screen or Login. The app picks it up on next open/refresh.

## Server side (upload the web update first)
`api/login.php`, `api/me.php`, `api/logout.php`, `api/home.php`, `api/banners.php`, `api/vehicles.php`,
`api/leave_search.php`, `api/leave_submit.php`, `api/employees.php`, `admin/app-banners.php`.
Tables `app_tokens` and `app_banners` are created automatically.
