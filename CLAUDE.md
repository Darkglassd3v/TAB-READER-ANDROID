## Come si lavora qui

- Prima leggere `PROJECT-CONTEXT.md` (breve) e `TODO.md` (cosa fare).
- Rami, versioni e rilasci seguono la regola globale di `~/.claude/CLAUDE.md` (ramo
  `release/v<versione>` creato da `main`, PR verso `main` con CI verde, merge senza squash,
  tag `v<versione>` su `main`). Versione in `app/build.gradle.kts` (`versionName`, e
  `versionCode` sempre in crescita) e sezione «Novità della versione» in `docs/TabReader.md`.
- Richieste nuove in cima a `TODO.md`, sezione «Richieste nuove».
- Il materiale delle band (cartella `files/`, uscita `dist/`) è privato: mai in git, mai
  nell'APK. Si normalizza con `python3 tools/normalize.py --band NOME files`.
- Interfaccia, commenti e test in italiano; nomi di codice in inglese.
