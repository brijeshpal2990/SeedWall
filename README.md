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

## Key Features

- **10 Distinct Procedural Wallpaper Engines:**
  `Terrain`, `Botanic`, `Prism`, `Ripple`, `Topo`, `Waves`, `Flow`, `Geo`, `Grain`, and `Cosmo` — paired with **20 curated matte color palettes** and **true AMOLED `#000000` black mode**.
- **120 Built-In Starter Designs + Infinite Generation:**
  Ships with 120 lightweight recipe seeds (~KB, not hundreds of MB of PNGs). Tap **`Generate 20 More Offline Designs`** or **`Shuffle`** with independent **`Lock Pattern`** / **`Lock Palette`** controls anytime.
- **Custom Depth-Layer Typography (24 Bundled Offline OFL Fonts):**
  Includes **12 English (Latin)** and **12 Hindi (Devanagari)** open-source Google Fonts bundled directly inside the APK, powered by Android's HarfBuzz shaping (`StaticLayout`), with quick word chips, color swatches, and **Behind-Shapes Depth Layering**.
- **Offline Photo-to-Art Mode:**
  Pick any photo from your gallery to extract a 5-color palette offline (`k-means`) and transform it into 6 matte art styles: **`Silkscreen`**, **`Mosaic`**, **`Ink Sketch`**, **`Topo Lines`**, **`Halftone`**, and **`Dual-Tone`**.
- **Offline Dynamic Modes (`Cosmo`):**
  Real mathematical **Moon Phase**, **365-Dot Year Progress Grid**, and **Time-of-Day Solar Horizon** calculated completely offline from your device date and clock.
- **Auto-Wallpaper Scheduler (`1h` – `Daily`):**
  Schedule automatic switches (`Off`, `1h`, `2h`, `3h`, `4h`, `6h`, `12h`, `Daily`) targeting `Home`, `Lock`, or `Both` using `WorkManager` + idempotent app-open catch-up + optional **`SeedWallLiveService`**, with **`Undo Last`** restoration and a transparent Battery Health card.
- **Tactile Matte UI, Adaptive Motion & Haptics:**
  - Warm off-white Light Mode & deep charcoal Dark Mode — **zero frosted glass / glassmorphism**.
  - GPU-composited **Launch Glide / Flow** animation (`~1.2s`).
  - Automatic **hardware tier detection** (RAM, CPU cores, low-RAM flag, refresh rate) controlling global **Blur Transitions**, with a matte **Performance Notice** popup before manual override on Standard/Low-end devices.
  - Independent Settings toggles for **Haptic Feedback** and **Subtle UI Sounds** (sounds OFF by default).
  - Full **English & Hindi (Devanagari)** UI localization.
- **Offline Sharing, Exports & Backups:**
  - Export exact resolutions: `Phone Native`, `4K Portrait (2160×3840)`, `Desktop 4K (3840×2160)`, `Tablet`, `Watch`, and **`Lock + Home Pair`** (`PNG` / `WebP`).
  - Share compact **8-char Seed Codes** or scannable offline **QR codes** (ZXing).
  - Validated local **`JSON` Backup & Restore**.
  - Zero-bloat seed history (auto-capped at 250 tiny seed records).
  - OS screenshots are **never blocked** (no `FLAG_SECURE`).

---

## Honest Offline vs. Online Notes

- **What runs 100% offline:** All 10 procedural engines, 120 starters, 24 OFL fonts, Photo-to-Art, Moon Phase / Year Grid / Time-of-Day math, PNG/WebP 4K export, QR encoding/decoding, JSON backup/restore, and `WallpaperManager` auto-rotation.
- **Manifest proof:** `android.permission.INTERNET` is **intentionally not declared** in `AndroidManifest.xml`.
- **Real-world limits:**
  - Does not generate photorealistic AI images (cars, people, live weather).
  - Aggressive OEM battery savers (Xiaomi, Oppo, Realme, Vivo, Samsung) may delay exact hourly background switches until wake/unlock; SeedWall runs idempotent catch-up on app open and provides a Battery Health guide plus an optional Live Wallpaper service.
  - Some OEM ROMs restrict third-party apps from changing the Lock Screen wallpaper automatically; SeedWall detects this honestly, updates the Home Screen, and surfaces a manual `Save 4K` notice.

---

## Tech Stack

- **Platform:** Native Android (Kotlin, `minSdk = 26`, `targetSdk = 35`)
- **UI:** Jetpack Compose + Material 3 (custom Tactile Matte tokens)
- **Storage:** Room (SQLite) + DataStore Preferences
- **Background:** WorkManager + `BootReceiver` + `WallpaperService`
- **Graphics:** Android `Canvas`, `Path`, `BitmapShader` cached grain, `StaticLayout` (HarfBuzz), offline `k-means` & Sobel filters
- **QR & Serialization:** `com.google.zxing:core:3.5.3` + `org.json`
- **Fonts:** 24 SIL Open Font License (OFL 1.1) fonts via Google Fonts

---

## Download APK

Pre-built APK releases are published strictly under **[GitHub Releases](https://github.com/brijeshpal2990/SeedWall/releases)** (compiled `.apk` binaries are not committed to the source tree).

> **Version `v1.0.0` note:** This is the initial testing release. Further frame-pacing and smoothness optimizations (e.g. hardware shader / AGSL acceleration for high-res slider previews and scrolling) are planned for upcoming updates.

---

## Build Locally

**Prerequisites:** JDK 17 or 21, Android SDK 35 (`ANDROID_HOME` configured).

```bash
git clone https://github.com/brijeshpal2990/SeedWall.git
cd SeedWall
./gradlew testDebugUnitTest assembleDebug
```

The debug APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Privacy

SeedWall collects **zero data**, requires **no account**, contains **no ads or analytics**, and has **no `INTERNET` permission**. All favorites, history seeds, schedules, and exports remain strictly on your device.

## License

Bundled fonts are licensed under the **SIL Open Font License 1.1** (see the in-app *Open-Source Font Licenses* screen in Settings).
