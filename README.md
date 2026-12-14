# Zigwisp 2.7

A native Android puzzle game built with Kotlin, Jetpack Compose and Canvas. It runs offline on Android 8.0 or later. No account, ads or network access.

[Setup and installation](SETUP.md) · [Future plan](FUTURE_PLAN.md)

## Play

Tap any part of a line. Its tip must have a clear route straight ahead. The tail follows the bends off the board. A blocked exit costs one of three hearts. Missed taps are free. Clear all paths to unlock the next board. Keep three hearts to earn a perfect clear.

- On a fresh install, a three-step tutorial guides you through the first puzzle. Tap the highlighted arrow at each step, or select **Skip tutorial** to play the same board unaided. The tutorial uses no hints and ignores incorrect taps. Returning players open Home.
- Home offers **Continue**, **Challenge** and **Kids**. Use the moon or sun button on Home or the **Dark mode** switch in Settings. The game remembers your theme.
- Liquid glass cards magnify the blue and violet background in both themes. **High contrast** replaces them with solid panels. **Reduce motion** turns off the card press animation.
- Tap the avatar and name below the Zigwisp logo to open **Profile**. Choose one of 50 avatars, enter a display name of up to 20 characters and tap **Save**. Back discards unsaved edits. The profile and clear counts stay on this device.
- Challenge has 160 levels. Tap a chapter to expand it. Beginner covers 1–10, Medium 11–20, Hard 21–50, Expert 51–100 and Master 101–160. Clearing a level unlocks the next.
- Below the Play button in Challenge, tap **Shapes** for 24 open puzzles or **Practice puzzles** for four introductory boards. The 110 new Challenge boards use silhouettes such as cottages, trees, rabbits and elephants.
- Kids has twelve colorful boards with unlimited hints and no heart penalty. All Shapes and Kids boards are open from the start.
- Tap anywhere along a path, including near its tip. The nearest active arrow responds, even during the opening reveal or while a different arrow exits. Taps equally close to two paths are ignored.
- The clock counts active play from the moment you open a board. During the tutorial it waits for the first correct tap or Skip. Settings, leaving the puzzle and putting the app in the background pause it. The last tap freezes the finish time. Replay and restart reset the clock.
- Hint highlights a safe path and fits the board to the screen. Two hints are available per normal attempt. Kids has unlimited hints and no heart penalty.
- Grid toggles the dots. Pinch or use + and − to zoom between 100% and 500%. Drag to move around and tap the percentage to fit the board.
- Settings controls sound, haptics, contrast, reduced motion and restarting a level. Reduced motion skips the path reveal and confetti.
- Updating from 2.5 or 2.6 keeps all existing layouts, times, unlocks and preferences. Some Challenge numbers have changed because new puzzles appear between the original boards. Upgrading directly from 1.0 keeps completed levels, unlocks and preferences. Individual boards restart because the layouts changed.

## Run and test

Open the project root in Android Studio or run the setup script on macOS or Linux. See [SETUP.md](SETUP.md) for prerequisites, Windows commands and installation help.

    ./setup.sh
    adb install -r app/build/outputs/apk/debug/app-debug.apk

The debug APK is for local installation. For distribution, use a private release signing key and a new version code when updating. Keep keys and credentials out of the repository. The release variant omits the editor.

## Design a level

Choose Challenge on Home, then Level editor in the debug build. Set the grid size before drawing. Tap dots to mark a tail, bends and head. Use only horizontal and vertical segments. Reverse changes the direction. Finish commits the path. Undo reopens the latest path or removes a point. The draft saves between sessions.

Validate checks overlaps and whether all arrows can escape. Play tests the draft without changing campaign progress. Export saves a JSON array with one puzzle using the Android file picker. The exported ID of zero is reserved for playtesting. To replace a campaign board, use its existing asset ID and difficulty from the JSON file (display numbers differ from IDs) and replace its entry in app/src/main/assets/levels.json. Run the tests after changing boards.

## Project map

- Glass.kt draws the shared background, glass surfaces and card press effects.
- Puzzle.kt contains geometry, touch selection, blockers, validation and hints.
- Profile.kt and Avatars.kt provide the profile editor and offline avatar artwork.
- Game.kt holds the game session and DataStore persistence.
- Board.kt handles drawing, animation, zoom, pan and arrow accessibility actions.
- MainActivity.kt, Controls.kt and Panels.kt implement game navigation, feedback and controls.
- app/src/debug contains the editor. app/src/test contains the rule and campaign tests.
- tools/levels.py rebuilds the bundled JSON from starter-levels.json and a fixed random seed. It overwrites manual edits to the bundled file. The APK needs no Python installation.

The Android app ID is unchanged for in-place updates. Run `python3 tools/icon.py` to regenerate the original vector badge, launcher resources and standalone SVG.
