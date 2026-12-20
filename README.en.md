<p align="center">
  <img src="assets/slimdroid-icon.png" alt="SlimDroid" width="96" />
</p>

# DroidForge *(formerly SlimDroid)*

> **Language / Idioma:** [🇪🇸 Español](README.md) | **🇬🇧 English**

Complete **Android System Toolbox** (**79+ tools · 100% On-Demand / Zero-Background Edition**) redesigned with **Material 3 Expressive (Google Stitch)**, native hardware-accelerated Java `Canvas` gauges/charts/sensors/loupe, **Biometric/PIN App Lock**, **Pinned Favorites & Recents**, **On-Demand Privacy Auditor (Camera/Mic/GPS/Clipboard)**, **Pre-Install APK Security & ABI Scanner**, **Ephemeral LAN PC Web Panel (6-digit PIN, auto-stops on exit)**, **Zero-Background Battery & Thermal History (`batterystats`)**, **Storage MB/s + Mic dB + Haptics Lab**, **System Error Doctor (with foreground-only live watch)**, **Rule Automation Engine (If-X-Then-Y)**, **1-Tap System Health Score (0–100)**, **System Snapshot & Diff Revert**, **Hidden Settings Hub (100% offline)**, **1-Tap Private DNS**, **DevTools Pro Suite**, **SHA-256 Verified OTA**, and a unified **Shizuku (ADB / Root)**, **Direct Root (`su`)**, and **PC ADB** engine.

[![Latest Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Download%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![License GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

## Download & Install

1. Download the signed **`DroidForge-v5.1.1-release.apk`** from [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Install on Android 7.0+ (API 24+). *(Keeps the same `applicationId` and V3 keystore as SlimDroid `v2.0.1`+, so in-app OTA updates seamlessly preserve all your settings).*
3. **Bilingual (Español / English):** Follows Android's language automatically or switches instantly in **Settings → App Language**.

## Complete Feature Suite (79+ Tools · Zero-Background)

### Main Tabs (Scrollable Material 3 Floating Dock + Global Search)
- **Home**: Live telemetry cockpit (free RAM, Battery %/°C, Free Storage, Display Hz/DPI), quick-action toggles (Caffeine, AOD, Game, RAM, SystemUI, Rotation), Animation Scales with **live preview**, direct numeric DPI input, and **Pro Quick Access** cards (No-VPN Firewall, Auto-Start, APK Inspector, Live Logcat).
- **Maintenance**: 1-tap **Quick Clean**, **Deep RAM Analyzer (`dumpsys meminfo`)**, **Storage & Heavy Files Analyzer (>20 MB & old APKs)**, **Boot Auto-Start Manager (`BOOT_COMPLETED`)**, **Scheduled Maintenance**, cache trim, and **WhatsApp Cleaner**.
- **System Meter**: **Live Java `Canvas` Multi-Series Telemetry Chart (CPU/Battery/RAM)** + customizable floating HUD (persisted drag position, opacity, text size, **click-through** game mode & screen-off pause) with **9 live metrics (including Live Network Speed ↓/↑ KB/s · MB/s)**.
- **Developer**: DevTools Pro launchpad (**Live Logcat**, **Interactive Wireframe UI Layout Inspector + XML export**, **9x Screen Color Picker**, **Floating Grid Guides, Ruler & Font Measurer**, **Universal Screen Text Copy**, **JSON/Hash/Multiline/getprop Lab**, **Intent & Deep Link Tester**, and **Hidden Settings Hub**), plus 18+ instant toggles (GPU Overdraw, 4x MSAA, Strict Mode, Stay Awake, Running Services & SystemUI Tuner).
- **Tools**: 8 Material 3 Expressive categories, **Hidden Settings Hub (48+ AOSP/MIUI/HyperOS/Samsung/OnePlus/Snapdragon/MTK secret menus + `com.android.settings` crawler + favorites + Home Screen pins)**, **1-Tap Private DNS (AdGuard/Cloudflare/Quad9/Mullvad/NextDNS)**, **Speaker Water-Eject (165–420 Hz) + OLED & Multi-Touch Tester**, **batch-accelerated Multi-User UAD-ng Debloater with Force Remove & automatic APK backup**, **No-VPN Firewall**, **App/Manifest/DEX Inspector**, and **Definitive High-Volume Warning Bypass (`audio_safe_volume_state=2` + CSD + auto-reapply on boot)**.
- **Battery**: Native Java 270° animated circular arc gauge, live electrical telemetry (Temperature, Current mA, Voltage & Power in Watts), charge alerts, Doze/Saver presets, Doze Whitelist with visual app picker, and Alarm Revealer.
- **Shell**: Cyber-console Terminal with native Java header, `EXIT` badge, **recent command history**, System Profiles + power-aware Foreground Watcher, and Notification Hub.
- **Extras**: **Home Screen Widget**, **12 Quick Settings Tiles (including Layout Bounds & Grid Guides)**, **Auto-Start on Boot**, and **Visual App Pickers** for per-app Hz & DPI.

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
   - **1-Tap Private DNS (DoT)** · **No-VPN Firewall** · **Hotspot Manager** · **Wi-Fi Analyzer** (live dBm scanner, 2.4/5/6 GHz bands, channel congestion, **offline OUI router vendor lookup**, and **passive read-only Evil Twin / Rogue AP audit**) · **Wi-Fi Password Manager + QR** · **NFC Tools** (UID/NDEF reader & Text/URL writer).
8. **Quick System Tweaks (6 instant controls + Developer + Backup)**:
   - **Lock Screen Rotation (0°/90°/180°/270°)** · **Disable Keyboard Animations** · **Disable Rotation Suggestion** · **Remove High Volume Warning** · **Restart System UI** · **Reset Rotation** · **All Developer Options** · **JSON Backup & Built-in GitHub Releases Updater**.

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```

For a signed release build, provide `SLIMDROID_KEYSTORE_*` environment variables or a gitignored `keystore.properties` file and run `./gradlew assembleRelease`.

## License

Licensed under **GNU General Public License v3.0** (see [`LICENSE`](LICENSE)).
