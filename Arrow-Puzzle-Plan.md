# Arrow Puzzle | Android development plan

## 01. Native Android with Kotlin

> Build a three-level prototype on a real phone first. Test whether players enjoy spotting the next clear exit and whether the board reacts immediately. Expand to 10 levels before committing to 30.

### The technology decision

Use Kotlin in Android Studio. Build the screens with Jetpack Compose and draw the board with Compose Canvas. The board changes only after a gesture, so it can rest between moves. Use the same Kotlin rules for play, previews, level checks and hints.

| Option | Fit for this game | Main trade-off |
| --- | --- | --- |
| Kotlin + Compose | Selected. Native Android UI, custom drawing and device profiling. | The UI is built in code. A visual level editor takes separate work. |
| Flutter + Dart | Good fit for a turn-based puzzle with a future iOS release. | Adds a second toolchain to the existing Android setup. |
| Godot + GDScript | Strong alternative if a visual scene editor becomes the priority. | Introduces a game engine and its own scripting workflow. |
| Unity + C# | Useful for a team already building scenes and effects in Unity. | The small grid needs few of its engine features. |

### What you can edit visually

Use Android Studio previews to inspect the game at different sizes. Build a separate level editor into the debug version. Draw a path through grid points, choose its head and press Play to try the puzzle. The public build will contain only the game.

### First release

Aim for a free, offline, portrait-first puzzle game with 30 levels, three hearts per attempt, free retries, hints, local progress and optional sound and vibration. A session should fit into a short break. Defer accounts, ads, cloud sync, leaderboards and purchases until people want more levels.

**Decision checkpoint.** Kotlin and tap-to-clear controls are confirmed. The heart penalty, hint allowance, 30-level scope and schedule are proposals to test with players.

References: [Compose drawing](https://developer.android.com/develop/ui/compose/graphics/draw/overview) · [Previews](https://developer.android.com/develop/ui/compose/tooling/previews) · [Flutter games](https://docs.flutter.dev/resources/games-toolkit) · [Godot](https://godotengine.org/) · [Unity 2D](https://docs.unity3d.com/6000.1/Documentation/Manual/2d-game-creation-wokflow.html)

## 02. The game screen

> Tap anywhere on a winding arrow. If the way ahead of its tip is clear, the whole line follows its head off the board. Clear every arrow to win.

[Level 8 screen design](output/pdf/Arrow-Puzzle-UI.pdf)

### Level 8 walkthrough

The screen shows a real 9-column by 12-row board. The top-left arrow can leave immediately. Tap it and its tail follows the bends until it vanishes. The counter changes from 12 to 11.

The left-facing arrow near the upper center has a vertical line in its way. Remove the left-facing path along the left edge first. The upper arrow can now exit.

### Visual hierarchy

**Header.** Keep the level centered between Back and Settings. Below it, show the remaining arrow count, three hearts and difficulty.

**Board.** Use an open, near-white field. Draw navy paths with round joins, round tails and filled triangular tips. Pale dots mark open positions. Leave space between the header, board and actions.

**Controls.** Place two round buttons within thumb reach. Hint highlights one free path. Grid hides or restores the dots without moving the arrows.

### Design values

Use #FBFCFF for the background, #0D1942 for paths, #CBD5E1 for dots, #2278F8 for actions and #FF3B52 for hearts. At 390 dp wide, start with a 39 dp grid pitch, 5.4 dp stroke and 16 dp arrowheads. Scale the board to fit within system insets.

## 03. How each tap should feel

> The head determines the exit direction. Bends belong to the trailing line. A blocked arrow should show exactly what stopped it.

### From first launch to replay

| Screen | Main action | Design detail |
| --- | --- | --- |
| First launch | Start level 1 | Pulse the only path. Show “Tap the arrow to set it free.” Remove the prompt after success. |
| Game | Tap a line or its head | Keep the board centered. Show one brief tip about blockers in level 3. |
| No hearts left | Retry | Restart the same layout with three hearts. No waiting, payment or lost unlocks. |
| Completion | Next level or replay | Let the last tail disappear, then offer Next. Show a perfect-clear mark for keeping all hearts. |
| Home and levels | Continue or replay | Save unfinished progress. Show cleared levels and the next unlocked puzzle. |
| Settings | Tune feedback | Sound, haptics, reduced motion, high contrast, tutorial, privacy and credits. |

### Input and feedback

- Find the nearest segment or head within 18 dp of the touch. Highlight it blue on press. Confirm once on release. Ignore empty space, ties, second fingers, drags and canceled touches.
- For an open exit, extend the tip straight and trim the tail by the same distance. Animate along the bends for about 220 to 450 ms. Clip at the board edge and play a light click.
- For a blocked exit, nudge the line, outline the first obstruction and remove one heart. Leave both paths in place. Cancel repeated taps during feedback. Never charge for a missed touch.
- Give two free hints per fresh attempt. A hint pulses a removable line without clearing it. Use a ring and a spoken cue as well as color. Reduced motion replaces travel with a short fade.
- Keep controls at least 48 dp across. Provide TalkBack actions for each arrow with its location and direction. On dense boards, support pinch zoom and panning without triggering taps.

References: [Compose gesture handling](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures) · [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/principles)

## 04. Ten puzzles to test first

> Start with levels 1, 3 and 8. Test whether players recognize a tappable line, understand a blocked exit and can follow a longer path through several bends.

### Starter pack

The [starter-levels.json](starter-levels.json) file stores each path as a tail, corners and head. Coordinates start at the upper left. A letter identifies a path in the editor. Each group below can be cleared in any order after all earlier groups are gone. Letters stay off the player screen.

| Level | Grid | Clear groups in order | Lesson |
| --- | --- | --- | --- |
| 01 | 4 x 5 | A | Tap a bent path |
| 02 | 5 x 6 | AB | Either exit works |
| 03 | 5 x 6 | AC / B | Find the first blocker |
| 04 | 5 x 6 | AC / BD | Read both directions |
| 05 | 6 x 8 | CDE / AB / F | Open the last exit |
| 06 | 7 x 9 | CEF / ABD / G | Follow longer paths |
| 07 | 8 x 10 | ACFG / BI / H / DE | Look several steps ahead |
| 08 | 9 x 12 | ACDKL / B / FH / EIJ / G | Match the screen design |
| 09 | 9 x 12 | CDFHI / BGM / KL / A / EJ | Scan across the board |
| 10 | 10 x 13 | IMN / BFO / CHK / EJL / DG / A | Solve a six-stage chain |

### Expand to 30 levels

**Levels 11 to 20.** Use up to 16 arrows. Alternate boards with many open exits and boards with a single opening. Increase the number of bends gradually. Follow a difficult board with a short one.

**Levels 21 to 30.** Introduce original silhouettes, such as a kite or a leaf, made of up to 24 winding paths. Enable zoom for small screens. Preserve enough space to distinguish adjacent heads and tails.

**Curation.** Reject overlapping paths, cycles and duplicate layouts. Measure completion time, blocked taps, hints and retries in playtests. Cut difficulty caused by tiny targets or unclear line endings.

## 05. Kotlin architecture and tools

> Keep the rules independent of Android. A tap, a test, a hint and the visual editor should all produce the same board from the same starting position.

### Responsibilities

| Part | Implementation plan |
| --- | --- |
| Game rules | Store ordered grid points per path in pure Kotlin. Expand bends into occupied cells. Track active path IDs and each head’s exit direction. |
| Game session | A ViewModel exposes StateFlow for active paths, hearts, hints and completion. Handle input once and animate the accepted move separately. |
| Board rendering | Compose Canvas draws cached paths and triangular heads. Use the same coordinates for drawing, hit testing and accessibility overlays. |
| Levels and saves | Bundle versioned JSON in assets. Store unlocked levels, settings, active paths, hearts and hints in DataStore. Preserve completed IDs across updates. |
| Level editor | Put the tool in the debug source set. Share the board, rules and solver. Export validated JSON and keep solution metadata in tests. |

### Checking exits and choosing hints

Extend a ray from the head in the direction of the final segment. Walk one cell at a time until reaching an occupied cell or the edge. The first occupied cell identifies the blocker. Reject designs where the ray crosses its own path.

Build a list of blocking paths for each arrow. Repeatedly remove all arrows with no remaining blockers. Reject a level if any paths remain when progress stops. Removing an arrow only opens space, so every free arrow is safe. Prefer a hint that frees the most other paths.

Commit each tap once. Save the resulting state separately from animation frames. After an interruption, restore that state, including the heart count. Show completion only after the final path leaves.

### Visual editor workflow

- Choose a grid size. Draw horizontal and vertical segments. Drag corners, reverse a path or erase it. Switch to play mode without losing the draft.
- Run Validate to show open exits, blocker chains and a replay. Flag duplicates, missing IDs, invalid cells and oversize boards. Block export of unsolvable levels.
- Save drafts separately. On export, load the new pack in a clean build and replay the solution automatically before adding it to the release.

References: [Compose drawing](https://developer.android.com/develop/ui/compose/graphics/draw/overview) · [Drawing performance](https://developer.android.com/develop/ui/compose/performance/modifier-phases)

## 06. Prove the quality on phones

> These are proposed acceptance targets. Measure an optimized build on physical phones before claiming a frame rate or input latency.

### Performance scorecard

| Test | Target for the first release | How to check |
| --- | --- | --- |
| Frame pacing | At 60 Hz, aim for 16.7 ms per frame. At active 120 Hz, aim for 8.3 ms. | Run Macrobenchmark on Android 12 or newer. Target a 95th percentile frame overrun at or below zero. Inspect the slowest 1%. |
| Touch response | Show a press highlight within 50 ms for at least 95% of touches. | Record 50 touches per device with a high-speed camera. Count frames from finger contact to visible feedback. |
| Startup | Reach a playable board within 2 seconds on the midrange test phone in 9 of 10 cold starts. | Time from launch to the first interactive board. Separate fresh installs from returning sessions. |
| Endurance | No crash, freeze, lost save or continuing memory growth over 20 minutes. | Loop the densest level, retry, toggle dots, use hints and background the app. Compare memory after warm-up and at the end. |

### Fix the slow path first

Cache geometry by board size. Read animation progress during drawing and avoid rebuilding the screen on every frame. Preload short sounds. Stop drawing when idle. If a trace shows stutter, isolate input, state changes, rendering and file work before changing the renderer.

### Release checklist

- [ ] Run rule tests for blockers, bends, exit rays, cycles, missed taps, lost hearts and the last path. Replay all solutions. Verify every hint leads to a win.
- [ ] Test small and large screens, an older budget phone, a midrange 60 Hz phone and a high-refresh device. Record model, OS, refresh rate and build.
- [ ] Test rapid taps, pinch zoom, interrupted animations, process death, offline launch, upgrades and corrupted saves. Restore the last valid position or safely restart that level.
- [ ] Test TalkBack, large text, reduced motion, silent mode and touch targets. Resolve all reproducible crashes and progress-loss defects.

References: [Android frame timing](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics) · [Slow rendering](https://developer.android.com/topic/performance/vitals/render)

## 07. Build and release roadmap

> Allow six development weeks for one developer familiar with Kotlin working about 25 hours per week. Budget additional calendar time for closed testing, production access and store review.

### Proposed schedule

| Week | Deliverable | Ready when |
| --- | --- | --- |
| 1 | Kotlin rules and phone prototype | Levels 1, 3 and 8 play on a phone. At least 4 of 5 new players clear level 3 unaided after the tutorial. |
| 2 | Ten-level game | Tap, hearts, retry, hint, grid, completion and resume work. All ten solutions replay in tests. |
| 3 | Visual level editor | A designer can paint, validate, play and export a board without changing Kotlin. |
| 4 | Full campaign | 30 curated boards, settings, accessibility and original audio are ready for testers. Recruit testers early. |
| 5 | Performance and beta | Profile the signed build, fix stutter, run internal testing and start the closed test once stable. |
| 6 | Release candidate | Retest fixes, finish the listing and review feedback. Submit only after all applicable testing and access requirements are met. |

### Google Play preparation

- [ ] Verify the developer account and device requirements. A new Play Console account carries a one-time US$25 registration fee. Budget separately for any purchased assets, tester devices and labor.
- [ ] Choose the package ID, protect the upload key, configure Play App Signing and test a signed Android App Bundle. Target at least API 36 for a new phone app under the December 2026 rules. Recheck before upload.
- [ ] Prepare the icon, screenshots, feature graphic, descriptions and support email. Complete rating, audience, ads and Data safety declarations. Link the privacy policy in Play Console and make it available in the game.
- [ ] For personal accounts created after November 13, 2023, keep at least 12 testers opted in continuously for 14 days before applying for production access. Document feedback and fixes. Allow time for review.

**After launch.** Watch Android vitals and player feedback. Fix crashes and confusing levels first. If players finish the campaign and ask for more, test another chapter before investing in paid packs.

References: [Account](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en) · [Target API](https://developer.android.com/google/play/requirements/target-sdk) · [Signing](https://developer.android.com/studio/publish/app-signing) · [App content](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en) · [Privacy](https://support.google.com/googleplay/android-developer/answer/10144311) · [Closed test](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
