# CineLuna

CineLuna is an astronomical observatory app for following the moon, estimating crescent visibility, converting Hijri and Gregorian dates, viewing prayer times, finding the Qibla, and keeping lunar observations.

It is available as an Android app, a browser/PWA, and an Apple-platform implementation.

## Features

- Moon phases and illumination
- Crescent visibility estimates using Yallop classes
- Hijri and Gregorian date conversion
- Lunar calendars and upcoming Islamic and lunar events
- Prayer timetables with several calculation methods
- Qibla direction using GPS or device sensors
- Sighting logs, field notes, tasks and printable reports
- CSV, iCalendar and lunar calendar exports
- Astronomical night mode
- Optional Gemini-powered sighting guidance
- An installable, offline web version

These are calculation tools, not religious rulings. Local bodies may use different criteria or methods.

## Platform Support

| Platform | Location | Requirements |
| --- | --- | --- |
| Android | `app/` | Android Studio, JDK 17+, Android SDK 36 |
| Web/PWA | `CineLunaWeb/` | A modern browser and a static web server |
| Apple iOS/macOS | `CineLunaApple/` | macOS, Xcode 15.4+, Swift 5.9+, iOS 17 or macOS 14 |

## Quick Start

### Android

Open the repository in Android Studio and run the `app` configuration on an emulator or Android device.

Build a debug APK:

```bash
./gradlew assembleDebug
```

The APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Run the unit tests:

```bash
./gradlew testDebugUnitTest
```

### Web/PWA

The web edition has no build step. Serve `CineLunaWeb/` with a local static server:

```bash
cd CineLunaWeb
python3 -m http.server 8080
```

Open `http://localhost:8080`.

Use HTTPS or localhost for features such as service workers and location access. The folder can also be deployed to any static HTTPS host.

See [`CineLunaWeb/README.md`](CineLunaWeb/README.md) for more details.

### Apple Platforms

The Apple package contains the shared astronomy, prayer-time and security code, plus the SwiftUI application sources.

Run the package tests:

```bash
cd CineLunaApple
swift test
```

Open `CineLunaApple/` as a local Swift package in Xcode. Link the package and `Sources/CineLunaApp/` into a multiplatform iOS/macOS app target.

See [`CineLunaApple/README.md`](CineLunaApple/README.md) for the Xcode setup.

## Gemini Configuration

The Android app can use Gemini for sighting advice and generated observation prompts.

1. Create an environment file:

   ```bash
   cp .env.example .env
   ```

2. Replace `MY_GEMINI_API_KEY` in `.env` with a valid Gemini API key.
3. Rebuild the Android application.

The lunar, prayer, calendar, Qibla and note-taking features do not require an API key.

Keep `.env` private and do not commit credentials.

## Android Permissions

CineLuna may request:

- Location for local coordinates and location-aware calculations
- Sensors for compass and orientation support
- Notifications and exact alarms for lunar and prayer alerts
- Microphone for voice notes
- Calendar read/write access for lunar and prayer event exports

Android controls these optional permissions.

## Repository Structure

```text
app/                 Android Compose application
  src/main/          Application, user interface, data, services and utilities
  src/test/          JVM and Robolectric unit tests
CineLunaWeb/         Browser/PWA implementation
CineLunaApple/       Swift package and Apple-platform application sources
gradle/              Gradle and dependency configuration
public/              Shared public assets
```

## Technology Stack

- **Android:** Kotlin, Jetpack Compose, Room, Coroutines, Retrofit and Moshi
- **Web:** HTML, CSS, JavaScript ES modules and service workers
- **Apple:** Swift 5.9, SwiftUI, SwiftData, Core Location and Swift Charts

## Development Checks

Run the relevant test suites before submitting a change:

```bash
./gradlew testDebugUnitTest
cd CineLunaApple && swift test
```
