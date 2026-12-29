# PR Review: #7 — Versione 0.3.1: A− e A+ a ogni tocco, pedale veloce, punto del brano

**Reviewed**: 2026-12-30
**Branch**: hotfix/v0.3.1 → main
**Decision**: APPROVE (after the fix below)

## Summary

The font buttons did nothing on charts whose widest line already filled the screen, because the
chosen size was fitted to the width again. They now scale the automatic size by a percentage
that is remembered per song. Fast pedal presses add up, the top line stays in place when the
chart changes height, an interrupted import falls back to the previous library, and the release
workflow refuses to publish an APK signed with a different key. One finding was fixed on the
branch.

## Findings

### CRITICAL
None.

### HIGH
None.

### MEDIUM
None.

### LOW

1. **The scroll target survived a change of part** (`ui/ViewerScreen.kt`, `heading`). Switching
   part while a page was still scrolling left the old target in place, so the next press in the
   new part started from it. Fixed: the target is reset with the part.

## Checks made during the review

- Every step from 50% to 200% gives a different size, also for charts already shrunk to fit.
  Tablature scales the same way and scrolls sideways when wider than the screen.
- A press while the page is arriving at the end of the song is not counted as the first of the
  two presses that change song, so a nervous foot does not skip a song.
- The sizes chosen with earlier versions are no longer used: every song starts at automatic.
- Robolectric measured text with fake metrics by default; the UI tests now use native graphics,
  otherwise two of the new tests passed without the fix.
- Release workflow run by hand on the branch, check only: the certificate matches the one of
  0.2.1 and 0.3.0, nothing was published. The refusal paths (secrets missing on a tag, different
  certificate) were read but not run.

## Validation Results

| Check | Result |
|---|---|
| Kotlin compile and unit tests (`./gradlew :app:testDebugUnitTest`) | Pass, 77 tests |
| Release build (`./gradlew :app:assembleRelease`) | Pass |
| Python tests | Pass, 21 tests |
| Device test, extra paths (Android 15 emulator, AURA zip) | 0.3.0 fails («A+ non cambia la grandezza»), 0.3.1 passes |
| Device test, full walk of both setlists | Pass, 28 songs |
| Update over 0.3.0 without uninstalling | Pass, library still there |

## Files Reviewed

- Modified: `logic/ChartFit.kt`, `logic/PageTurn.kt`, `logic/LibraryStore.kt`,
  `ui/ViewerScreen.kt`, `ChartFitTest.kt`, `PageTurnTest.kt`, `LibraryStoreTest.kt`,
  `StageSmokeTest.kt`, `tools/prova_telefono.py`, `.github/workflows/release.yml`,
  `docs/TabReader.md`, `README.md`, `PROJECT-CONTEXT.md`, `TODO.md`, `app/build.gradle.kts`
