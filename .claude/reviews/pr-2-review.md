# PR Review: #2 — Tab Reader 0.1.1: schede accordi leggibili sul telefono

**Reviewed**: 2026-12-10
**Branch**: hotfix/v0.1.1 → main
**Decision**: APPROVE

The owner merged PR #2 (commit 42b4ed7, merge 46c2b56) and published release `0.1.1` from
`main` while this review was still running on the device. The fix it ships was verified on the
device with the published APK. The MEDIUM findings and the device test came after the merge.
They are fixed on `release/v0.1.2` (version 0.1.2, versionCode 3).

## Summary

With 0.1.0, every chord chart on the phone showed «Scheda non leggibile». The hotfix replaces the
ChordPro directive and chord regexes, which Android's ICU engine rejected, with plain string
parsing. A test now keeps such regexes from coming back. The review went beyond the diff: the app
was run on a real Android 15 system (emulator, x86_64 image) with the band's real library zip,
first with the published 0.1.0 APK to reproduce the failure, then with the 0.1.1 build.

## Root cause

The directive regex `^\{\s*([A-Za-z_]+)\s*(?::\s*(.*?))?\s*}$` had an unescaped closing `}`.
The JVM accepts it, so all 51 JVM and Robolectric tests were green. On Android the pattern
fails to compile. The `ChordPro` object then fails to initialise (`ExceptionInInitializerError`,
and `NoClassDefFoundError` on every later use), and every chart shows the error.

## Findings

### CRITICAL
None.

### HIGH
- **Tests ran only on the JVM, never on Android** (fixed in this PR). This is how 0.1.0 shipped
  broken with a green CI. Fixes:
  - `AndroidRegexTest` fails on any app `Regex(...)` with unescaped braces.
  - `tools/prova_telefono.py` runs the release APK on a real Android with the real library zip.
    It imports through «Apri con» and through the «Importa» button and file picker. It opens
    every song of every setlist with the pedal key. It checks search, reopening the app, volume
    keys, A+/A− and rotation, then reads the crash log.
  - It is now a required pre-release step (README).

### MEDIUM
- **«◀ Indietro» wrapped onto two lines** (`ViewerScreen.kt`, `BottomBar`). The cause was the
  default button padding (24dp per side) at 22sp. Fixed with 8dp padding and 20sp. A first
  attempt also set `softWrap = false`. This was reverted during review: on small phones or with
  large system fonts the label would be clipped instead of wrapped. Verified on the device at
  font scale 1.0 and 1.3.
- **Changing the system font size reset the app to the home screen** (`AndroidManifest.xml`).
  `fontScale` was missing from `configChanges`, so the activity was recreated and the open song
  was lost. Fixed: the song stays open (verified on the device at font scale 1.3).

### LOW
- **Upgrading from 0.1.0 may fail to install.** There are no signing secrets in the repository
  settings, so each release is signed with a key generated in CI. A different key on 0.1.1
  blocks the update. The guide's «Novità 0.1.1» section explains the workaround: uninstall,
  install, re-import the zip. A permanent fix needs `tools/imposta-firma.sh`, run once by the
  owner. It creates the key and stores the four `TABREADER_*` secrets; it cannot be done from
  here without the owner's credentials.

## Validation Results

| Check | Result |
|---|---|
| Kotlin unit and Robolectric tests (`./gradlew :app:testDebugUnitTest`) | Pass, 52 tests |
| Python tests (`tools/test_*.py`) | Pass |
| Release build (`./gradlew :app:assembleRelease`) | Pass |
| Device, 0.1.0 APK from the release | Fail as expected: 25 of 25 ChordPro charts «Scheda non leggibile» |
| Device, 0.1.1 build, both setlists (22 + 6 songs) | Pass: 28 songs opened, no errors, no crash |
| Device, extra flows (file picker import, search, reopen, volume keys, A+/A−, rotation, font scale 1.3) | Pass |
| `AndroidRegexTest` on the 0.1.0 code | Fail as expected (finds the `ChordPro.kt` regex) |
| CI on the PR | Pass |
| Device, published `TabReader-0.1.1.apk` from release `0.1.1` (CI signature) | Pass: 28 songs, both setlists, all extra flows, no crash |

## Files Reviewed

- `app/src/main/java/com/darkglassd3v/tabreader/logic/ChordPro.kt` — Modified
- `app/src/test/java/com/darkglassd3v/tabreader/logic/AndroidRegexTest.kt` — Added
- `app/src/main/java/com/darkglassd3v/tabreader/ui/ViewerScreen.kt` — Modified
- `app/src/main/AndroidManifest.xml` — Modified
- `app/build.gradle.kts` — Modified (0.1.1, versionCode 2)
- `tools/prova_telefono.py` — Added
- `docs/TabReader.md`, `README.md` — Modified
