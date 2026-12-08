# SlimDroid

Standalone Android Debloater built with **Kotlin** and **Jetpack Compose (Material 3)** supporting **Shizuku**, **Direct Root (`su`)**, and **PC ADB** workflows.

## Features

- **Multi-Backend Privileged Execution**:
  - **Shizuku** (Wireless Debugging / ADB mode or Shizuku Root mode via `rikka.shizuku:api` & `provider`).
  - **Direct Root (`su`)** execution with POSIX-safe argument quoting.
  - **PC ADB Companion** mode: browse visible apps, inspect risk ratings, and copy single-app or batch `adb shell` commands (`pm uninstall -k --user 0`, `pm disable-user --user 0`, `cmd package install-existing --user 0` + `pm enable --user 0`).
- **Universal Android Debloater (UAD-ng) Catalog**:
  - Fetches `uad_lists.json` directly from [Universal-Debloater-Alliance/universal-android-debloater-next-generation](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation).
  - Conditional HTTP downloads using `ETag` / `If-None-Match` (`304 Not Modified`), 16 MiB size cap, local cache, and memoized parsing.
  - Displays risk classifications (`Recommended`, `Advanced`, `Expert`, `Unsafe`), categories (`Google`, `OEM`, `Carrier`, `Partner`, `AOSP/System`), and full package descriptions.
- **Safety Guardrails (`DebloatProtection`)**:
  - Automatically protects critical packages: `android`, `com.android.systemui`, Shizuku packages, the app itself, active Home launcher, default and enabled IME keyboards, default Dialer, default SMS app, UID `< 10000`, `FLAG_PERSISTENT` apps, critical `sharedUserId` packages, and `Unsafe`-classified packages.
- **Full Package Lifecycle & Archive Inspection**:
  - Discovers active, disabled, and uninstalled-for-user-0 packages (`pm list packages -f -u`, `-d`, `-s -u`).
  - Reads metadata and icons of removed system packages directly from their APK archive paths with locale-aware caching and an LRU icon cache (150 entries).
  - Single and multi-select batch **Disable**, **Remove**, and **Restore**.
  - Tracks modified packages locally (`DebloatStore`) with one-tap **Restore All**.
  - **APK Backup**: exports single or split APKs into `Downloads/SlimDroid/`.
- **Bilingual UI**: English and Spanish (`values-es`).

## Requirements

- **Android 7.0 (API 24)+**
- For on-device actions: **Shizuku** (started via Wireless Debugging on Android 11+ or via PC ADB) **or** **Root (`su`)**.
- Without Shizuku/Root: use the built-in **ADB Script** dialog to copy commands and run them from a computer.

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## License & Attribution

- Licensed under **GNU General Public License v3.0** (see `LICENSE`).
- Package metadata and removal safety recommendations are fetched dynamically from the open-source **Universal Android Debloater Next Generation (UAD-ng)** database.
