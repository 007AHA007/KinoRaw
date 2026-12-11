# KINO RAW // 35MM

<!-- DOWNLOAD_BUTTON_START -->
[![DOWNLOAD KINO RAW APK](https://img.shields.io/badge/DOWNLOAD_APK-KinoRaw_Android-0A0A0A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/007AHA007/KinoRaw/releases/download/latest/KinoRaw-latest.apk)

**Direct 1-Click APK Download:** [https://github.com/007AHA007/KinoRaw/releases/download/latest/KinoRaw-latest.apk](https://github.com/007AHA007/KinoRaw/releases/download/latest/KinoRaw-latest.apk)  
**All Releases:** [https://github.com/007AHA007/KinoRaw/releases](https://github.com/007AHA007/KinoRaw/releases)
<!-- DOWNLOAD_BUTTON_END -->

A black-and-white **neo-brutalist retro analog camera** for Android built with Kotlin, Jetpack Compose, and CameraX. Shoot through a live vintage viewfinder with real-time film stock grading, analog grain, optical vignette, chemical light leaks, quartz date stamps, and physical film borders — or develop existing photos inside the built-in **Darkroom Lab**.

---

## How to Install on Android

1. Tap the **DOWNLOAD APK** button above (or open **Releases** in the right sidebar and tap **`KinoRaw-latest.apk`**).
2. Open the downloaded `.apk` file on your Android phone and allow **"Install unknown apps"** for your browser or file manager if prompted.

> **Requirements:** Android 7.0 (API 24) or higher.

---

## Features

- **Black & White Neo-Brutalist Interface** — Sharp zero-radius geometry, bold borders, hard offset drop shadows that physically depress on tap, `Space Grotesk` + `Space Mono` typography, and an instant **Paper / Darkroom** monochrome theme invert switch.
- **Live Vintage Camera Viewfinder** — Powered by CameraX with real-time GPU color-matrix film preview, tap-to-focus mechanical reticle, zoom (`1.0x`, `1.5x`, `2.0x`), exposure compensation (`EV -2..+2`), flash cycling, framing grids (`3x3`, `CROSS`), and aspect ratios (`4:3`, `1:1`, `3:2`, `9:16`).
- **9 Vintage Film Stocks**:
  - `BM-800` **Brutal Mono** — High-contrast silver gelatin B&W
  - `TX-400` **Tri-X 400** — Classic gritty street monochrome
  - `GD-200` **Gold 200** — Warm 90s amber consumer film
  - `PL-70` **Instant 70** — Faded creamy instant film
  - `SP-74` **Sepia 1974** — Archival warm darkroom toning
  - `CS-800` **Cine 800T** — Moody tungsten cinema stock
  - `XP-800` **X-Pro 800** — Punchy cross-processed slide look
  - `CY-1842` **Cyanotype** — Prussian blue darkroom blueprint
  - `FD-88` **Fade 1988** — Sun-bleached disposable camera look
- **Analog Effects Engine** — Procedural silver-halide film grain, optical lens vignette, chemical light leaks (`HALO`, `BURN`, `FLARE`, `PRISM`), hairline dust & scratches, retro LED quartz date stamp (`'94` or current date), and physical borders (`35MM` sprockets, `INSTANT`, and `PROOF` sheets).
- **Darkroom Lab Editor** — Import any photo using the zero-permission Android Photo Picker (`PickVisualMedia`) or re-develop any saved negative with live `RAW / PRINT` comparison.
- **Contact Sheet Roll** — Browse captures in a numbered 35mm darkroom contact sheet, inspect full analog lab spec sheets, export prints to `Pictures/KinoRaw`, and share via Android Sharesheet.

---

## Publishing a Direct-Download Release on GitHub

This repository includes an automated GitHub Actions workflow (`.github/workflows/release-apk.yml`) that **automatically builds the Android `.apk` and publishes it to GitHub Releases on every push to `main`** (no extra steps required).

1. Push this project to GitHub.
2. Wait ~2 minutes for the **Build & Release Android APK** workflow in the **Actions** tab to finish.
3. Open your repository's **Releases** page — **`KinoRaw-latest.apk`** is ready for anyone to download and install directly on Android.

### Creating a Numbered Version Release (Optional)
- **From GitHub Web UI:** Go to **Actions → Build & Release Android APK → Run workflow**, enter a version tag (e.g. `v1.0.0`), and click **Run workflow**.
- **From Git CLI:**
```bash
git tag v1.0.0
git push origin v1.0.0
```

### Optional: Signing with Your Own Play Store / Upload Keystore
The workflow works immediately out of the box with zero configuration. If you want releases signed with your own private release keystore, add these repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — Base64-encoded `.jks` keystore (`base64 -w 0 my-upload-key.jks`)
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Key password for alias `upload`

---

## Building Locally

```bash
# Clone the repository
git clone https://github.com/<your-username>/<your-repo>.git
cd <your-repo>

# Build an installable debug APK
./gradlew :app:assembleDebug
```

The APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Permissions & Privacy

- **`CAMERA`** — Used solely for the live viewfinder and capturing photos.
- **`VIBRATE`** — Tactile mechanical shutter feedback.
- **Zero storage read permissions** — Photo imports use the built-in Android Photo Picker, and all image processing runs 100% offline on-device.

---

## License

Released under the [MIT License](LICENSE).
