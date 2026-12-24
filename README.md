<p align="center">
  <img src="docs/icon.png" width="112" alt="Dodget icon" />
</p>

<h1 align="center">Dodget</h1>

<p align="center"><strong>Visual dot-grid countdowns &amp; event widgets for Android.</strong></p>

<p align="center">
  Clean ColorOS-style flat frosted widgets for <strong>Tasks</strong> (dot-grid countdowns) and <strong>Events</strong> (target-date counters), independently configurable and freely resizable on phones and tablets.
</p>

<p align="center">
  <a href="https://github.com/aajib-mohammad/Dodget/releases/latest"><strong>Download Latest APK (v4.1.0)</strong></a>
</p>

---

## Features

### Home Screen Widgets
- **Tasks (Dot Grids)**: Start-to-target date countdowns where each dot represents 1 day.
  - Passed dot modes: **Dim passed** or **Remove dot**
  - Scaling modes for `>100` days: **Exact 1-to-1** or **Compact grid** (100 dots)
  - Dot shapes: **Circle**, **Rounded**, or **Diamond**
  - Dot order: **Remaining first** or **Passed first**
  - Optional **today-dot highlight ring**, **title**, **target date**, and **progress %**
- **Events (Days Counter)**: Target-date-only countdowns with:
  - 5 counter styles: **Big Days**, **Months & Days**, **Weeks & Days**, **Days & Hours**, and **Minimal Badge**
  - Optional **count up after event passes** (`DAYS SINCE`)
  - Optional emoji badge, note/subtitle, and customizable dot window (`30d`, `60d`, `90d`, `180d`)
- **Custom Background Images**: Supported on **both Tasks and Events** using Android's zero-permission Photo Picker (`ImageDecoder` software decode, EXIF rotation, downsampling to `640px`, rounded `BitmapShader` rendering, and adjustable dark overlay scrim).
- **12 Freely Resizable Sizes** (with dedicated `sw600dp` tablet configs and orientation-aware rendering):
  `2×2`, `2×4`, `4×2`, `4×4`, `6×2`, `6×4`, `8×2`, `8×4`, `10×2`, `10×4`, `10×6`, `12×4`.
- **Per-Widget Configuration**: Each placed widget launches `WidgetConfigActivity` (`android:configure`, reconfigurable) with `All` / `Tasks` / `Events` filter chips so multiple independent widgets can live on the same home screen.

### Companion App UI
- **3-Tab Floating Navigation Bar**: `Home`, elevated center **`Create`** button, and `Settings` — dynamically resizable right from Settings (`82%`–`128%`).
- **Material 3 Expressive Flat Design**: Clean flat translucent tonal surfaces with opacity, corner radius, hairline border, and optional dot glow controls.
- **System Color Adaptation (Material You)**: Adapts buttons, tiles, and bottom bar to your wallpaper palette on Android 12+, or switch to any custom app accent via swatches or the inline HSV hex picker.
- **Simple, Zero-Latency Sliders**: Custom `SimpleSlider` composable with local real-time preview state that commits cleanly on release.
- **Dedicated Pin Button**: Preview any of the 12 sizes and tap **Pin `<size>` to Home Screen** directly under the preview card.

### Reliable Midnight Refresh
- Does not rely on throttled `updatePeriodMillis`.
- Uses `AlarmManager` (`setExactAndAllowWhileIdle` with `setAndAllowWhileIdle` fallback) scheduled for `00:00:05` local time every day.
- Listens for `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `DATE_CHANGED`, `MY_PACKAGE_REPLACED`, and `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` to recalculate grids and reschedule automatically.

---

## Permissions & Privacy

Dodget runs **100% offline** with no backend, analytics, ads, or storage permissions:

| Permission | Purpose |
| --- | --- |
| `RECEIVE_BOOT_COMPLETED` | Reschedules the daily midnight widget alarm after reboot |
| `SCHEDULE_EXACT_ALARM` | Refreshes dots precisely at `12:00:05 AM` local time |

User-picked images use the Android system Photo Picker and are copied as compact private JPEGs into app-internal storage (`files/event_images/`).

---

## Requirements & Tech Stack

- **Android 12+** (`minSdk 31`, `targetSdk 35`, `compileSdk 35`)
- **Kotlin** `2.0.21` + **Jetpack Compose** (BOM `2024.10.01`, Material 3)
- **Native `AppWidgetProvider` + `RemoteViews`** with compact `Canvas`/`BitmapShader` rendering (kept well under Android's `1 MB` Binder parcel limit with automatic `0.55×` retry fallback)
- **Jetpack DataStore Preferences** (`1.1.1`) for local JSON persistence
- **Gradle Kotlin DSL** (`8.6.1` AGP, JDK `17`)

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/daysdots/app/
│       │   ├── DaysDotsApp.kt
│       │   ├── MainActivity.kt
│       │   ├── WidgetConfigActivity.kt
│       │   ├── alarm/
│       │   │   ├── MidnightAlarmReceiver.kt
│       │   │   ├── MidnightScheduler.kt
│       │   │   └── SystemEventReceiver.kt
│       │   ├── data/
│       │   │   ├── CountdownModels.kt
│       │   │   ├── CountdownRepository.kt
│       │   │   └── EventImageStore.kt
│       │   ├── ui/
│       │   │   ├── CreateScreen.kt
│       │   │   ├── MainScreen.kt
│       │   │   ├── SettingsScreen.kt
│       │   │   ├── components/
│       │   │   │   ├── ColorPickerControls.kt
│       │   │   │   ├── DotGridPreviewCard.kt
│       │   │   │   ├── GlossyBottomNavBar.kt
│       │   │   │   └── SimpleSlider.kt
│       │   │   └── theme/
│       │   │       └── DaysDotsTheme.kt
│       │   └── widget/
│       │       ├── DaysDotsWidgetProviders.kt
│       │       ├── DotGridRenderer.kt
│       │       └── WidgetUpdater.kt
│       └── res/
│           ├── drawable/, drawable-nodpi/
│           ├── layout/
│           ├── mipmap-anydpi-v26/, mipmap-*/
│           ├── values/
│           ├── xml/             # Phone & default widget configs (12 sizes)
│           └── xml-sw600dp/     # Tablet-scaled widget configs (6×–12×)
├── docs/icon.png
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

---

## Building from Source

1. Clone this repository:
   ```bash
   git clone https://github.com/aajib-mohammad/Dodget.git
   cd Dodget
   ```
2. Open in **Android Studio** (or build via CLI with JDK 17+ and Android SDK 35 configured in `local.properties`):
   ```bash
   gradle assembleDebug
   ```
3. Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Version History

- **v4.0.2** (`versionCode 6`) — Updated app launcher icon to the 4×4 orange-and-charcoal dot grid.
- **v4.0.1** (`versionCode 5`) — Fixed background image rendering on OnePlus / OxygenOS phone widgets (`ImageDecoder` software decode + EXIF/50MP handling, `BitmapShader` rounded rendering, compact RemoteViews bitmap budgets, automatic `0.55×` retry fallback, picker toast feedback).
- **v4.0.0** (`versionCode 4`) — Renamed app to **Dodget** with custom adaptive icon, added `sw600dp` tablet widget configs (`8×`/`10×`/`12×`), renamed `Dot Widgets` to **Tasks**, added background images to **Tasks**, moved **Pin** button directly below preview, simplified Settings to a clean **Refresh Widgets** button, and introduced `SimpleSlider`.
- **v3.0.0** (`versionCode 3`) — Switched to fast flat Material 3 Expressive design, real-time local-state sliders, **Events** days counter feature (5 styles + photo backgrounds), and 12 resizable widget sizes.
- **v2.0.0** (`versionCode 2`) — Added 6 tablet sizes, 10+ dot colors, 8+ backgrounds, custom HSV color pickers, dot shapes/order, resizable 3-tab floating bottom bar, and Material You system color adaptation.
- **v1.0.0** (`versionCode 1`) — Initial minimalist dot-grid countdown widget with exact midnight `AlarmManager` refresh and `android:configure` picker.
