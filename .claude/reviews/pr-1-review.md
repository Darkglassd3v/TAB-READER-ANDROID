# PR Review: #1 — Tab Reader 0.1.0: lettore di accordi e spartiti per il palco

**Reviewed**: 2026-12-10
**Branch**: release/v0.1.0 → main
**Decision**: REQUEST CHANGES, poi tutti i punti corretti nello stesso ramo

## Summary

Logica ben coperta dai test e prova dell'app intera con Robolectric. La review ha trovato un
errore che avrebbe fermato la pubblicazione della release, un import senza conferma da altre
app e alcuni rischi minori; tutti corretti con i test dove il comportamento si poteva provare.

## Findings

### CRITICAL
None.

### HIGH
1. `.github/workflows/release.yml`: `apksigner verify --print-certs … | head -3` con
   `pipefail` attivo poteva chiudere la pipe a metà e far fallire il passo, quindi niente
   release. Corretto: niente `head`.

### MEDIUM
2. `ui/TabReaderApp.kt`: uno zip aperto o condiviso da un'altra app sostituiva subito la
   libreria; qualunque app installata poteva farlo senza che l'utente lo volesse. Corretto:
   finestra «Importare questo file come libreria?» con Importa e Annulla (test in
   `StageSmokeTest`).
3. `MainActivity.kt`: alla ricreazione dell'activity lo stesso intent veniva importato di
   nuovo. Corretto: si legge solo con `savedInstanceState == null`.
4. `ui/ViewerScreen.kt`: un PDF di molte pagine poteva esaurire la memoria (bitmap ARGB a
   1,5 volte lo schermo). Corretto: 1,25 volte, copia RGB_565, `largeHeap`.
5. `.github/workflows/ci.yml`: ogni push girava due volte (push e pull_request). Corretto:
   solo pull_request e avvio a mano.

### LOW
6. `ui/TabReaderApp.kt`: rimozione dalla pila durante la composizione se la libreria manca.
   Corretto con `LaunchedEffect`, anche per una lista di brani vuota.
7. `ui/ViewerScreen.kt`: `density` mancava tra le chiavi di `remember` della misura.
8. `ui/ViewerScreen.kt`: il pulsante «‹» non aveva una descrizione per i lettori di schermo.
9. `logic/LibraryStore.kt`: gli zip con la barra rovesciata come separatore fallivano.
   Corretto con il test `accetta gli zip fatti su windows con le barre rovesciate`.
10. `tools/imposta-firma.sh`: `base64 -w0` non esiste su macOS. Corretto con `tr -d '\n'`.
11. `tools/normalize.py`: un brano con «BRANI» nel nome veniva preso per la scaletta.
    Corretto: «BRANI» solo all'inizio del nome.
12. Processo: l'interfaccia è stata scritta prima della sua prova; la prova dell'app intera
    è arrivata subito dopo e ha trovato un crash vero (`PageTurn.pageOf` prima della misura),
    corretto con il suo test rosso.

## Validation Results

| Check | Result |
|---|---|
| Type check (compilazione Kotlin) | Pass |
| Lint | Skipped (nessun linter configurato) |
| Tests | Pass: 46 test Gradle, test Python OK |
| Build | Pass: assembleDebug e assembleRelease |

## Seconda passata: tablature, testo cantato, più versioni (commit 3411548)

Nessun punto CRITICAL, HIGH o MEDIUM. Controllati: blocchi di tablatura non chiusi (chiusi
da `to_chordpro` e, nell'app, finiscono con il file), righe di tablatura che tengono gli
spazi (`docx_paragraphs`), schede con il solo titolo saltate con avviso, versioni dello
stesso brano ordinate per data del file con etichette distinte, parti vuote mostrate come
«Questo brano non ha ancora file». Validazione: 49 test Gradle e 16 test Python verdi.
