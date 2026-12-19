# CineLuna Web Observatory (Browser Edition)

**CineLuna Web Observatory** is the browser-first web application & offline-capable Progressive Web App (PWA) companion to CineLuna, built for users who want full access directly from Chrome, Safari, Edge, or Firefox on desktop, laptop, tablet, or mobile—without installing an Android APK.

## Included Features
- **Lunar Observatory**: Live moon phase Canvas, sunset crescent ephemeris (topocentric altitude, azimuth, elongation, lag time, moonset, Yallop visibility classes `A`–`F`), **Mizan Crescent Sighting Dial**, 30-day illumination cycle SVG chart, 200-year historical Islamic month archive, Hijri ↔ Gregorian converter, upcoming lunar milestones, and verified HTTPS cloud-cover links (`windy.com`, `zoom.earth`).
- **Prayer Timetable**: Daily prayer times pinned at the top (`Imsak` through `Isha`, `Midnight`, `Last Third`) with a live 1-second next-prayer countdown, 8 calculation authorities, Asr Juristic (Standard/Hanafi), High-Latitude rules, elevation horizon-dip/refraction telemetry, and a 30-day monthly timetable.
- **Qibla Direction**: Interactive geodesic compass dial (`21.4225°N, 39.8262°E`), live gadget compass (`DeviceOrientationEvent`), browser GPS sync (`navigator.geolocation`), and custom latitude/longitude/elevation coordinates.
- **Field Notes & Hilal Sighting Logs**: Persistent `localStorage` journal with search, sorting, pinning, **Date Range Picker** (`From` / `To` + `7 Days` / `30 Days` / `All` presets), formula-safe RFC-4180 CSV export, `.ics` calendar export, and print-ready observatory reports.
- **Automatic Gadget & Astronomical Night Mode**: Automatically switches between side navigation rail (`>= 840px`) and bottom navigation (`< 840px`), follows browser light/dark appearance, and supports high-contrast deep-blue **Night Mode** (`Shift+N`).

## Architecture (Zero Build Required)
- `index.html` — Semantic 5-tab browser shell
- `styles.css` — Responsive light, dark, and Astronomical Night Mode design tokens + print stylesheet
- `astronomy.js` — Client-side ES6 lunar, Yallop crescent, prayer time, Hijri, and Qibla math engine
- `app.js` — State management, XSS-safe DOM rendering, live countdown, compass/GPS integration, CSV/ICS exporters, and URL allowlist validator
- `manifest.webmanifest` & `sw.js` — Installable PWA & offline cache

## Running Locally or Hosting Online
Because `app.js` uses native ES6 modules (`type="module"`) and `sw.js` requires HTTP/HTTPS:
1. Run any local static server inside `CineLunaWeb/`, for example:
   ```bash
   python3 -m http.server 8080
   ```
2. Open `http://localhost:8080` in your browser, or deploy the `CineLunaWeb/` folder directly to any static HTTPS host (Firebase Hosting, GitHub Pages, Cloudflare Pages, Netlify, or Vercel).
