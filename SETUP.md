# Set up Zigwisp

Use this guide to build Zigwisp 2.7 from source and run it on an Android phone or emulator. If you already have a debug APK, skip to [Install and check the game](#install-and-check-the-game).

## Get the source

Use a GitHub account with access to the private repository. Skip this step if you already have the project open.

```sh
git clone https://github.com/ggamit1/zigwisp.git
cd zigwisp
```

Run commands from the folder containing `gradlew` and `settings.gradle.kts`.

## Prepare Android Studio

1. Install Android Studio and open the project folder. Let Gradle sync finish.
2. In SDK Manager, install Android SDK Platform 36, Build Tools 36.0.0 and Platform Tools. For an emulator, also install Android Emulator and a system image for API 26 or higher.
3. Use Android Studio’s bundled JDK for Gradle. The verified macOS build used JDK 25.0.4. The app targets Java 17 bytecode.
4. Select the **app** configuration and a connected device or virtual device, then choose **Run**.

The repository includes the Gradle 9.6.0 wrapper and all game assets. The first build needs network access to download missing dependencies. The game runs offline. Python is only needed to regenerate assets.

## Build and test in a terminal

On macOS or Linux, run the [setup script](setup.sh).

```sh
./setup.sh
```

It builds the debug APK, runs unit tests and Android lint, and compiles the release Kotlin code. It leaves installation to you. After the first successful build, use `./setup.sh --offline` to reuse cached dependencies.

If the script cannot find your tools, set `JAVA_HOME` and `ANDROID_HOME` to your installation paths. For a standard macOS installation, use the following commands.

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
./setup.sh
```

On Windows, set the same environment variables to your local JDK and Android SDK folders, then run the equivalent wrapper command in PowerShell.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:compileReleaseKotlin
```

| Output | Project-relative path |
| --- | --- |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Unit test report | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Lint report | `app/build/reports/lint-results-debug.html` |

## Install and check the game

Use a phone or emulator running Android 8.0 (API 26) or later. To install directly on a phone, copy the APK to it and open the file. For a USB install, enable USB debugging, approve the computer on the phone and run these commands with Platform Tools on your PATH.

```sh
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.advika.arrowpuzzle/.MainActivity
```

If multiple devices appear, add `-s SERIAL` immediately after `adb` in the install and launch commands. Replace `SERIAL` with the target device ID.

1. A fresh install opens the tutorial on Challenge Level 1. Try **Skip tutorial** to play normally. Returning players can open **Challenge → Beginner → Level 1**.
2. Open Settings, wait a few seconds and return. The timer should resume from where it paused.
3. Clear the rightmost upward arrow, the top horizontal arrow and the remaining bent arrow. Check the finish time and three hearts.
4. Start Level 2, clear a path and return to Home. **Continue** should restore the remaining paths and elapsed time.
5. Switch to dark mode using the moon on Home. Relaunch the game, check that the theme persists and tap the sun to return to light mode.
6. Tap **Player** below the logo, change the display name, select an avatar and tap **Save**. Check that the profile persists on relaunch. Change it again and use Back to verify that unsaved edits are discarded.
7. In Challenge, expand Hard, Expert and Master. Check for 30, 50 and 60 levels. Open **Shapes** below the Play button, try Cottage and return to Home to check that Continue restores it.
8. Check the glass cards in both themes. In Settings, enable High contrast and verify that the waves disappear and the controls have solid backgrounds. Turn High contrast off to restore the glass effect.

## Common issues

| Symptom | What to check |
| --- | --- |
| SDK location missing | Check `ANDROID_HOME` or the `sdk.dir` entry in the local, untracked `local.properties` file. |
| Gradle cannot resolve a dependency offline | Run the build again with network access and omit `--offline`. |
| Android rejects an update due to a signing conflict | Use an APK signed with the same key as the installed copy. Uninstalling the existing game erases local progress. Use a separate emulator to test a different signature. |
| Level editor is missing | Scroll to the bottom of Challenge in the debug build. The release build omits the editor. |

For distribution, use a signed release build and increment `versionCode` in [app/build.gradle.kts](app/build.gradle.kts). Keep signing keys and credentials outside the repository.
