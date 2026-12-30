<div align="center">

<img src="docs/media/hero-banner.png" alt="Ad Skipper — Liquid Glass YouTube Ad & Shorts Guard for Redmi HyperOS" width="100%" />

<br />
<br />

# Ad Skipper

**Liquid Glass YouTube Ad Muter, Auto-Skipper & Shorts Blocker for Redmi / HyperOS**

[![Platform](https://img.shields.io/badge/Android-8.0%20--%2017%20(API%2026%E2%80%9337)-34D399?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![HyperOS](https://img.shields.io/badge/HyperOS-China%20%26%20Global%20ROM-22D3EE?style=for-the-badge&logo=xiaomi&logoColor=white)](#redmi--hyperos-china-rom-setup-guide)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-8B5CF6?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Liquid%20Glass%20Compose-3B82F6?style=for-the-badge&logo=jetpackcompose&logoColor=white)](#screenshots)
[![Privacy](https://img.shields.io/badge/Network-100%25%20Offline-10B981?style=for-the-badge&logo=shield&logoColor=white)](#privacy--zero-network-guarantee)
[![License](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

<p>
  <a href="#live-demo"><strong>Live Demo</strong></a> ·
  <a href="#screenshots"><strong>Screenshots</strong></a> ·
  <a href="#features"><strong>Features</strong></a> ·
  <a href="#redmi--hyperos-china-rom-setup-guide"><strong>HyperOS Setup</strong></a> ·
  <a href="#architecture"><strong>Architecture</strong></a> ·
  <a href="../../releases/latest"><strong>Download APK</strong></a>
</p>

</div>

---

## Live Demo

See how **Ad Skipper** automatically silences YouTube ads, taps **Skip** once available, restores your audio seamlessly, and blocks YouTube Shorts with **No Shorts** mode:

<div align="center">
  <img src="docs/media/ad-skipper-demo.gif" alt="Ad Skipper Live Demo — Auto-Mute, Auto-Skip, Audio Restore, and No Shorts Blocker" width="760" />
</div>

---

## Screenshots

Designed from the ground up with a dark-first **Liquid Glass** aesthetic (`RenderEffect` blur, drifting aurora light canvas, directional specular rim highlights, and spring-animated glass controls) tailored for AMOLED displays like the **Redmi Note 15 Pro+**.

<div align="center">
<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/media/screen-dashboard.png" alt="Ad Skipper Liquid Glass Dashboard" width="260" />
      <br />
      <strong>Liquid Glass Dashboard</strong>
      <br />
      <sub>Live status orb, 2×2 stats, No Shorts &amp; Skip Delay</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/media/screen-hyperos-setup.png" alt="Redmi HyperOS China ROM Setup Checklist and Developer Footer" width="260" />
      <br />
      <strong>HyperOS Setup &amp; Credits</strong>
      <br />
      <sub>One-tap Restricted Settings, 自启动 &amp; 无限制 shortcuts</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/media/screen-diagnostics.png" alt="Live Activity Log Diagnostics Sheet" width="260" />
      <br />
      <strong>Live Activity Log</strong>
      <br />
      <sub>Real-time 20-event detection &amp; audio audit trail</sub>
    </td>
  </tr>
</table>
</div>

---

## Features

| Feature | How It Works |
| :--- | :--- |
| 🔇 **Smart Auto-Mute** | Instantly mutes `STREAM_MUSIC` when a YouTube video ad begins and restores audio automatically after the ad ends (`400 ms` anti-flicker debounce), when you leave YouTube, or when you lock your screen. Never unmutes a phone you already muted yourself. |
| ⏭️ **Auto-Skip + Gesture Fallback** | Hybrid detector combining YouTube view resource IDs (`skip_ad_button`, `modern_skip_ad_text`, `ad_progress_text`, etc.) with English & Chinese labels (`Skip`, `Skip Ad`, `跳过`, `跳过广告`). Waits your chosen delay (`0 ms`–`2000 ms`), triggers `ACTION_CLICK`, and falls back to a coordinate `dispatchGesture` tap if YouTube ignores accessibility clicks. |
| 🚫 **No Shorts Mode** | The millisecond YouTube opens the Shorts player (`reel_player_page_container` / `reel_watch_player`), Ad Skipper exits immediately (clicks the **Home** tab or sends `GLOBAL_ACTION_BACK`) with cooldown & burst protection so it never accidentally closes YouTube. |
| ⬆️ **Auto-Swipe Shorts Ads** | When *No Shorts* is turned off, optionally detects sponsored Shorts ads and swipes up automatically with a `2500 ms` cooldown. |
| 🧊 **Liquid Glass UI** | Edge-to-edge AMOLED interface with animated obsidian-aurora backdrop, frosted glass surfaces, specular borders, tactile spring switches, live 2×2 counters, and a 20-event Diagnostics sheet. |
| 📱 **HyperOS China ROM Ready** | Built-in setup checklist with safe multi-fallback deep links into Xiaomi Security Center (`自启动`), Battery Saver (`无限制`), App Info (for Restricted Settings), and Accessibility Settings. |
| 🛡️ **100% Offline & Zero Root** | Works on stock unrooted phones without patching YouTube, and declares **zero network permissions**. |

---

## Redmi / HyperOS China ROM Setup Guide

> **Download:** Grab **`AdSkipper-v1.0.apk`** from the [**Latest Release**](../../releases/latest) page and install it on your phone.

HyperOS Chinese ROM applies strict security and battery rules to sideloaded apps. Open **Ad Skipper** and complete the built-in 5-step checklist (each step has a one-tap shortcut button inside the app):

| Step | Setting | English Path | HyperOS Chinese ROM Label |
| :---: | :--- | :--- | :--- |
| **1** | **Allow Restricted Settings** | App Info → tap **⋮** (top-right) → **Allow restricted settings** | 应用信息 → 右上角 **⋮** → **允许受限设置** |
| **2** | **Accessibility Service** | Accessibility → Downloaded Apps → **Ad Skipper** → **ON** | 无障碍 → 已下载的应用 → **Ad Skipper** → **开启** |
| **3** | **Autostart** | Security → Permissions → Autostart → enable **Ad Skipper** | 手机管家 → 权限管理 → **自启动** → 开启 |
| **4** | **Battery Saver** | Battery Saver → **Ad Skipper** → **No restrictions** | 省电策略 → **Ad Skipper** → **无限制** |
| **5** | **Lock in Recents** | Open Recent Apps → long-press **Ad Skipper** → tap **Lock** 🔒 | 最近任务 → 长按 **Ad Skipper** → 点击**锁定** 🔒 |

---

## Architecture

Core classification and timing logic are written in pure Kotlin (completely decoupled from Android framework classes) so every edge case is verified with fast JVM unit tests.

```mermaid
flowchart LR
    YT["YouTube App\n(com.google.android.youtube)"] --> SVC["AdSkipperAccessibilityService\n(150ms throttle + 350ms ad watchdog)"]
    SVC --> SNAP["NodeSnapshotter\n(Safe tree capture)"]
    SNAP --> ANALYZER["YouTubeNodeAnalyzer\n(IDs + EN/ZH cues + Shorts)"]
    ANALYZER --> FSM["AdActionStateMachine\n(Mute debounce, delay, fallback, No Shorts)"]
    FSM --> AUDIO["AudioController\n(Respects user mute + screen-off restore)"]
    FSM --> GESTURE["Click / Gesture / Home Exit\n(ACTION_CLICK + dispatchGesture)"]
    REPO["SettingsRepository\n(Jetpack DataStore)"] <--> SVC
    REPO <--> UI["Liquid Glass Compose UI\n(Dashboard + HyperOS Checklist + Logs)"]
    MON["RuntimeMonitor\n(StateFlow + 20-event ring buffer)"] --> UI
    SVC --> MON
```

### Key Packages
- `engine/YouTubeNodeAnalyzer.kt` — Pure hybrid detector with title/comment anti-false-positive guards.
- `engine/AdActionStateMachine.kt` — Pure mute/unmute, skip delay, gesture fallback, *No Shorts*, and Shorts-ad swipe coordinator.
- `service/AdSkipperAccessibilityService.kt` — Scoped strictly to `com.google.android.youtube` with `ACTION_SCREEN_OFF` fail-safe unmute.
- `service/AudioController.kt` — Safe media volume controller tracking `isMutedByUs`.
- `hyperos/HyperOsHelper.kt` — Live permission checks and multi-fallback Xiaomi/HyperOS deep-link launchers.
- `ui/` — Jetpack Compose Material 3 + custom Liquid Glass components.

---

## Privacy & Zero-Network Guarantee

Ad Skipper runs **100% locally on your device**. It collects no telemetry, shows no ads, and declares **no `INTERNET` permission** in `AndroidManifest.xml` (verified via `aapt2 dump permissions`):

```text
package: com.zabid.adskipper
uses-permission: name='android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS'
```

---

## Building & Testing from Source

**Requirements:** JDK 17 and Android SDK 37 (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 26` — supports Android 8.0 through Android 17 in one universal APK).

```bash
# Run all JVM unit tests (Analyzer, State Machine, AudioController, RuntimeMonitor)
./gradlew :app:testDebugUnitTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Build debug APK
./gradlew :app:assembleDebug
```

---

## Developer

<div align="center">

**Developed by Zabid Al Muttaki**

[![Email](https://img.shields.io/badge/Email-zabid.coder%40gmail.com-8B5CF6?style=for-the-badge&logo=gmail&logoColor=white)](mailto:zabid.coder@gmail.com)
[![GitHub](https://img.shields.io/badge/GitHub-zabid--coder-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/zabid-coder)

Licensed under the [MIT License](LICENSE).

</div>
