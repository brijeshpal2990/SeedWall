<p align="center">
  <img src="docs/seedwall_logo_v3.png" alt="SeedWall v3.0.1 Logo" width="128" />
</p>

<h1 align="center">SeedWall</h1>

<p align="center">
  <strong>100% Offline Procedural 4K Wallpaper Studio &amp; Auto-Changer for Android</strong><br />
  65 Distinct Engines · 366+ Ready Templates · Zero <code>INTERNET</code> Permission · Zero Ads · Non-Debuggable Release
</p>

---

## Why SeedWall?

Most wallpaper apps are packed with ads, trackers, watermarks, low-resolution recycled images, and mandatory cloud downloads. **SeedWall** runs **100% offline** on your device — turning tiny **8-character seed codes** (like `MAND-2798` or `PINE-4K1A`) into crisp **4K artwork** with **zero internet usage**, **no login**, and **a lightweight `5.2 MB` APK**.

---

## Real App Screenshots (`v3.0.1` on Android)

<p align="center">
  <img src="docs/shot_explore.png" alt="SeedWall Explore Screen" width="210" />
  &nbsp;&nbsp;
  <img src="docs/shot_studio.png" alt="SeedWall Studio Live Editor" width="210" />
  &nbsp;&nbsp;
  <img src="docs/shot_settings.png" alt="SeedWall Settings v3.0.1" width="210" />
  &nbsp;&nbsp;
  <img src="docs/shot_auto.png" alt="SeedWall Auto-Change Scheduler" width="210" />
</p>

> *Captured directly from a real Android device running `SeedWall v3.0.1` — framed in minimal dark phone mockups with zero edits to the app UI.*

### How It Works
- **Explore (`65 engines · 366 offline`):** Browse curated staggered masonry wallpapers by category (`All`, `Nature`, `Space`, `Art`, `Abstract`, `Minimal`, `AMOLED`, `Text`, `Dynamic`), tap **`+5`** anytime to add 5 fresh unique engines at the top with shimmering `NEW` badges, double-tap to favorite, long-press for quick actions, or open **`⚙ Settings`** right from the top header.
- **Studio Live Editor:** Every slider (`Scale`, `Layers`, `Density`, `Angle`, `Detail`, `Zoom`, `Grain`, `Paper`, `Halftone`, `Shadow Depth`) runs **unclamped** for live 1:1 fidelity matching the final 4K export. Add custom **English or Hindi depth-layer text** using **24 bundled OFL fonts**.
- **Settings (`v3.0.1`):** Switch live between **4 sliding bottom navigation docks** (`A. Cutout Circle`, `B. Raised Hill`, `C. Squircle Rail`, `H. Split + Orb`), **Material You** color themes (`Dynamic`, `Clay`, `Sage`, `Indigo`, `Plum`, `Ocean`), **English / हिन्दी (देवनागरी)**, motion/blur tier settings, haptics, sounds, and JSON backup/restore.
- **Auto-Change Scheduler:** Rotate wallpapers automatically (`1h` to `Daily`) across **Home**, **Lock**, or **Both** from `Random Infinite`, `Favorites`, `Collection`, or `Dynamic Time/Moon`, using **Static 4K** (lowest battery) or **Live Service**, complete with 1-tap **`Undo Last`**.

---

## Key Features (`SeedWall v3.0.1 — Offline MEGA`)

- **65 Genuinely Distinct Procedural Engines (43 Brand-New in v3.0!):**
  - **Nature / Scenic (12 new):** `Pine Mist`, `Snow Valley`, `Sand Dunes`, `Lighthouse`, `Waterfall`, `Blossom`, `Bamboo`, `Canyon`, `Island Sun`, `Volcano`, `Mist Bridge`, `Autumn Hills`.
  - **Space / Cosmos (10 new):** `Saturn`, `Galaxy`, `Meteors`, `Eclipse`, `Star Trails`, `Milky Way`, `Twin Moons`, `Nebula`, `Moon Halo`, `Sky Pillars`.
  - **Art / Geometric (11 new):** `Bauhaus`, `Art Deco`, `Iso Cubes`, `Honeycomb`, `Lead Glass`, `Kinetic`, `Moire`, `Ink Wash`, `Quilling`, `Weave`, `Terrazzo`.
  - **Abstract / Minimal (10 new):** `Synthwave`, `Light Rays`, `Monolith`, `Glassy`, `Pulse`, `Chrome`, `Pixel Dusk`, `Soundwave`, `Tunnel`, `Caustics`.
  - **Classic & v2.0 (22 preserved):** `Aurora`, `Marble`, `Arch`, `Origami`, `Crystal`, `Peaks`, `Mesh`, `Leaves`, `Bokeh`, `Horizon`, `Mandala`, `Beam`, `Topo`, `Waves`, `Flow`, `Geo`, `Grain`, `Cosmo`, `Ripple`, `Prism`, `Botanic`, `Terrain`.
- **366+ Ready Offline Starters (`0%` default grain):** Crisp previews right after install while preserving saved user favorites during upgrades.
- **Brand-New Minimal App Icon & Clean Edge-to-Edge UI:** Removed dark top/bottom header strips in Explore for a clean floating-pill layout and added a new midnight-aurora gradient frame icon.
- **Safe System Navigation Insets:** Proper `navigationBarsPadding()` and `imePadding()` across Explore Preview, Studio, Auto, Library, and Settings so buttons never hide behind 3-button or gesture bars.
- **24 Bundled Offline OFL Fonts:** 12 English (Latin) + 12 Hindi (Devanagari) with HarfBuzz shaping.
- **Offline QR Codes, Photo-to-Art & JSON Backup:** Share exact wallpapers via 8-char seed codes or offline ZXing QR codes, plus validated local JSON backup/restore.

---

## Download APK

Pre-built **signed, R8-minified, non-debuggable Release APKs** are published under **[GitHub Releases](https://github.com/brijeshpal2990/SeedWall/releases)** (compiled `.apk` binaries are never committed to `main`).

- **Latest Release:** [`SeedWall v3.0.1`](https://github.com/brijeshpal2990/SeedWall/releases/tag/v3.0.1) (`5.2 MB`, V2/V3 signed `CN=SeedWall`)

---

## Privacy & Permissions

- **Zero `INTERNET` permission** declared in `AndroidManifest.xml`.
- *(Note: `ACCESS_NETWORK_STATE` is merged automatically by Android's `WorkManager` library for scheduling; without `INTERNET`, the app cannot make network requests.)*
- Zero login, zero ads, zero analytics, zero cloud storage.

---

## Tech Stack

- **Platform:** Native Android (Kotlin, `minSdk = 26`, `targetSdk = 35`)
- **UI:** Jetpack Compose + Material 3 Expressive (Tactile Matte + Dynamic Colors)
- **Storage:** Room (SQLite) + DataStore Preferences
- **Background:** WorkManager + `BootReceiver` + `WallpaperService`
- **Graphics:** Android `Canvas`, `Path`, `BitmapShader`, `StaticLayout` (HarfBuzz)
- **QR & Serialization:** `com.google.zxing:core:3.5.3` + `org.json`
- **Fonts:** 24 SIL Open Font License (OFL 1.1) fonts via Google Fonts

---

## Build Locally

**Prerequisites:** JDK 17 or 21, Android SDK 35 (`ANDROID_HOME` configured).

```bash
git clone https://github.com/brijeshpal2990/SeedWall.git
cd SeedWall
./gradlew testDebugUnitTest assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease --offline
```

Output: `app/build/outputs/apk/release/app-release.apk`

## License

Bundled fonts are licensed under the **SIL Open Font License 1.1** (see *Open-Source Font Licenses* in Settings).
