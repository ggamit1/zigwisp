# Zigwisp future plan

Zigwisp 2.5 has 50 Challenge levels, 12 Kids boards, eight bonus Shapes and four practice boards. It includes a skippable tutorial, light and dark themes, a local profile with 50 avatars, saved progress and a timer that measures active play. The priorities below are proposals. No release dates have been set.

## First priority — reliable play on real phones

Players have reported missed taps. Version 2.3 includes wider touch targets and accepts input during animations. The next step is to check whether those changes solve the problem on the phones where it happened.

| Check | How to test | Passing result |
| --- | --- | --- |
| Rapid taps | On Challenge 1 after skipping the tutorial, tap the rightmost arrow and then the top arrow before the first exit animation finishes. | Both arrows leave and the player keeps three hearts. |
| Dense boards | On Challenge 50, test tips, corners, empty space and the gap between neighboring paths at 100% and 500% zoom. | A clear target selects the intended path. Ties, empty lanes and pinch gestures cost no hearts. |
| Timing and saves | Pause in Settings, background the app, switch modes, then return to the puzzle. Repeat after closing the app from Home. | Only active play counts. Paths, hearts, hints and elapsed time return together. The final tap freezes the clock. |
| Accessibility | Use TalkBack, large text, high contrast and reduced motion on a small screen. | Players can identify direction and blockers, send an arrow, read the timer and reach every control. |

Record the phone model, Android version, app version, level, zoom and exact steps for each failure. Add a regression test for each reproducible bug. Fix progress loss and unintended heart deductions before adding more puzzles.

## Next — personal bests and clearer goals

- [ ] Save the fastest completed time for each puzzle on the device. Keep it separate from the current attempt so a restart or slower replay preserves the record.
- [ ] Show the finish time and previous best together on the completion screen. Show a new record only when the player beats a saved time.
- [ ] Let players hide the live clock while retaining the finish time. Keep Kids mode free of time limits.
- [ ] Test upgrades from 2.3. Leave old records blank when a complete timed run cannot be established. Verify that switching modes never mixes records.

## Later — expand the puzzle collection

1. Playtest the transitions from Challenge 10 to 11 and from 20 to 21. Record retries, hint use and where players lose track of a path. Use those observations to decide where extra boards would help.
2. Prototype a small pack of new silhouettes in the debug editor. Give each new board a stable ID and keep existing layouts unchanged so saved attempts remain valid.
3. Extend the level generator, mode ranges, navigation and tests together. Check every new board for duplicate paths, overlaps and deadlocks. Verify that hints and random legal moves both lead to a clear.
4. Consider a daily offline puzzle drawn from validated boards. Keep daily results separate from campaign progress and test date changes before release.

## Before shipping an update

- [ ] Run the [setup checks](SETUP.md#build-and-test-in-a-terminal) and review lint findings, including any checks skipped by the installed tooling.
- [ ] Test a fresh install and an in-place upgrade with an unfinished puzzle, completed levels and changed preferences.
- [ ] Confirm that a signed release build works offline and excludes the debug editor.
- [ ] Update the version, [README](README.md), screenshots and release notes to reflect the features that shipped.

The [original Android development plan](Arrow-Puzzle-Plan.md) records the early design and prototype decisions.
