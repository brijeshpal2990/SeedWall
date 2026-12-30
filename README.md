<p align="center">
  <img src="docs/seedwall_logo.jpg" alt="SeedWall Logo" width="120" />
</p>

<h1 align="center">SeedWall</h1>

<p align="center">
  <strong>100% Offline-First Procedural 4K Wallpaper Studio &amp; Auto-Changer for Android</strong><br />
  Zero <code>INTERNET</code> permission · Zero login · Zero ads · Tactile Matte UI
</p>

---

## Why SeedWall?

Most wallpaper apps are packed with ads, trackers, watermarks, low-resolution recycled images, and mandatory cloud downloads. **SeedWall** takes the opposite approach: every single wallpaper is generated mathematically right on your device — turning tiny **8-character seed codes** (like `TOPO-84F2` or `WAVE-9K2M`) into crisp, anti-banded **4K artwork** with **0 MB of internet usage**.

---

## Previews (Phase 3 Design Mockups)

<p align="center">
  <img src="docs/seedwall_launch.jpg" alt="SeedWall Launch Glide Screen" width="260" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/seedwall_explore.jpg" alt="SeedWall Explore Screen" width="260" />
</p>

> *Note: Mockups reflect the approved Phase 3 matte design family. In the shipped app, card footer strips are 100% solid opaque matte (zero translucency), thumbnails use a taller portrait ratio, and extra bottom spacing keeps the floating `Shuffle` button clear of card actions.*

---

## Key Features (`SeedWall v2.0`)

- **22 Distinct Procedural Wallpaper Engines (12 Brand-New in v2.0!):**
  - **New v2.0 Signature Engines:** `Aurora`, `Arch`, `Marble`, `AMOLED Beam`, `Peaks`, `Horizon`, `Origami`, `Mesh`, `Crystal`, `Leaves`, `Bokeh`, and `Mandala`.
  - **Classic 10 Engines:** `Terrain`, `Botanic`, `Prism`, `Ripple`, `Topo`, `Waves`, `Flow`, `Geo`, `Grain`, and `Cosmo`.
- **Sticky `+5 Fresh` Button & Cumulative Glowing `NEW` Borders:**
  Always visible in the top bar (no scrolling required). Each tap generates **5 distinct engines** placed right at the top with animated shimmering glow borders and **`NEW`** badges (`5 → 10 → 15`). Opening a card clears only its glow; tap **`Mark seen`** anytime to clear all.
- **4 Switchable Pill-Shaped Sliding Bottom Navigation Bars:**
  Choose live in **Settings** (`Edge Cut-Out`, `Floating Cut-Out`, `Slider Capsule`, `Elastic Stretch`) — all support instant tap and horizontal press-and-slide drag with zero corner pinch.
- **Material 3 Expressive (Material You) Tactile Matte Theme:**
  Supports **Android 12+ Dynamic Wallpaper Colors** plus 5 curated light/dark matte palettes (`Clay`, `Sage`, `Indigo`, `Plum`, `Ocean`) — **zero frosted glass**, zero banding artifacts.
- **Razor-Sharp Real-Aspect Previews & Zero Default Grain:**
  `540px` crisp Explore thumbnails (`2-Col / 3-Col` toggle), real device **`9:20` aspect ratio** across Explore/Studio/Preview, **`360×800` → `1080×2400`** Studio settle renders, and **`0%` default film grain**.
- **Custom Depth-Layer Typography (24 Bundled Offline OFL Fonts):**
  Includes **12 English (Latin)** and **12 Hindi (Devanagari)** Google Fonts bundled directly inside the APK with HarfBuzz shaping (`StaticLayout`).
- **Offline Photo-to-Art, Dynamic `Cosmo`, Auto-Scheduler, QR & JSON Backup:**
  6 offline photo art styles, Moon Phase / Year Grid / Time-of-Day math, `WorkManager` auto-rotation (`1h`–`Daily`), 8-char Seed Codes + offline QR (ZXing), validated JSON Backup/Restore, Room DB `v1 → v2` migration preserving favorites, independent Haptics & Sounds toggles, and never blocks OS screenshots (no `FLAG_SECURE`).

---

## Honest Offline vs. Online Notes

- **What runs 100% offline:** All 22 procedural engines, 88 curated starters, 24 OFL fonts, Photo-to-Art, Moon Phase / Year Grid / Time-of-Day math, PNG/WebP 4K export, QR encoding/decoding, JSON backup/restore, and `WallpaperManager` auto-rotation.
- **Manifest proof:** `android.permission.INTERNET` is **intentionally not declared** in `AndroidManifest.xml`.
- **Real-world limits:**
  - Does not generate photorealistic AI images (cars, people, live weather).
  - Aggressive OEM battery savers (Xiaomi, Oppo, Realme, Vivo, Samsung) may delay exact hourly background switches until wake/unlock; SeedWall runs idempotent catch-up on app open and provides a Battery Health guide plus an optional Live Wallpaper service.
  - Some OEM ROMs restrict third-party apps from changing the Lock Screen wallpaper automatically; SeedWall detects this honestly, updates the Home Screen, and surfaces a manual `Save 4K` notice.

---

## Tech Stack

- **Platform:** Native Android (Kotlin, `minSdk = 26`, `targetSdk = 35`)
- **UI:** Jetpack Compose + Material 3 Expressive (Tactile Matte + Dynamic Colors)
- **Storage:** Room (SQLite, schema `v2` with `MIGRATION_1_2`) + DataStore Preferences
- **Background:** WorkManager + `BootReceiver` + `WallpaperService`
- **Graphics:** Android `Canvas`, `Path`, `BitmapShader`, `StaticLayout` (HarfBuzz), offline `k-means` & Sobel filters
- **QR & Serialization:** `com.google.zxing:core:3.5.3` + `org.json`
- **Fonts:** 24 SIL Open Font License (OFL 1.1) fonts via Google Fonts

---

## Download APK

Pre-built **signed, R8-minified, non-debuggable Release APKs** are published strictly under **[GitHub Releases](https://github.com/brijeshpal2990/SeedWall/releases)** (compiled `.apk` binaries are never committed to `main`).

- **Latest Release:** [`SeedWall v2.0`](https://github.com/brijeshpal2990/SeedWall/releases/tag/v2.0)

---

## Build Locally

**Prerequisites:** JDK 17 or 21, Android SDK 35 (`ANDROID_HOME` configured).

```bash
git clone https://github.com/brijeshpal2990/SeedWall.git
cd SeedWall
./gradlew testDebugUnitTest assembleRelease
```

The release APK will be generated at:
`app/build/outputs/apk/release/app-release.apk` (unsigned unless `key.properties` or signing env vars are provided).

---

## Privacy

SeedWall collects **zero data**, requires **no account**, contains **no ads or analytics**, and has **no `INTERNET` permission**. All favorites, history seeds, schedules, and exports remain strictly on your device.

## License

Bundled fonts are licensed under the **SIL Open Font License 1.1** (see the in-app *Open-Source Font Licenses* screen in Settings).
