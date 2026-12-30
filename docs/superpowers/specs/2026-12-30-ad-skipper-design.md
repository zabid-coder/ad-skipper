# Ad Skipper — Android Design Specification

**Date:** 2026-12-30  
**Target Device:** Redmi Note 15 Pro+ (Chinese ROM / HyperOS, Android 14/15+, unrooted)  
**Target App:** Official YouTube Android app (`com.google.android.youtube`)  
**UI Aesthetic:** Liquid Glass (dark-first, translucent refractive glass surfaces, specular rim highlights, ambient light canvas)  
**Author / Credits:** Developed by Zabid Al Muttaki (`zabid.coder@gmail.com`)  
**Deliverable:** Full native Kotlin + Jetpack Compose Android project, ready-to-install `.apk`, and published public GitHub repository + GitHub Release (`zabid-coder/ad-skipper`)

---

## 1. Goals & Non-Goals

### Goals
- Automatically **mute media audio** when an in-stream YouTube video ad plays, and **reliably unmute** when the ad finishes or playback context changes.
- Automatically **skip skippable YouTube video ads** after a user-configurable delay (`0 ms`–`2000 ms`), using Accessibility clicks with a coordinate-tap gesture fallback.
- Support optional **No Shorts** mode that immediately detects and exits the YouTube Shorts player whenever opened.
- Support optional **Auto-Swipe Shorts Ads** mode (active when *No Shorts* is off) that swipes past sponsored Shorts automatically.
- Work reliably in English and Chinese YouTube UIs via a hybrid matcher (YouTube view resource IDs + English/Chinese text & content descriptions).
- Provide a dedicated **Redmi / HyperOS China ROM Setup Checklist** with one-tap deep-links for Restricted Settings, Accessibility Service, Autostart (`自启动`), Battery "No restrictions" (`无限制`), and Recents locking guidance.
- Deliver a polished **Liquid Glass** Jetpack Compose interface designed for AMOLED displays.
- Operate **100% offline** with zero network permissions.

### Non-Goals
- Patching, decompiling, or modifying the official YouTube APK (e.g., removing Home feed Shorts preview shelves or blocking server-side ad delivery).
- Supporting mobile browsers or YouTube Music.
- Requiring root, Shizuku, or persistent screen capture (`MediaProjection`).

---

## 2. System Architecture

The application separates Android framework interactions from pure Kotlin decision logic so core detection and state transitions are fast, deterministic, and fully unit-testable on the JVM.

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         Jetpack Compose UI (Liquid Glass)                │
│  MainActivity -> DashboardScreen + HyperOsSetupSheet + DiagnosticsSheet │
└───────────────────────────────┬──────────────────────┬───────────────────┘
                                │ observes/updates     │ observes
                                ▼                      ▼
                   ┌─────────────────────┐  ┌─────────────────────┐
                   │ SettingsRepository  │  │   RuntimeMonitor    │
                   │ (Jetpack DataStore) │  │  (In-memory Flows)  │
                   └──────────┬──────────┘  └──────────▲──────────┘
                              │ collects               │ reports state & logs
                              ▼                        │
              ┌────────────────────────────────────────┴──────────┐
              │           AdSkipperAccessibilityService           │
              │  (Scoped to com.google.android.youtube + screen)  │
              ├──────────────────┬─────────────────┬──────────────┤
              │ NodeSnapshotter  │ AudioController │ ActionRunner │
              └────────┬─────────┴────────▲────────┴──────▲───────┘
                       │                  │               │
                       ▼                  │               │
              ┌─────────────────┐  ┌──────┴───────────────┴───────┐
              │ YouTubeNode-    │─▶│    AdActionStateMachine      │
              │ Analyzer (pure) │  │ (pure timing & mute/skip FSM)│
              └─────────────────┘  └──────────────────────────────┘
```

### Core Modules & Boundaries

1. **`model/` (Immutable Data Types)**
   - `UiNodeSnapshot`: Lightweight recursive tree of visible node properties (`viewIdResourceName`, `text`, `contentDescription`, `className`, `isClickable`, `isVisibleToUser`, `bounds: NodeBounds`, `children`). Decouples analysis from `AccessibilityNodeInfo`.
   - `DetectionResult`: Enum + metadata (`NORMAL_VIDEO`, `VIDEO_AD_WAIT`, `VIDEO_AD_SKIPPABLE(skipNodeBounds, skipNodeId)`, `SHORTS_NORMAL`, `SHORTS_AD`, `NON_YOUTUBE`).
   - `AppSettings`: `masterEnabled`, `muteAdsEnabled`, `autoSkipEnabled`, `noShortsEnabled`, `shortsAutoSwipeEnabled`, `skipDelayMs`, `adsSkippedCount`, `adsMutedCount`, `shortsBlockedCount`, `estimatedSecondsSaved`.
   - `DiagnosticEvent`: Timestamp, event kind, short human-readable message (ring buffer capped at 20 entries).

2. **`engine/YouTubeNodeAnalyzer.kt` (Pure Kotlin)**
   - Traverses `UiNodeSnapshot` to classify the active YouTube screen without side effects.
   - **Resource IDs (suffix-matched so package prefixes stay resilient):**
     - Skip triggers: `skip_ad_button`, `skip_ad_button_container`, `skip_ad_button_text`, `modern_skip_ad_text`.
     - Ad presence indicators: `ad_progress_text`, `ad_badge`, `sponsored_badge`, `ad_info_button`, `player_learn_more_button`, `ad_cta_button`, `ad_countdown`, `visit_advertiser`.
     - Shorts player containers: `reel_player_page_container`, `reel_watch_player`, `reel_recycler`, `reel_player_overlay_container`.
     - Shorts ad markers (only valid inside a Shorts container): `reel_ad_badge`, `ad_badge`, `sponsored_badge`, or text matching `"Sponsored"`, `"Ad"`, `"赞助"`, `"广告"` combined with an action CTA (`"Shop"`, `"Install"`, `"Learn more"`, `"Visit"`, `"立即下载"`, `"了解详情"`).
     - Home tab button (used by *No Shorts* when exiting the Shorts tab): resource ID `pivot_bar` child with contentDescription/text matching `"Home"` or `"首页"`.
   - **Text & Content-Description Cues (case-insensitive, trimmed):**
     - Skip button exact/prefix matches: `"skip"`, `"skip ad"`, `"skip ads"`, `"跳过"`, `"跳过广告"`, `"跳过此广告"`. To prevent false positives from video titles or comments containing "Skip", text-only matches require the node (or an immediate parent) to be clickable, compact (`height <= 260 px` or within the player overlay), and **not** inside title/comment/description IDs (`title`, `video_title`, `comment`, `description`).
     - Ad indicator matches: `"sponsored"`, `"ad ·"`, `"ad 1 of"`, `"ad 2 of"`, `"广告"`, `"赞助"` (likewise excluding title/comment/description resource IDs).
   - **Skip Node Resolution:** Prefers a visible skip node with valid on-screen bounds (`width > 0 && height > 0`). Records both a path/identifier for `ACTION_CLICK` (walking up clickable parents if the text node itself isn't clickable) and center `(x, y)` coordinates for `dispatchGesture` fallback.

3. **`engine/AdActionStateMachine.kt` (Pure Kotlin, injectable clock)**
   - Accepts `(DetectionResult, AppSettings, nowMs)` and emits concrete `ServiceCommand` instructions (`MuteAudio`, `UnmuteAudio`, `ScheduleSkip(delayMs, target)`, `CancelPendingSkip`, `TapCoordinates(x, y)`, `SwipeUpShorts`, `ExitShorts(preferHomeTab)`, `RecordStat(...)`, `LogEvent(...)`).
   - **State & Timing Rules:**
     - **Mute Lifecycle:**
       - Emits `MuteAudio` when entering `VIDEO_AD_WAIT` or `VIDEO_AD_SKIPPABLE` (if `masterEnabled && muteAdsEnabled && !isMutedByUs`).
       - Unmutes with a **400 ms clear debounce** when transitioning to `NORMAL_VIDEO` so momentary YouTube overlay redraws don't cause audio bursts.
       - Unmutes **immediately** (0 ms debounce) on: leaving YouTube (`NON_YOUTUBE`), screen off, master toggle off, mute toggle off, or service destroy.
     - **Skip Lifecycle:**
       - When `VIDEO_AD_SKIPPABLE` is seen and `autoSkipEnabled` is true, schedules a skip after `settings.skipDelayMs` (default `200 ms`, configurable `0`–`2000 ms`).
       - Cooldown of `1200 ms` between skip attempts.
       - **Gesture Fallback:** If `ACTION_CLICK` executes and the skip button is still visible `450 ms` later, emits `TapCoordinates(centerX, centerY)` once before waiting for the cooldown.
     - **No Shorts Mode (takes priority over Shorts Ad Auto-Swipe):**
       - Whenever `SHORTS_NORMAL` or `SHORTS_AD` is detected and `noShortsEnabled` is true, emits `ExitShorts` with an `800 ms` cooldown (and stops after 2 consecutive attempts within 3 seconds so it can never accidentally exit YouTube itself).
       - Prefers clicking the YouTube **Home** bottom-tab node if visible; otherwise issues `GLOBAL_ACTION_BACK`.
       - Increments `shortsBlockedCount` once per blocked Shorts entry.
     - **Shorts Ad Auto-Swipe:**
       - Active only when `masterEnabled && shortsAutoSwipeEnabled && !noShortsEnabled`.
       - When `SHORTS_AD` is detected, waits `settings.skipDelayMs`, emits `SwipeUpShorts` (smooth upward swipe from 78% to 22% screen height over 220 ms), and enforces a `2500 ms` cooldown so two Shorts are never skipped back-to-back.

4. **`service/AdSkipperAccessibilityService.kt` & Helpers**
   - Configured in `res/xml/accessibility_service_config.xml`:
     - `packageNames = "com.google.android.youtube"`
     - `eventTypes = typeWindowContentChanged | typeWindowStateChanged`
     - `flags = flagReportViewIds | flagRetrieveInteractiveWindows`
     - `canPerformGestures = "true"`
   - **Event Throttling:** Debounces/throttles accessibility tree scans to at most once every `150 ms` while YouTube is active, plus runs a lightweight `350 ms` watchdog ticker *only* while an ad is currently active/muted (stopped immediately once back to normal video or another app) so unmute and skip-delay transitions never stall if YouTube stops emitting events.
   - **`AudioController`:** Uses `AudioManager.adjustStreamVolume(STREAM_MUSIC, ADJUST_MUTE / ADJUST_UNMUTE, 0)`. Checks `isStreamMute(STREAM_MUSIC)` and `getStreamVolume(STREAM_MUSIC) > 0` before muting so a user-muted device is never modified or falsely unmuted.
   - **`ScreenStateReceiver`:** Dynamically registered `BroadcastReceiver` for `Intent.ACTION_SCREEN_OFF` inside the service, forcing immediate audio restore on screen lock.

5. **`data/SettingsRepository.kt` & `data/RuntimeMonitor.kt`**
   - `SettingsRepository` persists all toggles, `skipDelayMs`, and counters (`adsSkippedCount`, `adsMutedCount`, `shortsBlockedCount`, `estimatedSecondsSaved`) using Jetpack `Preferences DataStore`.
   - `estimatedSecondsSaved` adds `+15s` per skipped video ad and `+10s` per swiped Shorts ad (clearly labeled "Est. Saved").
   - `RuntimeMonitor` exposes `StateFlow<ServiceRuntimeState>` (connected/disconnected, current YouTube state, muted-by-us badge, and last 20 `DiagnosticEvent` items).

6. **`hyperos/HyperOsHelper.kt`**
   - Inspects live system status:
     - Is `AdSkipperAccessibilityService` currently enabled in `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`?
     - Is the app ignoring battery optimizations (`PowerManager.isIgnoringBatteryOptimizations`)?
   - Safe multi-fallback intent launchers (each wrapped in `try/catch` with `resolveActivity` checks so HyperOS build variations never crash):
     - **App Info (for Restricted Settings):** `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` for own package.
     - **Accessibility Settings:** `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
     - **HyperOS Autostart (`自启动`):** Tries `com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity`, then `miui.intent.action.OP_AUTO_START`, falling back to App Info.
     - **Battery Saver (`无限制`):** Requests `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (with manifest permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), plus fallback to `com.miui.powerkeeper/.ui.HiddenAppsConfigActivity` and App Info.

---

## 3. Liquid Glass UI Design

Built with **Jetpack Compose** (Material 3 foundation, custom Liquid Glass primitives, edge-to-edge transparent system bars, `minSdk = 31` for guaranteed hardware `RenderEffect` support on Android 12+ / Redmi Note 15 Pro+ HyperOS).

### Visual System
- **Ambient Background (`LiquidBackdrop`):** Deep obsidian base (`#050814`) layered with 3 slow-moving radial light orbs (electric cyan `#22D3EE`, cobalt `#3B82F6`, violet `#8B5CF6`) rendered smoothly behind glass cards so transparency feels dimensional on AMOLED.
- **Glass Surface Primitive (`LiquidGlassCard`):**
  - Rounded `26.dp` pill-organic geometry.
  - Translucent frosted fill (`Color.White.copy(alpha = 0.08f)` with subtle vertical luminance gradient from `0.14f` top to `0.04f` bottom).
  - `1.dp` directional specular rim stroke (`Brush.linearGradient` from `Color.White.copy(alpha = 0.36f)` top-left through `0.08f` center to `Color.Cyan.copy(alpha = 0.18f)` bottom-right).
  - Soft outer ambient shadow glow colored by card state.
- **Typography & Motion:** Crisp high-contrast white (`#F8FAFC`) headings, muted ice-slate (`#94A3B8`) subtitles, tabular numerals for live counters, spring-based toggle thumbs, and subtle haptic feedback on switches and slider detents.

### Single-Screen Dashboard Layout (Top to Bottom)
1. **Top Header:** App title **Ad Skipper**, compact device badge (`HyperOS Ready`), and subtle diagnostics icon button.
2. **Hero Status Orb & Master Control Card:**
   - Animated glowing orb (Emerald pulse when active & service running, Amber when Accessibility setup is incomplete, Slate when paused).
   - Live status label (`Watching YouTube`, `Ad Muted`, `Paused`, or `Enable Accessibility`).
   - Large tactile **Master Enable** switch.
3. **Stats Glass Grid (2×2 equal-width frosted tiles):**
   - **Ads Skipped** (video ads skipped + Shorts ads swiped)
   - **Ads Muted** (in-stream ads muted)
   - **Shorts Blocked** (Shorts sessions blocked by *No Shorts*)
   - **Est. Saved** (estimated time saved, formatted as `Xm Ys`, with a subtle "Reset stats" action with confirmation dialog)
4. **Controls Glass Card:**
   - **Mute Ads Automatically** — silences media volume during YouTube ads.
   - **Auto-Skip Video Ads** — clicks Skip once available.
   - **No Shorts** — immediately closes YouTube Shorts whenever opened.
   - **Auto-Swipe Shorts Ads** — swipes past sponsored Shorts *(automatically disabled & dimmed with helper caption "Paused while No Shorts is on" whenever `noShortsEnabled == true`)*.
   - **Skip Delay Slider** — `0 ms` (Instant) to `2000 ms` in `100 ms` steps, showing the current millisecond pill badge.
5. **Redmi / HyperOS Setup Checklist Card:**
   - Auto-expands if Accessibility Service or Battery unrestricted permission is missing; collapses into a compact emerald `"HyperOS Setup Complete ✓"` glass bar once ready (tappable to expand anytime).
   - Contains 5 concise rows with live status checkmarks and one-tap action buttons:
     1. *Allow Restricted Settings* (3-line sideload instruction + **Open App Info** button)
     2. *Enable Accessibility Service* (live status + **Open Accessibility** button)
     3. *HyperOS Autostart (`自启动`)* (**Open Autostart** button)
     4. *Battery — No Restrictions (`无限制`)* (live status + **Fix Battery** button)
     5. *Lock in Recents* (concise 1-line gesture tip so HyperOS doesn't kill the app)
6. **Developer Credit Glass Footer:**
   - Subtle Liquid Glass footer card at the bottom of the dashboard displaying:
     - `"Developed by Zabid Al Muttaki"`
     - Clickable email pill (`zabid.coder@gmail.com`) that opens the device's mail app (`ACTION_SENDTO` `mailto:zabid.coder@gmail.com`) with safe fallback toast/copy-to-clipboard if no email app is configured.
7. **Diagnostics Bottom Sheet (Glass Modal):**
   - Opened from the top-right activity chip.
   - Shows live detector state, `mutedByUs` flag, and the last 20 timestamped detection/action log entries with a Clear button.

---

## 4. Permissions & Manifest

- **No `INTERNET` permission** (strictly offline).
- `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (so the user can grant "No restrictions" in one tap).
- `AdSkipperAccessibilityService` bound with `android.permission.BIND_ACCESSIBILITY_SERVICE`.
- Target SDK: `35` (Android 15), Min SDK: `31` (Android 12 — well below Redmi Note 15 Pro+'s HyperOS / Android 15+).
- Package ID: `com.zabid.adskipper`
- App Launcher Name: `Ad Skipper` (with custom vector adaptive icon matching the Liquid Glass cyan-violet palette).

---

## 5. Error Handling & Edge Cases

| Scenario | Behavior |
|---|---|
| Phone already muted by user when ad starts | `AudioController` detects `isStreamMute == true` or `volume == 0`, skips muting, leaves `mutedByUs = false`, and does not unmute later. |
| User leaves YouTube mid-ad | `TYPE_WINDOW_STATE_CHANGED` with non-YouTube package immediately restores audio and cancels pending skip timer. |
| User locks phone mid-ad | `ACTION_SCREEN_OFF` receiver immediately restores audio. |
| Accessibility service killed or disabled mid-ad | `onInterrupt()` / `onUnbind()` / `onDestroy()` restore audio if `mutedByUs == true`. |
| YouTube overlay flickers during an ad | `400 ms` unmute debounce prevents brief audio bleed between frames. |
| `ACTION_CLICK` ignored by YouTube's newer skip button | After `450 ms`, if the skip button is still visible, falls back to `dispatchGesture` tap at the button's visible center bounds. |
| *No Shorts* triggers repeatedly on a slow transition | `800 ms` cooldown + max 2 exit actions per 3 seconds prevents accidentally backing out of YouTube completely. |
| Xiaomi/HyperOS renames an internal Settings activity | Multi-fallback intent launcher safely degrades to Android App Info without crashing. |

---

## 6. Testing & Verification Plan

1. **JVM Unit Tests (`app/src/test/...`):**
   - `YouTubeNodeAnalyzerTest`:
     - Detects skippable ad by resource ID (`skip_ad_button`), English text (`"Skip"`, `"Skip Ad"`), and Chinese text (`"跳过广告"`).
     - Detects unskippable ad (`ad_progress_text`, `"Sponsored"`).
     - Returns `NORMAL_VIDEO` on standard YouTube playback controls (no false positives on video titles containing the word "Skip" or "Ad").
     - Distinguishes `SHORTS_NORMAL` vs `SHORTS_AD` inside Shorts containers.
     - Locates YouTube Home tab node for clean *No Shorts* exit.
   - `AdActionStateMachineTest`:
     - Mutes on ad entry, preserves user-already-muted state, debounces unmute by `400 ms` on normal video, and unmutes immediately on `NON_YOUTUBE` or screen off.
     - Schedules skip with custom `skipDelayMs`, enforces `1200 ms` cooldown, and triggers gesture fallback when skip button persists past `450 ms`.
     - *No Shorts* exits `SHORTS_NORMAL` and `SHORTS_AD`, suppresses Shorts ad swipe, and respects cooldown + burst cap.
     - *Auto-Swipe Shorts Ads* swipes on `SHORTS_AD` when *No Shorts* is off, ignores `SHORTS_NORMAL`, and respects `2500 ms` cooldown.
2. **Build, APK Packaging & GitHub Publishing:**
   - Install JDK 17 (if not already present) and Android SDK command-line tools (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`) locally on this Mac.
   - Run `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease` (signed with a local release keystore so the release APK is directly installable on Redmi Note 15 Pro+).
   - Export the ready-to-install APK to the workspace root (`AdSkipper-v1.0.apk`) and verify APK manifest/permissions (`aapt2 dump permissions`).
   - Add a comprehensive `README.md` (with Redmi Note 15 Pro+ / HyperOS China ROM installation guide, feature overview, and developer attribution for Zabid Al Muttaki — `zabid.coder@gmail.com`) and MIT `LICENSE`.
   - Create a new public GitHub repository under `zabid-coder` (`ad-skipper`), push the committed source code, and publish GitHub Release `v1.0.0` with `AdSkipper-v1.0.apk` attached for direct phone download.
