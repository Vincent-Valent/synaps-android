# SYNAPS Android (`v1.5.4`)

Native Android companion and FastFlag injector for Roblox (`com.roblox.client`).

## Features
- **Shizuku Mode (No Root):** Writes typed 13-prefix `ClientAppSettings.json` via `rikka.shizuku`, configures system FPS unlock properties (`debug.graphics.game_default_frame_rate.disabled`), and reloads Roblox cleanly.
- **Local `VpnService` Proxy & Telemetry Blocker:** On-device DNS filter (`10.215.173.1`) blocking Roblox & Backtrace telemetry domains with NXDOMAIN plus local `:8888` proxy. *(Use Proxy at your own risk.)*
- **13-Prefix Editor, Presets & Debloater:** Full support for `FFlag`, `DFFlag`, `SFFlag`, `FInt`, `DFInt`, `SFInt`, `FString`, `DFString`, `SFString`, `FLog`, `DFLog`, `FVariable`, `DFVariable`, JSON import/export, duplicate/telemetry debloating, and curated mobile presets.
- **Server Hopper & Community Packs:** Public/quiet server lookup with `roblox://experiences/start` deep-links, plus live Community Flag Pack sync from `synaps-web`.
- **Auto-Updates:** Built-in updater checks `synaps-web.vercel.app` (with public GitHub Releases fallback), verifies exact SHA-256 checksums, and launches the Android package installer (`FileProvider`).
- **Floating HUD & Touch Macros:** Draggable `SYSTEM_ALERT_WINDOW` pill for Silent Toggle FFlags (`Value A <-> B`) and optional `AccessibilityService` touch macros.

## Build Locally
Requires **JDK 17**, **Android SDK (API 34)**, and **Gradle 8.7** (`local.properties` pointing `sdk.dir` to your Android SDK):

```bash
gradle testDebugUnitTest assembleDebug
```
