# PR Review: #4 — Versione 0.2.0: brano che cambia solo tenendo premuto, schede in notazione inglese

**Reviewed**: 2026-12-11
**Branch**: release/v0.2.0 → main
**Decision**: APPROVE (after the fix below)

## Summary

The viewer no longer changes song on a short press at the end of a song: a press only turns
pages and a hold changes song anywhere, with a double press at the end of a song for pedals that
do not repeat a held key. The normalizer now writes every chart in English notation and lets a
hand-written `.cho` file replace the Word charts of a song. The logic is small, well split
between `PageTurn`, `KeyPresses` and the activity, and covered by unit, Robolectric and device
tests. One LOW finding in the normalizer was fixed on the branch.

## Findings

### CRITICAL
None.

### HIGH
None.

### MEDIUM
None.

### LOW

1. **Second glued chord left in Italian when followed by a bass note, «maj» or «m»**
   (`tools/normalize.py`, `_GLUED`). In a Word chart where two chords are written without a
   space, such as `LA-SOL/SI` or `MI-DOmaj7`, the second chord was not split off, so the chart
   would show `AmSOL/B` or `EmDOmaj7` instead of `Am G/B` or `Em Cmaj7`. The AURA charts do
   not contain such a case today. Fixed: the split now also happens before `/`, `m` and `maj`.
   RED in 4ef0509 (`AmSOL/B`, `EmDOmaj7`, `DmSIm`), GREEN in 8753264 (21 tests); the
   regenerated AURA library is identical to the one tested on the emulator.

## Checks made during the review

- Held key with repeats: the first repeat changes song, later repeats and the release do
  nothing (`KeyPresses.down`/`up`); a lost key release is reset by the next fresh press.
- Double press: only counts when the first press stayed put (end or top of the song) and the
  second comes within 600 ms; after a song change the window closes, so a third press turns
  the page again.
- Last song or first song: a hold stays put instead of failing.
- TalkBack: both stage buttons expose the press and hold actions («Pagina dopo», «Brano dopo»).
- The `_GLUED` regex has no braces and only runs on the desktop normalizer, so the Android ICU
  issue fixed in 0.1.1 does not apply.
- No band material in git: the `.cho` charts live in `files/`, which is ignored.

## Validation Results

| Check | Result |
|---|---|
| Kotlin compile and unit tests (`./gradlew :app:testDebugUnitTest`) | Pass |
| Release build (`./gradlew :app:assembleRelease`) | Pass |
| Python tests (`python3 -I -m unittest discover -s tools`) | Pass, 21 tests |
| Device test, full (`tools/prova_telefono.py`, AURA zip, Android 15 emulator) | Pass, 28 songs in 2 setlists |
| Device test, extra paths after the last build | Pass, including hold on «Avanti» and on the left half |

## Files Reviewed

- Modified: `MainActivity.kt`, `logic/PageTurn.kt`, `ui/ViewerScreen.kt`, `PageTurnTest.kt`,
  `StageSmokeTest.kt`, `tools/normalize.py`, `tools/test_normalize.py`,
  `tools/prova_telefono.py`, `docs/TabReader.md`, `README.md`, `app/build.gradle.kts`
- Added: `logic/KeyPresses.kt`, `KeyPressesTest.kt`
