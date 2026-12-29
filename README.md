# Tab Reader

Lettore Android di accordi e spartiti da usare sul palco: schermo sempre acceso,
luminosità al massimo, pulsanti grandi, pedaliera bluetooth o MIDI e tasti del volume per girare
pagina; tenendo premuto si passa al brano successivo della scaletta.

La musica è organizzata in una libreria di bande, scalette e brani; ogni brano può avere
la scheda accordi (ChordPro, mostrata grande e adattata allo schermo) e più PDF, per
esempio basso e spartito.

- **Scaricare l'app**: [ultima release](https://github.com/Darkglassd3v/TAB-READER-ANDROID/releases/latest),
  file `TabReader-<versione>.apk`. La guida completa, con installazione, preparazione della
  libreria e uso sul palco, è il PDF `TabReader-<versione>.pdf` accanto all'APK.
- **Preparare la libreria**: `python3 tools/normalize.py --band NOME cartella-dei-file-grezzi`
  produce lo zip da importare nell'app. Il materiale delle band non va in questo
  repository, che è pubblico: `files/` e `dist/` sono in `.gitignore`.
- **Provare l'app su un Android vero** (telefono collegato con il debug USB o emulatore), prima
  di ogni rilascio: `python3 tools/prova_telefono.py TabReader-X.Y.Z.apk dist/libreria-….zip`.
  Importa lo zip, apre ogni brano di ogni scaletta col tasto del pedale e controlla ricerca,
  riapertura, tasti del volume, A−/A+ e rotazione; esce con errore se qualcosa non va.
  Attenzione: disinstalla l'app, quindi sul telefono che si usa dal vivo cancella la libreria.
  Con `--solo-palco` prova in un minuto PDF ingrandito e ripresa dal brano aperto.
- **Provare il MIDI senza pedaliera** (emulatore): `./gradlew :app:assembleDebug`, poi
  `python3 tools/prova_midi.py app/build/outputs/apk/debug/app-debug.apk dist/libreria-….zip`. La
  build di debug contiene un pedale MIDI finto, che l'APK pubblicato non ha.

## Sviluppo

- Kotlin, Jetpack Compose (Material 3), minSdk 26, targetSdk 35, JDK 17, Gradle 8.14.
- Logica pura in `app/src/main/java/com/darkglassd3v/tabreader/logic`, con test JVM in
  `app/src/test`; prova dell'app intera con Robolectric in `ui/StageSmokeTest.kt`.
- Test: `./gradlew :app:testDebugUnitTest` e `python3 -m unittest discover -s tools`.
- Rami e rilasci: `release/v<versione>` da `main`, pull request con CI verde, merge senza
  squash, tag `v<versione>` su `main`. Il tag avvia `.github/workflows/release.yml`, che
  pubblica APK e guida PDF nella GitHub Release (nessun Actions artifact).
- Firma: `tools/imposta-firma.sh` crea una volta la chiave (fuori dal repository) e la
  mette nei secret; senza secret, o con una chiave diversa da quella delle versioni
  precedenti, la release si ferma.
