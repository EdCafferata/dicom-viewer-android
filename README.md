# Dicom Viewer (Android)

🔒 Laatste security check: 2026-12-11 21:02 CET

[![Get it on Google Play](https://img.shields.io/badge/Google%20Play-live%20🟢-brightgreen)](https://play.google.com/store/apps/details?id=info.cafferata.dicomviewer)

Android port of [Dicom Viewer by The IT Crowd](https://github.com/EdCafferata/DICOM-player), a free native medical DICOM image viewer — series navigator, Window/Level presets, cine playback for multi-frame studies (e.g. cardiac angiography), and frame export.

🟢 **Live on Google Play** since 29 November 2026 (1.1.0, vc5): https://play.google.com/store/apps/details?id=info.cafferata.dicomviewer

Native Kotlin + Jetpack Compose, not a cross-platform framework — the DICOM parser (file meta header, explicit/implicit VR, raw and JPEG/JPEG-Lossless pixel data) is a 1:1 port of the iOS app's own hand-written parser, not a third-party DICOM library.

## Status

**Working:**
- DICOM file parsing: explicit/implicit VR, raw and encapsulated (JPEG, JPEG Lossless/SOF3) pixel data, multi-frame series
- Series navigator — groups files by Series Instance UID, header-only parse so a whole folder groups quickly
- Viewer: pinch-to-zoom/pan, cine playback with adjustable FPS, frame slider, frame export (PNG/JPEG) via share sheet
- Window/Level presets (Abdomen/Long/Bot/Hersenen) for raw grayscale pixel data, re-windowed from the original raw samples via Rescale Slope/Intercept — not available for JPEG-compressed or color images, same limitation as iOS
- Bundled demo DICOM files (cardiac angiography) for trying the app without importing your own scan
- Import via the system document picker (SAF), recent-files tracking, delete

**New in 1.1.0 (vc5), same as iOS 2.2:**
- New look (dark, glass-style controls) with tabs Scans · Learn · About
- Thumbnails per scan (cached in cacheDir/thumbs), short titles for the sample studies
- Viewer: preset chips, invert contrast, measuring in mm from Pixel Spacing (0028,0030) or Imager Pixel Spacing (0018,1164), info sheet with export
- Learn screen (Window/Level, scan types, viewer tips) and About screen (privacy, tips, links)
- Tablets (≥ 840 dp wide): scan list and viewer side by side
- Tip jar also opens by itself on every 50th launch, only for people who never tipped, with "don't show again"
- 12 languages (en, nl, de, fr, es, it, pt, ja, ko, zh-Hans, ru, hi). The strings are generated from the iOS String Catalog: `python3 tools/gen_strings_from_ios.py ../DICOM-player/Resources/Localizable.xcstrings app/src/main/res`

**Tip jar:** implemented via Google Play Billing (the Android equivalent of the iOS StoreKit 2 flow) — the optional tip jar, its "don't show again" option and the every-50th-launch prompt are wired up (`billing.TipStore`). The app is published on Google Play.

## Requirements

- JDK 17+ (project built and tested with Homebrew's `openjdk@21`)
- Android SDK, compileSdk 36, minSdk 26
- Gradle 9.6.1+ (via the included wrapper)

## Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools   # or your own SDK path
./gradlew assembleDebug
```

The debug APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## Licence

GPL-3.0 — see [LICENSE](LICENSE), same as the iOS app.
