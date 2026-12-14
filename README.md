# Zigwisp 2.3

A native Android puzzle game built with Kotlin, Jetpack Compose and Canvas. It runs offline on Android 8.0 or later. No account, ads or network access.

## Play

Tap any part of a line. Its tip must have a clear route straight ahead. The tail follows the bends off the board. A blocked exit costs one of three hearts. Missed taps are free. Clear all paths to unlock the next board. Keep three hearts to earn a perfect clear.

- Home opens on launch. Play or continue the suggested puzzle, choose a mode, open Settings or try four practice puzzles. From a board, go back to its level list, then back again for Home.
- Beginner has 10 puzzles with 3–12 arrows. Medium has 10 with 13–22 arrows. Challenge has 30 levels, opening with a 28-arrow heart and ending with a 136-arrow heart. The first level in each mode is available immediately. Clearing a level unlocks the next one in that mode.
- Shapes has eight expert silhouettes. Kids has twelve colorful boards with unlimited hints and no heart penalty. All shapes and Kids boards are open from the start.
- Tap anywhere along a path, including near its tip. The nearest active arrow responds, even during the opening reveal or while a different arrow exits. Taps equally close to two paths are ignored.
- The clock counts active play from the moment you open a board. Settings, leaving the puzzle and putting the app in the background pause it. The last tap freezes the finish time. Replay and restart reset the clock.
- Hint highlights a safe path and fits the board to the screen. Two hints are available per normal attempt. Kids has unlimited hints and no heart penalty.
- Grid toggles the dots. Pinch or use + and − to zoom between 100% and 500%. Drag to move around and tap the percentage to fit the board.
- Settings controls sound, haptics, contrast, reduced motion and restarting a level. Reduced motion skips the path reveal and confetti.
- Installing Zigwisp 2.3 over Zigwisp 2.2, Zigwisp 2.1 or Arrow Puzzle 2.0 keeps saved games, unlocks and preferences. Upgrading directly from 1.0 keeps completed levels, unlocks and preferences. Individual boards restart because the layouts changed.

## Run and test

Open the project root in Android Studio, select the app configuration and run on an Android device or emulator. The project uses the Gradle wrapper and Android SDK 36. Set JAVA_HOME to a compatible JDK and ANDROID_HOME to the SDK if building from a terminal.

    ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
    adb install -r app/build/outputs/apk/debug/app-debug.apk

The debug APK is for local installation. For distribution, use a private release signing key and a new version code when updating. Keep keys and credentials out of the repository. The release variant omits the editor.

## Design a level

Choose a mode on Home, then Level editor in the debug build. Set the grid size before drawing. Tap dots to mark a tail, bends and head. Use only horizontal and vertical segments. Reverse changes the direction. Finish commits the path. Undo reopens the latest path or removes a point. The draft saves between sessions.

Validate checks overlaps and whether all arrows can escape. Play tests the draft without changing campaign progress. Export saves a JSON array with one puzzle using the Android file picker. The exported ID of zero is reserved for playtesting. To replace a campaign board, assign its existing ID and difficulty and replace its entry in app/src/main/assets/levels.json. Run the tests after changing boards.

## Project map

- Puzzle.kt contains geometry, touch selection, blockers, validation and hints.
- Game.kt holds the game session and DataStore persistence.
- Board.kt handles drawing, animation, zoom, pan and arrow accessibility actions.
- MainActivity.kt, Controls.kt and Panels.kt implement game navigation, feedback and controls.
- app/src/debug contains the editor. app/src/test contains the rule and campaign tests.
- tools/levels.py rebuilds the bundled JSON from starter-levels.json and a fixed random seed. It overwrites manual edits to the bundled file. The APK needs no Python installation.

The Android app ID is unchanged for in-place updates. Run `python3 tools/icon.py` to regenerate the original vector badge, launcher resources and standalone SVG.
