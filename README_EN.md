<div align="right">

[🇷🇺 Русский](README.md) · [🇬🇧 English](README_EN.md)

</div>

<p align="center">
  <img src="docs/banner.png" alt="RyChump — ryNet Core × Chumpy UI" width="100%">
</p>

<h1 align="center">RyChump</h1>

<p align="center">
  <strong>Native ryNet Rust Core × Material 3 Expressive UI inspired by Chumpy</strong>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Version-1.0.3-brightgreen" alt="Version: 1.0.3">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Windows-10%2F11%20x64-0078D4?logo=windows&logoColor=white" alt="Windows 10/11 x64">
  <img src="https://img.shields.io/badge/Core-ryNet%20v1.21.1%20(Rust)-6FACED" alt="Core: ryNet v1.21.1">
  <img src="https://img.shields.io/badge/UI-Material%203%20Expressive-9C27B0" alt="UI: Material 3 Expressive">
  <img src="https://img.shields.io/badge/Creators-mikkikss%20%26%20Antigravity%20(Gemini)-8E75B2" alt="Creators: mikkikss & Google Antigravity (Gemini)">
  <img src="https://img.shields.io/badge/Package-io.github.mikkikss.rychump-informational" alt="Package ID">
  <a href="https://github.com/mikkikss/RyChump/releases"><img src="https://img.shields.io/badge/Download-Releases-success" alt="Releases"></a>
</p>

---

> [!NOTE]
> **Project Positioning & Attribution (Community Fusion)**  
> **RyChump** is an unofficial open-source community fusion that combines the native Rust core and routing engine of **[yzewe/ryNet](https://github.com/yzewe/ryNet)** (GPL-3.0) with a Material 3 Expressive interface inspired by **[ChumpyXray/Chumpy](https://github.com/ChumpyXray/Chumpy)** (MIT), along with connection speedups, bug fixes, and extensive UI customization.  
> It is not affiliated with or endorsed by the upstream authors and uses a separate `applicationId` (`io.github.mikkikss.rychump`), so it installs cleanly **side-by-side** with both official `ryNet` and `Chumpy`.

<p align="center">
  <img src="docs/preview.png" alt="RyChump UI Showcase" width="100%">
</p>

---

## Features

### Powered by ryNet Core
- **Native Rust core (`librynet.so` for `arm64-v8a` / `armeabi-v7a`)** — `VLESS`, `VMess`, `Trojan`, `Shadowsocks`, and `Hysteria2`.
- **Advanced Routing & RuleSets** — `Smart`, `Subscription`, `All traffic`, and `Rules only` modes; per-app split tunneling (whitelist or bypass), domain/category/IP rules, and "Via Server" overrides.
- **Smart Auto-Select & Server Chains** — automatic ping/latency-based server selection, whitelists, pinned servers, and two-hop chaining (`entry → exit`).
- **Anti-Censorship & Networking** — TLS fragmentation, FakeDNS, custom DNS & per-server DNS, custom MTU, Kill Switch, and local SOCKS5/HTTP proxy mode without system VPN.
- **System Integrations** — Quick Settings tile, home screen widget, Live Updates (Android 16+), diagnostics & logs, and encrypted config backups.

### Styled with Chumpy Material 3 Expressive
- **Themes & Accents** — System / Light / Dark / true-black AMOLED, dynamic Monet wallpaper colors, curated accent palette, and custom color picker.
- **Live Wallpapers** — custom photo or animated GIF backdrop with blur, dim tone/intensity, card opacity, pan/zoom, and grayscale-when-offline mode.
- **Flags, Stickers & Fonts** — Twemoji / system / globe flags, leading emoji stickers, built-in variable Inter font + custom `.ttf`/`.otf` font import, floating frosted navigation bar or classic full bar.
- **Traffic & Loss Analytics** — weekly traffic bar chart, live throughput graph, packet loss monitoring, and core logs.

### RyChump Enhancements & Customization
- **Faster Tunnel Startup** — cached DNS host resolution (`hosts.json`) with async refresh, 350 ms primary DNS timeouts, and immediate connection state with background verification/failover.
- **Unified Ping Everywhere** — defaults to **`Via server ×2`** (`Proxy ×2`), keeps Home live ping synchronized with the Servers tab, and lets pull-to-refresh (`WavyPullToRefresh`) ping all servers in the active subscription.
- **Flexible Server List, Sorting & Custom Captions** — keeps subscription groups enabled by default, lets you toggle **"Don't split into groups"** in Interface settings, pick the server order (`Subscription order`, `By ping`, `By name`), and customize the row caption (`From subscription`, `Protocol`, `Protocol & port`, `Port`, or `Nothing`) without exposing raw hostnames.
- **Full Label & Greeting Editor** — customize app brand title (defaults to `RyChump`), About subtitle, Home headline mode (`By time of day` with custom morning/afternoon/evening/night strings, `Custom`, or `Hide`), and all connection status labels.
- **Switchable Home Screen Style (`Chumpy ↔ ryNet`)** — toggle between the expressive Chumpy Home view and ryNet's grain-orb Home view with individual Home chip toggles (timer, ping, live speed `↓/↑`, loss, brand).
- **Signature Icon & Multi-Style Switcher** — defaults to the **RyChump** emblem (matching the banner) and lets you switch to **Chumpy** (4 variants), the original **ryNet** logo, or a custom gallery image via the `+` button, with automatic alpha-mask generation for the status bar tray & Quick Settings tile plus Home, About, notification, and widget support.
- **Standalone "Flag by exit IP"** — exposed directly in Interface settings and enabled by default.

---

## Architecture & Languages

This repository contains the **complete source code** for the native Rust core (`core/` from `yzewe/ryNet v1.21.1`), the Android Kotlin client (`app/`), and the native Windows C++ / Qt 6 / QML desktop client styled after Chumpy (`desktop-qt/`):

- **Android (`app/`)** — Material 3 Expressive UI inspired by Chumpy + `librynet.so`.
- **Windows (`desktop-qt/`)** — Qt 6 Quick / QML client (`RyChump.exe` + `rynet-core.exe` + `wintun.dll`) featuring the expressive Chumpy Home (`WavyConnectButton`, time-of-day greeting, live throughput `↓ / ↑`, `Chumpy ↔ ryNet` toggle), live wallpapers (static images & animated GIF), dedicated `Statistics` graph tab, Inter font, isolated `%APPDATA%\RyChump` storage, and automated GitHub Actions builds.

| Language | Share | Size | Scope |
| :--- | :---: | :---: | :--- |
| **Rust** | **~57.4%** | ~2.77 MB | `core/` (`yzewe/ryNet v1.21.1`) — native VPN core `librynet.so` (`VLESS`, `VMess`, `Trojan`, `Shadowsocks`, `Hysteria2`, TUN, routing) |
| **Kotlin** | **~42.2%** | ~2.04 MB | `app/` (193 `.kt` + 3 `.kts` files) — `ryNet` Android engine (~1.50 MB) and ported `Chumpy` UI sources (`ui/chumpy/`, 36 files, ~542 KB) |
| **PowerShell** | **~0.2%** | ~11 KB | `scripts/publish.ps1` — automated testing, release APK signing, Git push, and GitHub Release publishing |
| **Shell / C / Go** | **~0.1%** | ~4.8 KB | `core/build-android.sh` and small native build/FFI helpers |

*(Non-code assets such as XML drawables/resources, `.webp` flags, `.ttf` Inter fonts, and `.png` showcase images are excluded from programming language shares.)*

---

## Installation

1. Download the latest signed `RyChump-*.apk` from [**Releases**](https://github.com/mikkikss/RyChump/releases).
2. Allow installation from unknown sources if prompted.
3. Because RyChump uses `io.github.mikkikss.rychump`, it installs **alongside** official `ryNet` and `Chumpy`.

---

## Building from Source

Requires **JDK 21** and **Android SDK** (`compileSdk 37`). The full Rust core sources are bundled right inside [`core/`](core) (from `yzewe/ryNet` tag `v1.21.1`):

1. With **Rust** and **Android NDK** installed, Gradle automatically builds `librynet.so` from `core/` during compilation (pass `-PrebuildCore` to force a rebuild). Alternatively, place prebuilt `librynet.so` libraries at:
   - `app/src/main/jniLibs/arm64-v8a/librynet.so`
   - `app/src/main/jniLibs/armeabi-v7a/librynet.so`
2. Build the release APK:
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Find the output APK under `app/build/outputs/apk/release/`.

To automate testing, release APK signing, Git push, and GitHub Release publishing via `git` and `gh`:
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\publish.ps1
```

---

## Creators & Credits

- **RyChump Creators:** [**mikkikss**](https://github.com/mikkikss) & **Google Antigravity (Gemini)**
- **Core & VPN Engine:** [**yzewe/ryNet**](https://github.com/yzewe/ryNet) — licensed under **GNU GPL v3.0 or later**
- **Material 3 Expressive UI:** [**ChumpyXray/Chumpy**](https://github.com/ChumpyXray/Chumpy) (by **Miho**) — licensed under **MIT**

See [LICENSE](LICENSE) and [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) for full license texts and notices.
