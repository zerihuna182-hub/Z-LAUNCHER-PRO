# Z-LAUNCHER PRO — Stage 0 + Stage 1

Kotlin + Jetpack Compose Android home launcher. minSdk 27 (Android 8.1), targetSdk/compileSdk 34.

## Build (Windows 10)
1. Install **Android Studio** (Koala 2024.1 or newer; it bundles JDK 17 and downloads the Android SDK).
2. `File > Open` and choose this folder (the one containing `settings.gradle.kts`).
3. Let Gradle sync (first sync downloads Gradle 8.7 + dependencies; needs internet).
4. Build the APK: `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
   Output: `app/build/outputs/apk/debug/app-debug.apk`
5. Command line (after Studio has generated the wrapper, or after running `gradle wrapper` once):
   `gradlew.bat assembleDebug`   /   `gradlew.bat assembleRelease`

Gradle wrapper: `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.7) and the `gradlew` / `gradlew.bat`
scripts are included. The binary `gradle-wrapper.jar` could not be bundled. Android Studio does not need it
(it reads the properties file and downloads Gradle itself). For command-line builds the scripts regenerate the jar
automatically if a `gradle` command is on your PATH; otherwise just let Android Studio sync once.

Version matrix: Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24, Compose compiler 1.5.14, Compose BOM 2024.06.00
(Compose 1.6.8 / Material3 1.2.1), compileSdk/targetSdk 34, minSdk 27, JDK 17+.

## Install / set as home
- Emulator tip: use an AVD with API 27 (x86) and 2 GB RAM to mimic the target device.
- Install the APK, press Home, choose **Z-LAUNCHER PRO** > *Always*.
- Or open the launcher's own settings screen > *Choose default home app*.

## Release signing
`release` is currently signed with the debug key so it can be installed for testing.
Before sharing it, create your own keystore and replace `signingConfig` in `app/build.gradle.kts`.
Never commit the keystore (`*.jks` is in `.gitignore`).

## Stage 0/1 manual test checklist
| # | Test | Expected |
|---|------|----------|
| 1 | Project syncs and builds | `BUILD SUCCESSFUL` |
| 2 | Install, press Home | Chooser lists Z-LAUNCHER PRO |
| 3 | Choose Always | Home shows clock, app grid, dock over wallpaper |
| 4 | Tap an app on home / in dock | App opens |
| 5 | Swipe up on home | Drawer slides up |
| 6 | Drawer: scroll, search "cam" | List filters; empty search shows "No apps found" |
| 7 | Drawer: tap an app | App opens, returning shows home |
| 8 | Drawer: pull down at top / Back | Drawer closes |
| 9 | Press Home while drawer/settings open | Returns to home |
| 10 | Long-press app > Add to home / dock | Appears; survives app restart |
| 11 | Long-press app > Remove | Removed |
| 12 | Long-press app > App info / Uninstall | System screens open |
| 13 | Long-press empty home area > Launcher settings | Settings opens |
| 14 | Settings: Light / Dark / System | Drawer + settings recolor |
| 15 | Settings: 4/5 columns, labels switch | Home + drawer update |
| 16 | Settings: Reset layout | Defaults restored |
| 17 | Install/uninstall an app from Play/adb | Drawer updates within ~1 s |
| 18 | Rotate device | Portrait is locked in Stage 1 |
| 19 | `adb shell dumpsys meminfo com.zlauncher.pro` on a 2 GB AVD | Record PSS; report it to me |

## Build without Android Studio
**Option A - GitHub Actions (no installs):** create a free GitHub account, make a new repository, upload this
folder's contents (keep the `.github` folder), open the **Actions** tab > *Build APK* > *Run workflow*.
When it finishes, download the **Z-LAUNCHER-PRO-debug-apk** artifact (a zip containing `app-debug.apk`).

**Option B - Windows command line:** install JDK 17 (Temurin), Android command-line tools and Gradle 8.7;
set `ANDROID_HOME`; run `sdkmanager --licenses` and
`sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools"`; then in this folder run
`gradle assembleDebug`. Output: `app\build\outputs\apk\debug\app-debug.apk`.
