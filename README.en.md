# SlimDroid

> **Language / Idioma:** [🇪🇸 Español](README.md) | **🇬🇧 English**

Complete **Android System Toolbox** built with **Kotlin** and **Jetpack Compose (Material 3)**, powered by a unified **Shizuku (ADB / Root)**, **Direct Root (`su`)**, and **PC ADB** execution engine.

[![Latest Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Download%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![License GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

## Download & Install

1. Download the signed **`SlimDroid-vX.Y.Z-release.apk`** from [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Install on Android 7.0+ (API 24+).
3. **Built-in Updater:** Once installed, SlimDroid automatically checks GitHub Releases and lets you download and install updates straight inside the app (via Android Package Installer or 1-tap silent install with Shizuku/Root).
4. **Bilingual UI (Español / English):** Follows your Android system language automatically and also includes an in-app language picker in **Settings → App Language** (`System / Español / English`).

## Feature Suites (32+ Tools)

### 1. Home, Display & Visuals
- **Animation Scales Controller**: Window, Transition, and Animator Duration scales with exact sliders, quick presets (`0x`–`2x`), and custom saved presets.
- **Display Width (DPI)**: Smallest width (`dp`) calculator, `wm density` applier, reset, and saved width presets.
- **Refresh Rate Manager**: Lock supported Hz (min/peak), adaptive reset, and per-app refresh rate rules.
- **Per-App Display Width (DPI)**: Custom smallest width per application.
- **Status Bar Icons Manager**: Hide/show all 41 Android `icon_blacklist` status bar slots.
- **System Colors (Monet)**: Android 12+ custom hex accent palette, 7 Material You palette styles, contrast slider, dark mode switcher, and baseline restore.
- **Quick Controls**: Always-On Display (`doze_always_on`), Caffeine wake-lock, RAM Boost, and SystemUI restart.

### 2. Debloater & App Management
- **UAD-ng Debloater**: Remote `uad_lists.json` catalog with `ETag`/`If-None-Match` conditional sync, risk & group ratings, system protection guardrails (Launcher, IMEs, Dialer, SMS, UID `< 10000`, `FLAG_PERSISTENT`, critical `sharedUserId`, `Unsafe`), single/batch Disable/Remove/Restore, Restore All, archive icon/metadata inspection for removed apps, APK backup, and ADB script export.
- **APK Extractor**: Extract single `.apk` or split `.apks` bundles to `Downloads/SlimDroid/Extracted/`.
- **Shell APK Installer**: Silent install single `.apk` or split `.apks`/`.zip` bundles via stdin-piped `pm install-create/write/commit` (works cleanly with Shizuku ADB & Root) supporting `-r`, `-d`, `-g`, and `--bypass-low-target-sdk-block`.
- **Permissions Manager**: Inspect & toggle dangerous runtime permissions (`pm grant`/`revoke`), re-grant revoked history, and configure Auto-Permission Revoke rules.
- **Auto Force-Stop & Exclusions**: Track background apps to kill, batch close non-excluded apps, and manage exclusions.
- **Activity Launcher**: Inspect all exported and hidden activities of any package and launch them directly (`am start -n`).

### 3. Performance & Gaming
- **Compile Booster (ART / `dex2oat`)**: Compile individual or all packages (`speed-profile`, `speed`, `everything`, `quicken`, `verify`, `reset`).
- **System Meter & RAM Optimizer**: Live RAM, CPU core frequencies, peak thermal sensor, `am kill-all` + `pm trim-caches`, and a floating live FPS/RAM/CPU overlay (`FpsOverlayService`).
- **Game Mode**: Locks max refresh rate, sets 96 MB HWUI texture cache, limits background processes, disables auto-sync, boosts RAM, and cleanly restores prior values on exit.
- **Graphics & HWUI Tweaks**: SkiaGL / SkiaVulkan renderer selector, texture cache size, SurfaceFlinger disable HW overlays (`txn 1008`), dirty regions, GPU overdraw, and per-app ANGLE driver overrides.
- **App Threading (CPU)**: CPU cluster topology viewer + `taskset` affinity pinning and `renice` priority boost.

### 4. Battery & Power
- **Battery & Doze Tweaks**: Doze (`device_idle_constants`) and Battery Saver (`battery_saver_constants`) presets, Force/Unforce Deep Doze, Fixed Performance Mode, and 10 power policy switches.
- **Battery Health & Alerts**: Voltage, current (mA), temperature (°C), health, charge counter, cycle count, Deep Doze state, and low/high charge threshold notifications (`BatteryAlertService`).
- **Doze Whitelist**: Inspect and add/remove packages from `dumpsys deviceidle whitelist`.
- **Alarm Revealer**: Inspect next alarm clock and scheduled `dumpsys alarm` wakeups.

### 5. Developer Options, Shell Terminal & System
- **Developer Options**: 15+ instant toggles (USB/Wireless ADB, Don't Keep Activities, Background Process Limit, Show Touches, Pointer Location, Layout Bounds, GPU Profile Bars, Force RTL, Clock Seconds, IME Animations, Rotation Suggestions, Safe Volume Warning, Sensors Off).
- **Privileged Shell Terminal**: Interactive Shizuku/Root shell console with output viewer, quick command suggestions, and saved Terminal Presets.
- **System Reset Manager**: One-tap revert of display, HWUI, Doze, developer, and permission modifications back to stock Android defaults.

### 6. Network & Utilities
- **Wi-Fi Passwords & QR**: View saved Wi-Fi networks & passwords (Root/Shizuku) and render scannable `WIFI:` QR codes.
- **Hotspot Manager**: Connected ARP client scanner (`ip neigh`) and `dumpsys tethering` diagnostics.
- **Carrier & SIM Info**: Operator diagnostics and carrier label preference.
- **WhatsApp Media Cleaner**: Scan and selectively clean WhatsApp & WhatsApp Business media folders.
- **Link Cleaner**: Strip tracking parameters (`utm_*`, `fbclid`, `gclid`, `si`, `igshid`, etc.), unwrap short-link redirects, and integrate directly with the Android Share Sheet (`ShareActionsActivity`).
- **OTP Auto-Copier**: Automatically extract 2FA/OTP codes from incoming notifications and copy them to clipboard.
- **Screenshot Actions**: Capture (`screencap`), browse, share, and delete recent screenshots.

### 7. Automation, Notifications, Quick Settings Tiles & Backup
- **System Profiles & Foreground Auto-Actions**: Combine animations, DPI, refresh rate, Doze, dark mode, and shell scripts into 1-tap profiles + `ForegroundAppWatcherService` for per-app automation.
- **Notification Hub**: `SlimNotificationListenerService` with custom rules (Wake Screen, Full-Screen Color Flash, Camera Torch Flash, Auto-Dismiss) and local notification log.
- **Button Remapper**: Power/Volume trigger actions (Torch, Screenshot, Kill Foreground App, Media Play/Pause, Restart SystemUI, Custom Shell).
- **10 Quick Settings Tiles**: Caffeine, Always-On Display, Game Mode, Restart SystemUI, Screenshot, Sound Mode, Animation Preset, Display Width, System Profile, and Quick Shell.
- **Backup & Restore**: Export/import all SlimDroid settings, presets, profiles, rules, and debloat history as JSON.
- **Built-in GitHub Releases Updater**: Checks `releases/latest` automatically on startup and on demand from the top bar or Settings, displays release notes and file size, downloads the latest signed APK with live progress, and installs directly via Android's Package Installer (`FileProvider`) or silently in one tap using Shizuku/Root.

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```

For a signed release build, provide your keystore via environment variables or a gitignored local `keystore.properties` file:

```bash
SLIMDROID_KEYSTORE_PATH=slimdroid-release.jks \
SLIMDROID_KEYSTORE_PASSWORD=... \
SLIMDROID_KEY_ALIAS=slimdroid \
SLIMDROID_KEY_PASSWORD=... \
./gradlew assembleRelease
```

## License

Licensed under **GNU General Public License v3.0** (see [`LICENSE`](LICENSE)).
Package debloat ratings are fetched dynamically from the open-source [Universal Android Debloater Next Generation (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation) catalog.
