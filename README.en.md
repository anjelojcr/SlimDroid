<p align="center">
  <img src="assets/slimdroid-icon.png" alt="SlimDroid" width="96" />
</p>

# SlimDroid

> **Language / Idioma:** [🇪🇸 Español](README.md) | **🇬🇧 English**

Complete **Android System Toolbox** (50+ tools) featuring a **Material 3 Expressive** UI, real cached app icons, Home Screen Widget, interactive charts, and a unified batch-optimized **Shizuku (ADB / Root)**, **Direct Root (`su`)**, and **PC ADB** engine.

[![Latest Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Download%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![License GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

## Download & Install

1. Download the signed **`SlimDroid-v3.3.0-release.apk`** from [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Install on Android 7.0+ (API 24+). *(If you already have `v2.0.1`+ installed, update directly inside SlimDroid using the built-in updater).*
3. **Bilingual (Español / English):** Follows Android's language automatically or switches instantly in **Settings → App Language**.

## Complete Feature Suite (50+ Tools)

### Main Tabs (Scrollable Material 3 Floating Dock)
- **Home**: Live device telemetry (free RAM, Battery %/°C, Hz & DPI), quick-action icon grid (Caffeine, AOD, Game, RAM, SystemUI, Rotation), Animation Scales with **live interactive speed preview**, and Display Width (DPI).
- **Maintenance**: 1-tap **Quick Clean**, **Deep RAM Analyzer (`dumpsys meminfo`)** with native Java segmented gauge (`Kernel/ZRAM`, `System`, `Apps`, `Cache`, `Free`) and per-app MB ranking, **Scheduled Maintenance**, **Also refresh media library**, **Clear cache**, **Close background apps**, **Exclusions list**, and **WhatsApp Cleaner**.
- **System Meter**: Customizable floating HUD (persisted drag position, opacity, text size, **click-through** game mode & automatic screen-off pause) with 8 live metrics: **FPS**, **CPU Freq/Temp**, **GPU Freq**, **RAM**, and **Battery (%/°C/mA)**.
- **Developer**: *Developer Options* (**USB Debugging**, **Wireless Debugging**, **Sensors Off**), *Apps* (**Don't keep activities**, **Background process limit**), and *Input & Drawing* (**Show taps**, **Pointer location**, **Layout bounds**, **GPU Profile**, **Force RTL**).
- **Tools**: 8 color-coded categories with real icons, instant search, **full-screen UAD-ng Debloater** (risk/state/group filters & **JSON Preset Export/Import**), **App Freezer (Hail/IceBox)** with auto-refreeze home shortcuts, and **Live Process Monitor (CPU/RAM)**.
- **Battery**: Native Java 270° animated circular arc gauge, live electrical telemetry (Temperature, Current mA, Voltage & Power in Watts), charge alerts, Doze/Saver presets, Doze Whitelist with visual app picker, and Alarm Revealer.
- **Shell**: Cyber-console Terminal with native Java header, `EXIT` badge, **recent command history**, System Profiles + power-aware Foreground Watcher, and Notification Hub.
- **Extras**: **Home Screen Widget** (live RAM/Battery & 1-tap Quick Clean), **10 custom Quick Settings Tile icons**, **Auto-Start on Boot**, and **Visual App Pickers** for per-app Hz & DPI.

### Tools Categories
1. **Apps (9)**:
   - **Activity Manager** · **App Compiler (ART)** · **Debloater (UAD-ng)** · **Auto Permission Disabler** · **Auto Force-Stop** · **App Standby Buckets** · **Activity History (usage charts)** · **Data Limits (NetPolicy)** · **App Operations (AppOps)**.
2. **APK Tools (3)**:
   - **APK Icon Changer** (adaptive icon preview, pinned home shortcut & icon-patched APK export) · **APK Extractor** · **Shell APK Installer** (`stdin`-piped for Shizuku & Root).
3. **Shortcuts & Automation (9)**:
   - **Shortcuts** · **Screenshot Actions** · **Live Updates (Live Activity floating overlay)** · **OTP Auto-Copier** · **Save to Device** (universal `*/*` Share Sheet + SAF folder) · **Button Remapper** · **Link Cleaner** · **WhatsApp Cleaner** · **Notification Hub**.
4. **System UI (6)**:
   - **Status Bar Icon Manager (41 slots)** · **Settings Database Editor (`System` / `Secure` / `Global`)** · **System Colors (Monet)** · **Quick Settings Tiles (10 QS Tiles)** · **Carrier Name** · **Alarm Revealer**.
5. **Display & Performance (7)**:
   - **HWUI Tweaks** · **Graphics API Override (per-app ANGLE)** · **Per-App Threading (`taskset`/`renice`)** · **Refresh Rate (Hz)** · **Per-App DPI Width** · **Game Mode** · **System Meter & RAM (floating overlay)**.
6. **Device (1)**:
   - **Device Check**: SoC, SELinux, Root/Shizuku, Treble, A/B, RAM/storage gauges, sensors, and **interactive hardware tests** (fullscreen dead-pixel tester, vibration & torch).
7. **Connectivity (4)**:
   - **Hotspot Manager** · **Wi-Fi Analyzer** (live dBm scanner, 2.4/5/6 GHz bands & channel congestion) · **Wi-Fi Password Manager + QR** · **NFC Tools** (UID/NDEF reader & Text/URL writer).
8. **Quick System Tweaks (6 instant controls + Developer + Backup)**:
   - **Lock Screen Rotation (0°/90°/180°/270°)** · **Disable Keyboard Animations** · **Disable Rotation Suggestion** · **Remove High Volume Warning** · **Restart System UI** · **Reset Rotation** · **All Developer Options** · **JSON Backup & Built-in GitHub Releases Updater**.

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```

For a signed release build, provide `SLIMDROID_KEYSTORE_*` environment variables or a gitignored `keystore.properties` file and run `./gradlew assembleRelease`.

## License

Licensed under **GNU General Public License v3.0** (see [`LICENSE`](LICENSE)).
