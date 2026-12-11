# PR Review: #6 — Versione 0.3.0: colore di Avanti secondo il punto del brano, layout orizzontale

**Reviewed**: 2026-12-11
**Branch**: release/v0.3.0 → main
**Decision**: APPROVE (after the fixes below)

## Summary

The next button now shows where the player is in the song (green at the top, yellow while
playing, red at the end, when it must be held to move on), and in landscape the two stage
buttons move to the sides at full height so the chart keeps the height that remains. The
logic lives in `PageTurn.progress` and is unit tested; the layout is covered by Robolectric
(800x360 dp landscape) and by the device test on the emulator. Two findings came up during
the review and were fixed on the branch.

## Findings

### CRITICAL
None.

### HIGH
None.

### MEDIUM

1. **Rotating the phone in the middle of a song jumped back to the top**
   (`ui/ViewerScreen.kt`). In landscape the chart sat in a different place of the Compose tree,
   so it was recreated, reloaded and lost its scroll position: on the emulator, page 3/3 in
   portrait became 1/8 in landscape. Fixed: the chart always sits in the same place and only
   the buttons around it change. RED on the emulator in the device test («tornato in cima
   (2/2 > 1/6)»), GREEN after the fix («rotazione 2/2 > 3/6 > 2/2»).

### LOW

1. **«Avanti ▶» could be cut off in the narrow side button** (`NextButton`). With a large
   system font the one-line label did not fit in the 144 dp landscape button. Fixed: the label
   wraps, like «◀ Indietro».

## Checks made during the review

- Before the chart is measured the button is green (START) and enabled, as before; a song
  that fits in one screen is red at once, so the hold hint is shown right away.
- Last song at the end: the button is disabled (grey) and TalkBack says «Fine della scaletta».
- Contrast: black on green and on amber, white on red (22 sp bold, large text): all above the
  3:1 WCAG AA threshold for large text. The colour is never the only cue: the label changes
  to «tieni premuto ▶ TITOLO» and the state is announced.
- Landscape is decided from the available size (`maxWidth > maxHeight`), so it also works in
  split screen and on tablets.
- The update installs over 0.2.1 (same stable key) and keeps the imported library.

## Validation Results

| Check | Result |
|---|---|
| Kotlin compile and unit tests (`./gradlew :app:testDebugUnitTest`) | Pass, 63 tests |
| Release build (`./gradlew :app:assembleRelease`) | Pass |
| Device test, extra paths (emulator, AURA zip) | Pass, rotation keeps the page, Avanti on the right in landscape |
| Device test, full walk of both setlists | See PR checks / release notes |

## Files Reviewed

- Modified: `logic/PageTurn.kt`, `ui/ViewerScreen.kt`, `PageTurnTest.kt`, `StageSmokeTest.kt`,
  `tools/prova_telefono.py`, `docs/TabReader.md`, `app/build.gradle.kts`
