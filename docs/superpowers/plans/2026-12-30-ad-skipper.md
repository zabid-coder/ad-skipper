# Ad Skipper Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build **Ad Skipper**, a 100% offline native Android app with a Liquid Glass Jetpack Compose UI that mutes and skips YouTube video ads, optionally blocks YouTube Shorts (*No Shorts*) or auto-swipes Shorts ads, guides Redmi Note 15 Pro+ (HyperOS Chinese ROM) setup, compiles to an installable APK, and publishes to a new GitHub repository with a Release APK.

**Architecture:** Android framework hooks live inside `AdSkipperAccessibilityService`, `AudioController`, `NodeSnapshotter`, and `HyperOsHelper`, while all ad/Shorts classification (`YouTubeNodeAnalyzer`) and timing/mute/skip/block orchestration (`AdActionStateMachine`) are pure Kotlin classes with injectable clocks so they can be exhaustively verified with JVM unit tests. State persists via Jetpack DataStore (`SettingsRepository`) and live service status/diagnostics flow to the Liquid Glass Compose dashboard via an in-memory `RuntimeMonitor`.

**Tech Stack:** Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.10.2, Jetpack Compose (BOM 2024.10.01, Material 3), Jetpack DataStore Preferences 1.1.1, Kotlin Coroutines 1.9.0, JUnit 4.13.2, Android SDK 35 (`minSdk = 31`, `targetSdk = 35`), JDK 17.

## Global Constraints

- App launcher name: `Ad Skipper`; package ID: `com.zabid.adskipper`.
- Strictly offline: `AndroidManifest.xml` MUST NOT request `android.permission.INTERNET`.
- Target device & OS floor: `minSdk = 31` (Android 12+), `compileSdk = 35`, `targetSdk = 35`, tuned for Redmi Note 15 Pro+ (HyperOS Chinese ROM, unrooted).
- Target app scope: `com.google.android.youtube` only.
- Developer attribution in UI & README: `Developed by Zabid al Muttaki` and clickable email `zabid.coder@gmail.com`.
- GitHub publish target: new public repository `zabid-coder/ad-skipper` with release `v1.0.0` attaching `AdSkipper-v1.0.apk`.
- Release keystore files (`*.jks`, `*.keystore`, `local.properties`) MUST stay gitignored and never be committed.

---

## File Map

- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `.gitignore`, `gradle/wrapper/*` — Gradle build & wrapper configuration.
- `app/build.gradle.kts`, `app/proguard-rules.pro` — App module dependencies, Compose setup, signing hook.
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/accessibility_service_config.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/drawable/ic_launcher_*.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml` — Manifest, accessibility config, resources, Liquid Glass adaptive icon.
- `app/src/main/java/com/zabid/adskipper/model/UiNodeSnapshot.kt` — Immutable node tree & bounds.
- `app/src/main/java/com/zabid/adskipper/model/DetectionResult.kt` — Screen classification sealed interface.
- `app/src/main/java/com/zabid/adskipper/model/AppSettings.kt` — Settings & counters data class.
- `app/src/main/java/com/zabid/adskipper/model/DiagnosticEvent.kt` — Diagnostic log entry model.
- `app/src/main/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzer.kt` — Pure hybrid YouTube ad/Shorts/Home-tab detector.
- `app/src/main/java/com/zabid/adskipper/engine/ServiceCommand.kt` — Sealed commands emitted by the state machine.
- `app/src/main/java/com/zabid/adskipper/engine/AdActionStateMachine.kt` — Pure mute/unmute/skip/Shorts-block/Shorts-swipe state machine.
- `app/src/main/java/com/zabid/adskipper/data/SettingsRepository.kt` — Jetpack DataStore preferences & stats repository.
- `app/src/main/java/com/zabid/adskipper/data/RuntimeMonitor.kt` — Singleton live status & 20-entry diagnostic ring buffer.
- `app/src/main/java/com/zabid/adskipper/hyperos/HyperOsHelper.kt` — Live permission checks & multi-fallback HyperOS/MIUI settings launchers.
- `app/src/main/java/com/zabid/adskipper/service/AudioController.kt` — Safe user-mute-respecting media audio controller.
- `app/src/main/java/com/zabid/adskipper/service/NodeSnapshotter.kt` — `AccessibilityNodeInfo` snapshotter + clickable node resolver.
- `app/src/main/java/com/zabid/adskipper/service/AdSkipperAccessibilityService.kt` — Android AccessibilityService orchestrator + screen-off receiver + gesture dispatch.
- `app/src/main/java/com/zabid/adskipper/ui/theme/Theme.kt` — Liquid Glass color palette & typography.
- `app/src/main/java/com/zabid/adskipper/ui/components/LiquidGlassComponents.kt` — Ambient backdrop, refractive glass card, pulsing orb, spring switch, delay slider.
- `app/src/main/java/com/zabid/adskipper/ui/DashboardViewModel.kt` — Dashboard UI state holder.
- `app/src/main/java/com/zabid/adskipper/ui/DashboardScreen.kt` — Full Liquid Glass dashboard, HyperOS checklist, and developer credit footer.
- `app/src/main/java/com/zabid/adskipper/ui/DiagnosticsSheet.kt` — Glass modal showing live state & recent detection events.
- `app/src/main/java/com/zabid/adskipper/MainActivity.kt` — Edge-to-edge activity host.
- `app/src/test/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzerTest.kt` — Unit tests for detector.
- `app/src/test/java/com/zabid/adskipper/engine/AdActionStateMachineTest.kt` — Unit tests for state machine.
- `app/src/test/java/com/zabid/adskipper/service/AudioControllerTest.kt` — Unit tests for audio safety logic.
- `app/src/test/java/com/zabid/adskipper/data/RuntimeMonitorTest.kt` — Unit tests for diagnostic ring buffer.
- `README.md`, `LICENSE` — Documentation & MIT license.

---

### Task 1: Android Toolchain Setup & Gradle Project Scaffolding

**Files:**
- Create: `.gitignore`
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `app/build.gradle.kts`
- Create: `app/proguard-rules.pro`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/res/xml/accessibility_service_config.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values/themes.xml`
- Create: `app/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Create (gitignored): `local.properties`

**Interfaces:**
- Produces: Working Gradle wrapper (`./gradlew`) + Android SDK 35 + JDK 17 build environment capable of compiling Kotlin/Compose and running JVM unit tests.

- [ ] **Step 1: Install JDK 17, Gradle (for wrapper generation), and Android SDK 35 command-line tools**

Run:
```bash
brew install openjdk@17 gradle
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p "$HOME/Library/Android/sdk/cmdline-tools"
curl -L -o /tmp/cmdline-tools.zip "https://dl.google.com/android/repository/commandlinetools-mac-11076708_latest.zip"
rm -rf "$HOME/Library/Android/sdk/cmdline-tools/latest" /tmp/cmdline-extract
unzip -q /tmp/cmdline-tools.zip -d /tmp/cmdline-extract
mv /tmp/cmdline-extract/cmdline-tools "$HOME/Library/Android/sdk/cmdline-tools/latest"
yes | "$HOME/Library/Android/sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$HOME/Library/Android/sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```
Expected: `java -version` reports OpenJDK 17 and `~/Library/Android/sdk/platforms/android-35` + `build-tools/35.0.0` exist.

- [ ] **Step 2: Create `.gitignore`, `local.properties`, and root Gradle files**

Write `.gitignore`:
```gitignore
*.iml
.gradle
/local.properties
/.idea
.DS_Store
/build
/captures
.externalNativeBuild
.cxx
app/build
*.jks
*.keystore
signing.properties
AdSkipper-*.apk
```

Write `local.properties`:
```properties
sdk.dir=/Users/audiovisual/Library/Android/sdk
```

Write `settings.gradle.kts`:
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AdSkipper"
include(":app")
```

Write `build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
```

Write `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

- [ ] **Step 3: Create `app/build.gradle.kts` and `app/proguard-rules.pro`**

Write `app/build.gradle.kts`:
```kotlin
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val signingPropsFile = rootProject.file("signing.properties")
val signingProps = Properties().apply {
    if (signingPropsFile.exists()) {
        signingPropsFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.zabid.adskipper"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zabid.adskipper"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (signingPropsFile.exists()) {
            create("release") {
                storeFile = rootProject.file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (signingPropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
```

Write `app/proguard-rules.pro`:
```proguard
# Keep AccessibilityService and ViewModels
-keep class com.zabid.adskipper.service.AdSkipperAccessibilityService { *; }
```

- [ ] **Step 4: Create AndroidManifest, Accessibility config, strings, theme, and Liquid Glass adaptive icon**

Write `app/src/main/AndroidManifest.xml` (note: zero `INTERNET` permission):
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

    <application
        android:allowBackup="false"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.AdSkipper">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:theme="@style/Theme.AdSkipper">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".service.AdSkipperAccessibilityService"
            android:exported="false"
            android:label="@string/accessibility_service_label"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>
    </application>
</manifest>
```

Write `app/src/main/res/xml/accessibility_service_config.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
    android:canPerformGestures="true"
    android:canRetrieveWindowContent="true"
    android:description="@string/accessibility_service_description"
    android:notificationTimeout="100"
    android:packageNames="com.google.android.youtube"
    android:settingsActivity="com.zabid.adskipper.MainActivity" />
```

Write `app/src/main/res/values/strings.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Ad Skipper</string>
    <string name="accessibility_service_label">Ad Skipper</string>
    <string name="accessibility_service_description">Detects YouTube ads to mute audio, click Skip, and optionally block YouTube Shorts. Runs 100% offline with zero network access.</string>
</resources>
```

Write `app/src/main/res/values/themes.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.AdSkipper" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">@android:color/black</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/transparent</item>
    </style>
</resources>
```

Write `app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, and `mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml` with a Liquid Glass deep-cobalt gradient and cyan fast-forward/skip shield emblem.

- [ ] **Step 5: Generate Gradle wrapper and verify clean Gradle project configuration**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
gradle wrapper --gradle-version 8.10.2
./gradlew tasks --no-daemon
```
Expected: Gradle wrapper created and `./gradlew tasks` succeeds with exit code 0.

- [ ] **Step 6: Commit scaffolding**

```bash
git add .gitignore settings.gradle.kts build.gradle.kts gradle.properties gradlew gradlew.bat gradle/ app/
git commit -m "chore: scaffold Android Kotlin + Compose project for Ad Skipper"
```

---

### Task 2: Domain Models & Pure `YouTubeNodeAnalyzer` (TDD)

**Files:**
- Create: `app/src/main/java/com/zabid/adskipper/model/UiNodeSnapshot.kt`
- Create: `app/src/main/java/com/zabid/adskipper/model/DetectionResult.kt`
- Create: `app/src/main/java/com/zabid/adskipper/model/AppSettings.kt`
- Create: `app/src/main/java/com/zabid/adskipper/model/DiagnosticEvent.kt`
- Create: `app/src/main/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzer.kt`
- Test: `app/src/test/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzerTest.kt`

**Interfaces:**
- Produces:
  - `NodeBounds(left: Int, top: Int, right: Int, bottom: Int)` with `width`, `height`, `centerX`, `centerY`, `isValid`
  - `UiNodeSnapshot(nodeId: Int, viewIdResourceName: String?, text: String?, contentDescription: String?, className: String?, isClickable: Boolean, isVisibleToUser: Boolean, bounds: NodeBounds, children: List<UiNodeSnapshot>)`
  - `SkipTarget(nodeId: Int, bounds: NodeBounds, label: String)`
  - `DetectionResult` sealed interface: `NonYouTube`, `NormalVideo`, `VideoAdWait(reason: String)`, `VideoAdSkippable(target: SkipTarget, reason: String)`, `ShortsNormal(homeTabNodeId: Int?)`, `ShortsAd(homeTabNodeId: Int?, reason: String)`
  - `AppSettings` data class (all toggles, `skipDelayMs`, counters)
  - `DiagnosticEvent(timestampMs: Long, category: String, message: String)`
  - `YouTubeNodeAnalyzer.analyze(packageName: String?, root: UiNodeSnapshot?): DetectionResult`

- [ ] **Step 1: Create the 4 immutable model files**

Write `UiNodeSnapshot.kt`, `DetectionResult.kt`, `AppSettings.kt`, and `DiagnosticEvent.kt` with exact signatures listed in **Interfaces**.

- [ ] **Step 2: Write the failing unit tests in `YouTubeNodeAnalyzerTest.kt`**

Cover:
1. Non-YouTube package returns `DetectionResult.NonYouTube`.
2. Normal video with title containing `"How to Skip Ads in 2026"` returns `DetectionResult.NormalVideo` (no false positive!).
3. Unskippable ad with resource ID `com.google.android.youtube:id/ad_progress_text` returns `DetectionResult.VideoAdWait`.
4. Skippable ad with resource ID `com.google.android.youtube:id/skip_ad_button` and clickable parent returns `DetectionResult.VideoAdSkippable` pointing to the clickable ancestor `nodeId` and valid `bounds`.
5. Skippable ad with English text `"Skip"` or `"Skip Ad"` on a compact clickable button returns `DetectionResult.VideoAdSkippable`.
6. Skippable ad with Chinese text `"跳过广告"` returns `DetectionResult.VideoAdSkippable`.
7. Normal YouTube Short (`reel_player_page_container`) with visible `"Home"` pivot tab returns `DetectionResult.ShortsNormal(homeTabNodeId = ...)`.
8. Sponsored YouTube Short (`reel_player_page_container` + `Sponsored` badge + `Install` CTA) returns `DetectionResult.ShortsAd`.

- [ ] **Step 3: Run test to verify it fails**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest --tests "com.zabid.adskipper.engine.YouTubeNodeAnalyzerTest"
```
Expected: FAIL because `YouTubeNodeAnalyzer` does not exist yet.

- [ ] **Step 4: Implement `YouTubeNodeAnalyzer.kt`**

Implement pure single-pass/structured tree inspection:
- Rejects non-`com.google.android.youtube` packages immediately.
- Tracks ancestor chain (`clickableAncestorId`, `insideIgnoredContent`, `insideShortsContainer`) during DFS traversal.
- Ignored resource ID fragments for text-only cues: `title`, `video_title`, `comment`, `description`, `channel_name`, `metadata`.
- Skip IDs: `skip_ad_button`, `skip_ad_button_container`, `skip_ad_button_text`, `modern_skip_ad_text`.
- Ad IDs: `ad_progress_text`, `ad_badge`, `sponsored_badge`, `ad_info_button`, `player_learn_more_button`, `ad_cta_button`, `ad_countdown`, `visit_advertiser`.
- Shorts container IDs: `reel_player_page_container`, `reel_watch_player`, `reel_recycler`, `reel_player_overlay_container`.
- Shorts ad IDs/cues: `reel_ad_badge`, `ad_badge`, `sponsored_badge`, or Sponsored/Ad text alongside CTA (`shop`, `install`, `learn more`, `visit`, `立即下载`, `了解详情`).
- Home tab detection: clickable node (or ancestor) with exact text/contentDescription `"home"` or `"首页"` inside or near bottom navigation (`pivot_bar` / bottom region).

- [ ] **Step 5: Run unit tests to verify they pass**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest --tests "com.zabid.adskipper.engine.YouTubeNodeAnalyzerTest"
```
Expected: All `YouTubeNodeAnalyzerTest` cases PASS.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/zabid/adskipper/model/ app/src/main/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzer.kt app/src/test/java/com/zabid/adskipper/engine/YouTubeNodeAnalyzerTest.kt
git commit -m "feat: add immutable node models and hybrid YouTubeNodeAnalyzer"
```

---

### Task 3: Pure `AdActionStateMachine` (TDD)

**Files:**
- Create: `app/src/main/java/com/zabid/adskipper/engine/ServiceCommand.kt`
- Create: `app/src/main/java/com/zabid/adskipper/engine/AdActionStateMachine.kt`
- Test: `app/src/test/java/com/zabid/adskipper/engine/AdActionStateMachineTest.kt`

**Interfaces:**
- Consumes: `DetectionResult`, `SkipTarget`, `AppSettings` from Task 2.
- Produces:
  - `ServiceCommand` sealed interface: `MuteAudio`, `UnmuteAudio(reason: String)`, `ClickNode(nodeId: Int, target: SkipTarget)`, `TapCoordinates(x: Float, y: Float)`, `SwipeUpShorts`, `ExitShorts(homeTabNodeId: Int?)`, `RecordAdMuted`, `RecordAdSkipped(estimatedSeconds: Int)`, `RecordShortsBlocked`, `LogEvent(category: String, message: String)`
  - `AdActionStateMachine` with methods:
    - `onDetection(result: DetectionResult, settings: AppSettings, nowMs: Long): List<ServiceCommand>`
    - `onScreenOff(nowMs: Long): List<ServiceCommand>`
    - `onAudioMutedByUsChanged(mutedByUs: Boolean)`
    - `onReset(): List<ServiceCommand>`
    - `val isAdActive: Boolean`

- [ ] **Step 1: Create `ServiceCommand.kt` and write failing `AdActionStateMachineTest.kt`**

Cover all state transitions:
1. Video ad detected -> emits `MuteAudio` + `RecordAdMuted` once; stays muted across repeated frames.
2. Transition to `NormalVideo` -> waits `400 ms` debounce before emitting `UnmuteAudio`.
3. Flicker (`VideoAdWait` -> `NormalVideo` at `t=100` -> `VideoAdWait` at `t=250`) -> never unmutes prematurely.
4. `NonYouTube` or `onScreenOff` -> emits `UnmuteAudio` immediately (`0 ms` debounce).
5. `masterEnabled = false` or `muteAdsEnabled = false` while muted -> emits `UnmuteAudio` immediately.
6. `VideoAdSkippable` waits `settings.skipDelayMs` (e.g. `500 ms`), then emits `ClickNode` + `RecordAdSkipped(15)`; respects `1200 ms` cooldown.
7. Gesture fallback: if `VideoAdSkippable` is still present `450 ms` after `ClickNode`, emits `TapCoordinates(centerX, centerY)` once before cooldown resets.
8. `No Shorts` enabled: emits `ExitShorts(homeTabNodeId)` + `RecordShortsBlocked` on both `ShortsNormal` and `ShortsAd`, suppresses `SwipeUpShorts`, enforces `800 ms` cooldown and max 2 exits within `3000 ms`.
9. `Auto-Swipe Shorts Ads` enabled (with `No Shorts` off): waits `skipDelayMs`, emits `SwipeUpShorts` + `RecordAdSkipped(10)` on `ShortsAd`, enforces `2500 ms` cooldown, and ignores `ShortsNormal`.

- [ ] **Step 2: Run test to verify it fails**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest --tests "com.zabid.adskipper.engine.AdActionStateMachineTest"
```
Expected: FAIL because `AdActionStateMachine` does not exist yet.

- [ ] **Step 3: Implement `AdActionStateMachine.kt`**

Implement clean, side-effect-free timing logic using passed `nowMs` timestamps for every debounce, delay, fallback window, and cooldown.

- [ ] **Step 4: Run unit tests to verify they pass**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest --tests "com.zabid.adskipper.engine.AdActionStateMachineTest"
```
Expected: All `AdActionStateMachineTest` cases PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/zabid/adskipper/engine/ServiceCommand.kt app/src/main/java/com/zabid/adskipper/engine/AdActionStateMachine.kt app/src/test/java/com/zabid/adskipper/engine/AdActionStateMachineTest.kt
git commit -m "feat: add AdActionStateMachine with mute safety, skip delay, gesture fallback, and No Shorts"
```

---

### Task 4: Persistence, Runtime Monitor, HyperOS Helper & Accessibility Service

**Files:**
- Create: `app/src/main/java/com/zabid/adskipper/data/SettingsRepository.kt`
- Create: `app/src/main/java/com/zabid/adskipper/data/RuntimeMonitor.kt`
- Create: `app/src/main/java/com/zabid/adskipper/hyperos/HyperOsHelper.kt`
- Create: `app/src/main/java/com/zabid/adskipper/service/AudioController.kt`
- Create: `app/src/main/java/com/zabid/adskipper/service/NodeSnapshotter.kt`
- Create: `app/src/main/java/com/zabid/adskipper/service/AdSkipperAccessibilityService.kt`
- Test: `app/src/test/java/com/zabid/adskipper/service/AudioControllerTest.kt`
- Test: `app/src/test/java/com/zabid/adskipper/data/RuntimeMonitorTest.kt`

**Interfaces:**
- Consumes: `AppSettings`, `DiagnosticEvent`, `UiNodeSnapshot`, `YouTubeNodeAnalyzer`, `AdActionStateMachine`, `ServiceCommand`.
- Produces:
  - `SettingsRepository(context: Context)` exposing `val settingsFlow: Flow<AppSettings>` and suspend mutators (`setMasterEnabled`, `setMuteAdsEnabled`, `setAutoSkipEnabled`, `setNoShortsEnabled`, `setShortsAutoSwipeEnabled`, `setSkipDelayMs`, `incrementAdsSkipped`, `incrementAdsMuted`, `incrementShortsBlocked`, `resetStats`).
  - `RuntimeMonitor` object exposing `val state: StateFlow<ServiceRuntimeState>` (`isServiceConnected`, `activeStatusLabel`, `isMutedByUs`, `recentEvents: List<DiagnosticEvent>`), `setServiceConnected`, `updateStatus`, `logEvent`, `clearEvents`.
  - `HyperOsHelper` object with `isAccessibilityEnabled(context)`, `isIgnoringBatteryOptimizations(context)`, `isHyperOsOrMiuiDevice()`, `openAppInfo(context)`, `openAccessibilitySettings(context)`, `openHyperOsAutostart(context)`, `openBatteryOptimizationSettings(context)`.
  - `AudioController(delegate: AudioStreamDelegate)` with `muteIfNotAlreadyMuted(): Boolean`, `unmuteIfMutedByUs(): Boolean`, `val isMutedByUs: Boolean`.

- [ ] **Step 1: Write unit tests for `AudioControllerTest` and `RuntimeMonitorTest`**

Test that `AudioController`:
- Mutes when media stream is unmuted & volume > 0, sets `isMutedByUs = true`.
- Does NOT mute and returns `false` when device is already muted (`isStreamMuted == true`) or volume == `0`.
- Only unmutes when `isMutedByUs == true`, resetting `isMutedByUs = false`.

Test that `RuntimeMonitor`:
- Keeps at most 20 `DiagnosticEvent` items in reverse chronological order and supports `clearEvents()`.

- [ ] **Step 2: Implement `AudioController.kt` and `RuntimeMonitor.kt` and run tests**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest --tests "com.zabid.adskipper.service.AudioControllerTest" --tests "com.zabid.adskipper.data.RuntimeMonitorTest"
```
Expected: All tests PASS.

- [ ] **Step 3: Implement `SettingsRepository.kt`, `HyperOsHelper.kt`, `NodeSnapshotter.kt`, and `AdSkipperAccessibilityService.kt`**

Key details:
- `NodeSnapshotter` traverses `AccessibilityNodeInfo` safely (depth cap `24`, max nodes `450` so it stays < 2 ms per scan), builds `UiNodeSnapshot` with integer `nodeId`, and keeps a `SparseArray<AccessibilityNodeInfo>` map valid for the current scan pass so `ClickNode` can invoke `ACTION_CLICK` cleanly and recycle references afterward.
- `AdSkipperAccessibilityService`:
  - Collects `SettingsRepository.settingsFlow` on a `SupervisorJob` coroutine scope.
  - Throttles `onAccessibilityEvent` scans to `150 ms` minimum interval.
  - Runs a `350 ms` coroutine watchdog *only while* `stateMachine.isAdActive || audioController.isMutedByUs` so unmute debounce and skip delay fire reliably even if YouTube emits no further events.
  - Registers `ACTION_SCREEN_OFF` broadcast receiver in `onServiceConnected` and unregisters + restores audio in `onUnbind`/`onDestroy`.
  - Executes `TapCoordinates` (single 45 ms tap stroke) and `SwipeUpShorts` (smooth upward swipe from 78% to 22% screen height over 220 ms) via `dispatchGesture`.
  - Executes `ExitShorts(homeTabNodeId)` by clicking the Home tab node if resolved, otherwise calling `performGlobalAction(GLOBAL_ACTION_BACK)`.

- [ ] **Step 4: Compile and run all unit tests**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest
```
Expected: Compilation succeeds and all unit tests PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/zabid/adskipper/data/ app/src/main/java/com/zabid/adskipper/hyperos/ app/src/main/java/com/zabid/adskipper/service/ app/src/test/java/com/zabid/adskipper/data/ app/src/test/java/com/zabid/adskipper/service/
git commit -m "feat: add DataStore repository, HyperOS helper, AudioController, and AccessibilityService"
```

---

### Task 5: Liquid Glass UI, HyperOS Setup Checklist, Developer Credits & Diagnostics

**Files:**
- Create: `app/src/main/java/com/zabid/adskipper/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/zabid/adskipper/ui/components/LiquidGlassComponents.kt`
- Create: `app/src/main/java/com/zabid/adskipper/ui/DashboardViewModel.kt`
- Create: `app/src/main/java/com/zabid/adskipper/ui/DiagnosticsSheet.kt`
- Create: `app/src/main/java/com/zabid/adskipper/ui/DashboardScreen.kt`
- Create: `app/src/main/java/com/zabid/adskipper/MainActivity.kt`

**Interfaces:**
- Consumes: `SettingsRepository`, `RuntimeMonitor`, `HyperOsHelper`, `AppSettings`, `DiagnosticEvent`.
- Produces: Complete Liquid Glass Android UI launched by `MainActivity`.

- [ ] **Step 1: Implement `Theme.kt` and `LiquidGlassComponents.kt`**

Build custom Liquid Glass Compose components:
- `LiquidBackdrop`: Midnight obsidian `#050814` base with 3 gently drifting translucent radial aurora orbs (cyan `#22D3EE`, cobalt `#3B82F6`, violet `#8B5CF6`) using `rememberInfiniteTransition`.
- `LiquidGlassCard`: `RoundedCornerShape(26.dp)`, translucent frosted vertical sheen gradient (`White 14% -> 5%`), `1.dp` directional specular rim border (`White 38%` top-left to `Cyan 20%` bottom-right), and subtle ambient glow accent.
- `LiquidStatusOrb`: Multi-ring animated glass orb whose core tint shifts smoothly between Emerald (Active), Amber (Setup Needed), Cyan (Ad Muted), and Slate (Paused).
- `LiquidGlassSwitch`: Tactile spring-animated frosted pill switch with haptic feedback (`HapticFeedbackType.TextHandleMove`).
- `LiquidPillButton`: Compact translucent pill action button with specular border.

- [ ] **Step 2: Implement `DashboardViewModel.kt` and `DiagnosticsSheet.kt`**

- `DashboardViewModel` combines `SettingsRepository.settingsFlow`, `RuntimeMonitor.state`, and system permission state (refreshed on `ON_RESUME`) into a single `DashboardUiState`.
- `DiagnosticsSheet`: ModalBottomSheet styled with Liquid Glass surfaces displaying live detector status, `mutedByUs` indicator, scrollable list of the last 20 timestamped events, and a `Clear` button.

- [ ] **Step 3: Implement `DashboardScreen.kt` and `MainActivity.kt`**

Layout (edge-to-edge scrollable dashboard with bottom navigation bar insets):
1. **Header Bar:** `Ad Skipper` title, `HyperOS Ready` glass pill, and Diagnostics button.
2. **Hero Status Orb & Master Enable Card:** Live pulsing orb, status title & subtitle, Master Enable switch.
3. **2×2 Liquid Glass Stats Grid:** `Ads Skipped`, `Ads Muted`, `Shorts Blocked`, `Est. Saved` (`Xm Ys`), plus subtle `Reset` chip with confirmation dialog.
4. **Behavior Controls Glass Card:**
   - `Mute Ads Automatically`
   - `Auto-Skip Video Ads`
   - `No Shorts` (with crisp subtitle *"Immediately closes YouTube Shorts"*)
   - `Auto-Swipe Shorts Ads` (automatically disabled & dimmed with *"Paused while No Shorts is on"* when `noShortsEnabled == true`)
   - `Skip Delay` slider (`0 ms`–`2000 ms`, `100 ms` steps, live ms pill badge)
5. **Redmi / HyperOS Setup Checklist Glass Card:**
   - Auto-expands if Accessibility or Battery Unrestricted is missing; collapses into an emerald `"HyperOS Setup Complete ✓"` bar when ready (expandable anytime).
   - 5 rows: Allow Restricted Settings (`Open App Info`), Enable Accessibility Service (`Open Accessibility`), HyperOS Autostart `自启动` (`Open Autostart`), Battery "No restrictions" `无限制` (`Fix Battery`), Lock in Recents tip.
6. **Developer Credit Glass Footer:**
   - `"Developed by Zabid al Muttaki"`
   - Clickable email glass pill `zabid.coder@gmail.com` launching `ACTION_SENDTO` (`mailto:zabid.coder@gmail.com`), falling back to copying the email to clipboard + Toast if no mail app is installed.

- [ ] **Step 4: Compile debug APK & run all tests and Android Lint**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```
Expected: All unit tests PASS, lint succeeds without fatal errors, and `app/build/outputs/apk/debug/app-debug.apk` builds cleanly.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/zabid/adskipper/ui/ app/src/main/java/com/zabid/adskipper/MainActivity.kt
git commit -m "feat: build Liquid Glass Compose UI, HyperOS checklist, and developer footer"
```

---

### Task 6: Signed Release APK, README, License & GitHub Publish

**Files:**
- Create: `README.md`
- Create: `LICENSE`
- Create (local, gitignored): `ad-skipper-release.jks`, `signing.properties`, `AdSkipper-v1.0.apk`

**Interfaces:**
- Consumes: Complete verified Android project from Tasks 1–5.
- Produces: Signed installable `AdSkipper-v1.0.apk` in workspace root + published public GitHub repository `https://github.com/zabid-coder/ad-skipper` with Release `v1.0.0` attaching `AdSkipper-v1.0.apk`.

- [ ] **Step 1: Generate a local release keystore (gitignored) and build signed Release APK**

Run:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
keytool -genkeypair -v \
  -keystore ad-skipper-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias adskipper \
  -storepass adskipper2026 -keypass adskipper2026 \
  -dname "CN=Zabid al Muttaki, OU=Mobile, O=Zabid, L=Dhaka, C=BD"
```
Write `signing.properties` (gitignored), run `./gradlew :app:testDebugUnitTest :app:assembleRelease`, and copy `app/build/outputs/apk/release/app-release.apk` to `AdSkipper-v1.0.apk`.

- [ ] **Step 2: Verify APK permissions and signature**

Run:
```bash
"$HOME/Library/Android/sdk/build-tools/35.0.0/aapt2" dump permissions AdSkipper-v1.0.apk
"$HOME/Library/Android/sdk/build-tools/35.0.0/apksigner" verify --verbose AdSkipper-v1.0.apk
```
Expected: `android.permission.INTERNET` is NOT present; APK signature verifies cleanly (`Verifies: true`).

- [ ] **Step 3: Write `README.md` and MIT `LICENSE` and commit**

Include:
- Overview of **Ad Skipper** (Liquid Glass UI, Auto-Mute, Auto-Skip with custom delay, No Shorts blocker, Shorts Ad Auto-Swipe, 100% offline).
- Step-by-step **Redmi Note 15 Pro+ / HyperOS China ROM** installation & setup guide (including "Allow restricted settings" for sideloaded APKs, Accessibility Service, Autostart `自启动`, Battery `无限制`, and Lock in Recents).
- Build instructions and Developer Credits (`Developed by Zabid al Muttaki`, `zabid.coder@gmail.com`).

Commit `README.md` and `LICENSE`.

- [ ] **Step 4: Create public GitHub repo, push source, and publish GitHub Release `v1.0.0` with `AdSkipper-v1.0.apk`**

Run using the GitHub plugin's `gh` launcher (`/Users/audiovisual/.gemini/config/plugins/github/skills/github/scripts/gh`):
```bash
GH="/Users/audiovisual/.gemini/config/plugins/github/skills/github/scripts/gh"
"$GH" auth status
"$GH" repo create ad-skipper --public --description "Liquid Glass Android app to mute & skip YouTube ads and block Shorts — built for HyperOS / Redmi" --source=. --remote=origin --push
"$GH" release create v1.0.0 AdSkipper-v1.0.apk --title "Ad Skipper v1.0.0" --notes "Initial release of Ad Skipper (Liquid Glass UI) for Android 12+ / Redmi HyperOS. Download AdSkipper-v1.0.apk to install."
```
Expected: Repo created at `https://github.com/zabid-coder/ad-skipper` and Release `v1.0.0` published with `AdSkipper-v1.0.apk` downloadable directly on the phone!
