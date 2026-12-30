# Contesto del progetto

- **Progetto**: Tab Reader, lettore Android di accordi e spartiti per suonare dal vivo
  (schermo sempre acceso, luminosità massima, giro pagina con pulsanti, tocco, pedale
  bluetooth e volume). Prima band: AURA, scaletta «BRANI AURA 2026 (provvisoria)» e Riserve.
- **Stack**: Kotlin 2.1, Compose BOM 2024.04.01, AGP 8.13, Gradle 8.14.4, JDK 17, minSdk 26,
  targetSdk 35; kotlinx.serialization per `library.json`; test JUnit 4 e Robolectric 4.14.1.
  Script `tools/normalize.py` solo libreria standard Python.
- **Libreria**: zip con `library.json` (formato 1: `songs` con `parts` chordpro o pdf,
  `bands` con `setlists` di `items` {song, note}), `songs/*.cho`, `pdf/*.pdf`. Importata in
  `filesDir/library`; un import fallito non tocca la precedente.
- **Fase**: in uso dal vivo, 0.4.0 (12/2026). Prossimo lavoro in `TODO.md`.
- **Pedaliera**: `StageInput` riceve tasti e MIDI (`MidiInput`), `ControlSettings` dice che
  comando fanno; ogni segnale si impara, nessun modello preimpostato.
- **Vincoli**: repository pubblico, quindi il materiale delle band (`files/`, `dist/`) non
  si committa e non entra nell'APK; interfaccia e commenti in italiano; nessun Actions
  artifact; la versione si legge nella home e nel log all'avvio.
- **Fatto vuol dire**: test verdi (Gradle e Python), CI verde sulla PR, merge senza squash,
  tag `v<versione>` su `main`, release con `TabReader-<versione>.apk` e
  `TabReader-<versione>.pdf` con la sezione «Novità della versione <versione>».
