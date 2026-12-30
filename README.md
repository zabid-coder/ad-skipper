# Ad Skipper

**Ad Skipper** is a lightweight, 100% offline native Android app with a **Liquid Glass** Jetpack Compose UI, built specifically for **Redmi / Xiaomi HyperOS (Chinese ROM & Global ROM)** devices on Android 12+.

It automatically mutes YouTube ads, taps Skip once available, optionally blocks YouTube Shorts (**No Shorts** mode), and auto-swipes sponsored Shorts ads — without root and without modifying the official YouTube app.

---

## Features

- **Auto-Mute YouTube Ads:** Silences media audio (`STREAM_MUSIC`) the instant an in-stream ad starts and automatically restores sound when the ad finishes, you leave YouTube, or you lock your screen. Respects your own mute state (never unmutes a phone you muted yourself).
- **Auto-Skip Video Ads:** Hybrid detector using YouTube view resource IDs + English & Chinese labels (`"Skip"`, `"Skip Ad"`, `"跳过"`, `"跳过广告"`), with customizable skip delay (`0 ms` – `2000 ms`) and a coordinate-tap gesture fallback.
- **No Shorts Mode:** Immediately detects and exits the YouTube Shorts player whenever opened (switches back to Home or presses Back safely with cooldown protection).
- **Auto-Swipe Shorts Ads:** When *No Shorts* is off, automatically swipes past sponsored Shorts ads.
- **Liquid Glass UI:** Dark-first AMOLED interface with animated ambient aurora lighting, translucent refractive glass cards, specular rim highlights, spring-animated glass switches, live 2×2 protection stats, and a 20-event live diagnostics sheet.
- **Redmi / HyperOS China ROM Setup Assistant:** Built-in one-tap shortcuts to App Info (for Restricted Settings), Accessibility Service, HyperOS Autostart (`自启动`), Battery Saver (`无限制`), and Recents locking tips.
- **100% Private & Offline:** Requests **zero network permissions** (`INTERNET` is not declared in `AndroidManifest.xml`).

---

## Installation on Redmi Note 15 Pro+ (HyperOS Chinese ROM)

1. Download **`AdSkipper-v1.0.apk`** from the [GitHub Releases](../../releases/latest) page and install it on your phone.
2. Open **Ad Skipper** and follow the built-in **HyperOS Setup Checklist**:
   1. **Allow Restricted Settings (Android 13+ / HyperOS sideload requirement):** Tap **App Info** inside Ad Skipper → tap the **⋮** menu (top-right) → **Allow restricted settings** (*允许受限设置*).
   2. **Enable Accessibility Service:** Tap **Enable** → **Downloaded Apps** → **Ad Skipper** → turn **ON**.
   3. **Enable Autostart (`自启动`):** Tap **Autostart** and allow Ad Skipper so it survives reboots.
   4. **Battery — No Restrictions (`无限制`):** Tap **Battery** and set Ad Skipper to **No restrictions**.
   5. **Lock in Recents:** Open Recent Apps → long-press **Ad Skipper** → tap the **Lock** icon so HyperOS never kills it in the background.

---

## Architecture

- **`engine/YouTubeNodeAnalyzer.kt`** — Pure Kotlin hybrid Accessibility tree analyzer (IDs + EN/ZH text with title/comment anti-false-positive guards).
- **`engine/AdActionStateMachine.kt`** — Pure Kotlin timing & mute/skip/Shorts-block state machine with debounce, gesture fallback, cooldowns, and burst protection.
- **`service/AdSkipperAccessibilityService.kt`** — Scoped strictly to `com.google.android.youtube` with `150 ms` throttled scanning, `350 ms` ad-active watchdog, and `ACTION_SCREEN_OFF` audio fail-safe.
- **`ui/`** — Jetpack Compose Material 3 + custom Liquid Glass components (`LiquidBackdrop`, `LiquidGlassCard`, `LiquidStatusOrb`, `LiquidGlassSwitch`).

---

## Building from Source

Requirements: **JDK 17** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 31`).

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## Developer

**Developed by Zabid Al Muttaki**  
Email: [zabid.coder@gmail.com](mailto:zabid.coder@gmail.com)

Licensed under the [MIT License](LICENSE).
