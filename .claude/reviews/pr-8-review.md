# PR Review: #8 — Versione 0.4.0: pedaliera bluetooth o MIDI, PDF ingranditi, ripresa dal brano

**Reviewed**: 2026-12-30
**Branch**: release/v0.4.0 → main
**Decision**: APPROVE (after the fixes below)

## Summary

Any pedal controller can now drive the viewer: the «Comandi» screen learns a key (Bluetooth or
USB keyboard) or a MIDI message (note, control change, program change) for each command. Keys
and MIDI meet in `StageInput`; the parsing and the rules live in `logic` and are unit tested.
PDFs can be zoomed and are drawn page by page, the preferred PDF part follows the player through
the setlist, and the app reopens on the song it was closed on. Four findings came up while
reading the code again and were fixed on the branch.

## Findings

### CRITICAL
None.

### HIGH

1. **Doubled «Brano dopo» near the end of the setlist closed the app** (`ui/ViewerScreen.kt`).
   Several messages arriving before the screen was redrawn moved the index past the last song.
   Fixed: every song change is kept inside the setlist. RED: `IndexOutOfBoundsException`.

### MEDIUM

2. **A MIDI device could stay open twice** (`MidiInput.kt`). If the app was left and reopened
   while a device was still opening, both openings were kept and every press counted twice. Fixed:
   an opening that belongs to an earlier start is closed. Covered by a quick reopen step in
   `tools/prova_midi.py`; the race itself was found by reading, not reproduced.
3. **«Impara» took every message of a press** (`StageInput.kt`). Controllers that send a program
   change and a control change together would have had both learned, and every press would have
   counted twice. Fixed: only the first one is learned. RED in `ControlsTest`.

### LOW

4. **«Inizio del brano» did not update the scroll target** (`ui/ViewerScreen.kt`), so a press
   right after it started from the wrong place. Fixed.

## Checks made during the review

- MIDI bytes arrive unaligned: split messages, running status, clock inside a message and SysEx
  are covered by `MidiParserTest`.
- Momentary, latching, always-127 and expression pedals: `MidiPressesTest`.
- Unreadable saved settings fall back to the defaults, so the app always opens.
- MIDI is optional in the manifest; phones without it work as before.
- The fake MIDI pedal used by the test is only in the debug build: checked in the manifest of
  the release APK.
- PDF pages are drawn under a lock, because `PdfRenderer` allows one open page at a time, and the
  file is always closed.

## Not verified

- A real MIDI controller on a USB port: the emulator has none. The guide says so.
- A real Bluetooth pedal: the test uses a virtual HID keyboard created on the emulator, which holds
  and repeats keys like a real one (0.6 s turns the page, 1.1 s changes song).

## Validation Results

| Check | Result |
|---|---|
| Kotlin compile and unit tests (`./gradlew :app:testDebugUnitTest`) | Pass, 122 tests |
| Release build (`./gradlew :app:assembleRelease`) | Pass |
| Python tests | Pass, 21 tests |
| Device test, stage (Android 15 emulator, AURA zip) | Pass: held pedal, zoomed PDF, reopening on the song |
| Device test, extra paths | Pass |
| Device test, full walk of both setlists | Pass, 28 songs |
| MIDI test with the fake pedal (debug build) | Pass, also after unplugging and after a quick reopen |
| Update over 0.3.1 without uninstalling | Pass, library still there (build before finding 3) |

## Files Reviewed

- Added: `StageInput.kt`, `MidiInput.kt`, `logic/ControlSettings.kt`, `logic/Midi.kt`,
  `logic/PdfLayout.kt`, `logic/LastSong.kt`, `ui/ControlsScreen.kt`, `ui/PdfDocument.kt`,
  `app/src/debug` (fake MIDI pedal), `tools/prova_midi.py` and their tests
- Modified: `MainActivity.kt`, `logic/KeyPresses.kt`, `logic/Library.kt`, `ui/ViewerScreen.kt`,
  `ui/TabReaderApp.kt`, `AndroidManifest.xml`, `tools/prova_telefono.py`, `docs/TabReader.md`,
  `README.md`, `PROJECT-CONTEXT.md`, `TODO.md`, `app/build.gradle.kts`
