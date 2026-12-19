# CineLuna for Apple Platforms (macOS & iOS)

This directory contains a complete **Swift 5.9+ / SwiftUI Multiplatform (iOS 17+ & macOS 14+) + SwiftData** port of CineLuna Observatory, sitting cleanly alongside the Android Gradle module so both platforms coexist in one repository.

## Project Structure

- `Package.swift` — Swift Package defining the shared cross-platform `CineLunaCore` library and `CineLunaCoreTests` test suite (`iOS 17+`, `macOS 14+`).
- `Sources/CineLunaCore/` — Pure Swift astronomical, prayer timetable, Qibla geodesic, and security modules:
  - `Astronomy/HijriAstronomyCalculator.swift` — Tabular Hijri conversion & Yallop/Odeh sunset crescent visibility.
  - `Astronomy/MoonPhaseCalculator.swift` — Lunar illumination, distance/Supermoon detection, zodiac sign, and 30-day cycle forecast.
  - `Prayer/PrayerTimeCalculator.swift` — Multi-authority prayer timetable (`MWL`, `ISNA`, `Egypt`, `Karachi`, `Umm al-Qura`, `Kemenag`, `Diyanet`, `Dubai`), horizon dip, atmospheric refraction, and Qibla compass bearing.
  - `Security/SecurityGuards.swift` — `SafeBrowsingValidator`, RFC-4180 formula-safe `CsvSecuritySanitizer`, and `PromptSecuritySanitizer`.
- `Sources/CineLunaApp/` — Multiplatform SwiftUI + SwiftData app layer:
  - `CineLunaAppleApp.swift` — `@main` entry point with SwiftData `ModelContainer` and macOS `⌘⇧N` Night Mode shortcut.
  - `Theme/CineLunaTheme.swift` — `AppThemeMode` (`System`, `Light`, `Dark`, and deep-blue **Astronomical Night Mode** with prior-mode restoration).
  - `Models/SwiftDataModels.swift` — `@Model` classes (`SightingLogRecord`, `FieldNoteRecord`, `LunarPhaseRecord`).
  - `Services/AppleLocationAndCompassService.swift` — `CoreLocation` GPS & iOS magnetometer heading with city presets.
  - `Views/` — `ContentView`, `DashboardView` (Swift Charts + Lunar Canvas), `PrayerTimesView` (daily timetable at top), `QiblaDirectionView` (dedicated compass tab), `NotesAndLogsView` (with Date Range Picker filter + formula-safe CSV copy), and `SettingsAppearanceView`.

## Running & Building on macOS

### 1. Run Pure Swift Unit Tests
From Terminal on macOS inside `CineLunaApple/`:
```bash
swift test
```

### 2. Open & Run in Xcode (iOS + macOS App)
1. Open **Xcode 15.4+** on macOS and choose **File → New → Project → Multiplatform → App**.
2. Name the product `CineLuna` (Minimum Deployments: **iOS 17.0**, **macOS 14.0**) and save it outside or alongside `CineLunaApple/`.
3. Add the local Swift package **File → Add Package Dependencies → Add Local...** and select the `CineLunaApple/` folder, linking `CineLunaCore` to the App target.
4. Drag the `Sources/CineLunaApp/` folder into the App target (replacing the template `ContentView.swift` and `*App.swift` so there is only one `@main` entry point).
5. Under **Signing & Capabilities**:
   - Enable **App Sandbox → Location** (for macOS).
   - Add `NSLocationWhenInUseUsageDescription` in **Info.plist** (e.g., `"Used to calculate accurate sunset moon visibility, daily prayer times, and Qibla direction."`).
6. Select either **My Mac (macOS)** or an **iPhone/iPad Simulator** and press **⌘R** to build and run.
