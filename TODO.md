# TODO

## Richieste nuove

## Prossime versioni

- **Chiave di firma stabile, prima di rilasciare la 0.1.2.** Oggi ogni release è firmata con
  una chiave generata nella CI, diversa ogni volta: Android non installa la nuova versione
  sopra la vecchia e bisogna disinstallare e importare di nuovo lo zip. Il proprietario del
  repository esegue una volta `tools/imposta-firma.sh` (crea la chiave e i quattro secret
  `TABREADER_*`); da quella release in poi gli aggiornamenti si installano sopra.

- Modifica delle scalette nell'app: nuova scaletta, aggiungere, togliere e riordinare
  brani, nota per brano; salvataggio accanto alla libreria importata.
- Aggiungere un PDF a un brano dal telefono (parte «Basso» o «Spartito») senza rifare lo
  zip sul computer.
- Trasposizione degli accordi (notazione italiana e inglese) per brano.
- Scorrimento automatico a velocità regolabile per i brani lunghi.
- Zoom con due dita sui PDF.
- Accordi sopra le sillabe per le schede ChordPro con accordi e testo sulla stessa riga (oggi le forme
  `[Am]parola` restano nel testo così come sono).
- Prova di avvio dell'APK firmato su un emulatore nella CI di release, poi R8 (minify) acceso.
