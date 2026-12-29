# Tab Reader

Tab Reader è un lettore Android di accordi e spartiti pensato per il palco. Mentre si suona
lo schermo resta sempre acceso e alla luminosità massima, le pagine si girano con pulsanti
grandi, con un tocco sullo schermo, con una pedaliera bluetooth o MIDI o con i tasti del volume, e
tenendo premuto si passa al brano successivo della scaletta senza tornare all'elenco.

La musica è organizzata in una **libreria**: una o più **bande**, ciascuna con le sue
**scalette**, e i **brani**. Ogni brano può avere più **parti**: la scheda degli accordi
(scritta grande e adattata allo schermo del telefono) e uno o più PDF, per esempio la parte
del basso o lo spartito.

## Novità della versione 0.4.0

- **Qualsiasi pedaliera, bluetooth o MIDI.** Nella home c'è la schermata «Comandi»: tocchi
  «Impara» accanto a un comando e premi il pedale. Vale per i pedali che si presentano come
  tastiera (bluetooth o USB) e per quelli MIDI collegati via USB.
  - Comandi: pagina avanti e indietro, brano dopo e brano prima, inizio del brano, cambia parte,
    ingrandisci, rimpicciolisci.
  - I tasti di sempre (frecce, PagSu e PagGiù, spazio, invio, volume) funzionano come prima.
  - «Program Change apre il brano» sceglie il brano dal numero mandato dalla pedaliera.
  - Se il cavo MIDI si stacca il visore scrive «MIDI scollegato» in rosso; riattaccandolo
    riparte da solo.
  - Il MIDI è stato provato con un dispositivo virtuale, non ancora con una pedaliera vera:
    provala con calma prima di un concerto.
- **Tieni premuto più sicuro.** Il brano cambia dopo 0,8 secondi e non più dopo mezzo secondo
  scarso, così un piede che si attarda sul pedale non cambia brano. In «Comandi» si sceglie fra
  0,5, 0,8 e 1,2 secondi; vale anche per i pulsanti e per il tocco sullo schermo.
- **«A−» e «A+» anche sui PDF**, ricordati per ogni PDF. Ingrandito, il PDF si scorre anche di
  lato.
- **La tua parte in tutti i brani.** Se scegli una parte in PDF, per esempio «Basso», i brani
  dopo che ce l'hanno si aprono su quella; tornando agli accordi si torna agli accordi ovunque.
- **Si riparte da dove si era.** Se Android chiude l'app mentre un brano è aperto, riaprendola
  si torna a quel brano nella sua scaletta.

## Novità della versione 0.3.1

- **«A−» e «A+» funzionano a ogni tocco.** Prima, se una riga di accordi era già larga quanto
  lo schermo, il testo veniva ristretto di nuovo e premere non cambiava niente. Ora ogni tocco
  cambia la grandezza del 10%; se una riga non ci sta più, gli accordi vanno a capo interi.
  - La grandezza si ricorda **brano per brano**; i brani mai toccati usano quella automatica,
    che fa stare la riga più lunga nello schermo. La grandezza scelta con le versioni
    precedenti non vale più.
  - Tenendo premuto «A−» o «A+» si torna alla grandezza automatica.
- **Pedale veloce.** Due o tre colpi di seguito avanzano di due o tre pagine: prima quelli dati
  mentre la pagina scorreva ancora si perdevano in parte.
- **Non si perde il punto.** Cambiando grandezza o girando il telefono a metà brano, in alto
  resta la stessa riga.
- **Testo cantato ingrandito** senza righe che si coprono.
- **Libreria al sicuro**: se l'app si chiude nel mezzo di un import torna la libreria di prima.

## Novità della versione 0.3.0

- **Il colore di «Avanti» dice a che punto sei del brano.**
  - Verde: sei in cima al brano.
  - Giallo: stai suonando, «Avanti» gira pagina.
  - Rosso: il brano è finito; per passare al prossimo tieni premuto. Il pulsante dice
    «tieni premuto ▶ TITOLO DEL PROSSIMO». Un brano che sta in uno schermo è subito rosso.
- **Telefono in orizzontale.** «◀ Indietro» e «Avanti ▶» passano ai lati dello schermo, alti
  quanto lo schermo, e la barra in alto diventa una riga sola con titolo, artista e pagina:
  gli accordi hanno tutta l'altezza che resta.

## Novità della versione 0.2.1

- **Firma stabile: da qui in poi gli aggiornamenti si installano sopra.** Fino alla 0.2.0
  ogni versione era firmata con una chiave diversa e per aggiornare bisognava disinstallare
  l'app e importare di nuovo lo zip. Dalla 0.2.1 la chiave è sempre la stessa.
- **Passaggio una tantum**: per installare la 0.2.1 disinstalla la versione precedente,
  installa la 0.2.1 e importa di nuovo lo zip della libreria. Dalla versione successiva basta
  aprire il nuovo APK e toccare «Aggiorna»: la libreria resta.
- Nessun cambiamento nelle funzioni rispetto alla 0.2.0.

## Novità della versione 0.2.0

- **Il brano cambia solo tenendo premuto.** Premere gira solo le pagine: a fine brano
  «Avanti» non cambia più brano da solo, così durante il concerto non ci sono dubbi.
  - Tenendo premuto «Avanti ▶» o la metà destra dello schermo si passa al brano dopo, in
    qualsiasi punto del brano; con «◀ Indietro» o la metà sinistra al brano prima.
  - A fine brano il pulsante dice «tieni premuto ▶ TITOLO DEL PROSSIMO».
  - Pedale e tasti del volume: tenuti giù cambiano brano. Per i pedali che mandano un solo
    tasto anche se tenuti giù, due pressioni ravvicinate a fine brano (o in cima, per
    tornare indietro) cambiano brano.
  - Il telefono vibra quando cambia brano.
- **Tutte le schede in notazione inglese**: C, Dm, F#m, Bb al posto di DO, RE-, FA#-, SIb.
  Lo script di normalizzazione converte da solo le schede Word in notazione italiana.
- **Schede scritte a mano**: un file `.cho` nella cartella dei file grezzi sostituisce le
  schede Word dello stesso brano.
- **Schede AURA riscritte** con la stessa struttura (tonalità, parti nell'ordine in cui si
  suonano, solo accordi):
  - Per un'ora d'amore: senza testo, direttamente in C#m (+2 semitoni);
  - Rolling in the Deep, Le tasche piene di sassi, Feast for Me, With or Without You, One,
    No One, Left Outside Alone.
  Per averle importa il nuovo zip della libreria.

## Novità della versione 0.1.2

Ritocchi trovati provando la 0.1.1 su un Android vero.

- **Pulsante «◀ Indietro» su una riga sola** anche sui telefoni stretti.
- **Cambiare la grandezza dei caratteri del telefono non chiude più il brano aperto.**
- **Ogni versione è provata su un Android vero prima del rilascio**: import dello zip (da
  «Apri con» e dal pulsante «Importa»), tutte le scalette percorse brano per brano col
  pedale, ricerca, riapertura dell'app, tasti del volume, carattere più grande e più
  piccolo, rotazione.
- **Aggiornamento**: se Android non installa la 0.1.2 sopra la versione che hai, disinstalla
  quella, installa la 0.1.2 e importa di nuovo lo zip della libreria.

## Novità della versione 0.1.1

Correzione urgente.

- **Schede accordi di nuovo leggibili sul telefono**: nella 0.1.0 ogni scheda mostrava
  «Scheda non leggibile» perché Android non accettava un'espressione usata per leggere le
  righe `{…}` delle schede. Ora le schede si leggono senza quell'espressione e un test
  controlla che il problema non torni.
- **Aggiornamento**: se Android non installa la 0.1.1 sopra la 0.1.0, disinstalla la 0.1.0,
  installa la 0.1.1 e importa di nuovo lo zip della libreria.

## Novità della versione 0.1.0

Prima versione, pronta per l'uso dal vivo.

- **Bande e scalette**: la home elenca le bande con le loro scalette e la voce «Tutti i
  brani» con la ricerca per titolo o artista, che ignora maiuscole e accenti.
- **Scalette con le note**: ogni brano mostra il numero in scaletta, l'artista e la nota
  della scaletta, per esempio «NO SEQUENZE» o «PIANO E VOCE».
- **Visore da palco**: schermo sempre acceso, luminosità al massimo, barre di sistema
  nascoste, accordi in caratteri grandi su fondo nero; i pulsanti «A−» e «A+» cambiano la
  grandezza e l'app la ricorda.
- **Parti del brano colorate**: INTRO, STROFA, PRE-RIT, RIT, BRIDGE, RIFF, SOLO, BREAK e
  FINALE sono etichette con un colore fisso per tipo, in italiano o in inglese, così mentre
  si suona si capisce subito dove si è; le altre note restano in grigio.
- **Giro pagina**: pulsanti «◀ Indietro» e «Avanti ▶», tocco sulla metà sinistra o destra
  dello schermo, pedali bluetooth (frecce, PagSu e PagGiù, spazio, invio) e tasti del
  volume. Ogni giro scorre di quasi uno schermo e lascia visibile l'ultima riga come
  riferimento. Premere gira solo le pagine; tenendo premuto si cambia brano. «Avanti» è verde
  in cima al brano, giallo mentre si suona e rosso alla fine, quando mostra il titolo del
  brano successivo. In orizzontale i pulsanti stanno ai lati dello schermo.
- **Testo cantato e tablature**: nelle schede il testo cantato è in bianco normale sotto gli
  accordi, le tablature (righe come `G|--3--|`) a caratteri di larghezza fissa e allineate;
  se una tablatura è più larga dello schermo si scorre di lato, o si gira il telefono.
- **Più versioni dello stesso brano**: se per un brano ci sono più schede, la più recente è
  «Accordi» e le altre «Accordi (vecchia)»; le schede con il solo titolo sono saltate.
- **PDF**: parti in PDF (basso, spartito) con i margini bianchi tolti, così note e accordi
  sono più grandi; si sceglie la parte con i pulsanti sotto il titolo.
- **Import della libreria**: da «Importa» nell'app, oppure aprendo o condividendo lo zip
  della libreria da File, Telegram, WhatsApp o Drive e scegliendo Tab Reader. Uno zip
  sbagliato non cancella la libreria già presente.
- **Script di normalizzazione** `tools/normalize.py`: trasforma la cartella dei file grezzi
  di una band (schede in Word e PDF) nello zip della libreria.
- **Versione visibile** nella barra in alto della home.

## Che cosa serve

- Un telefono o tablet Android 8.0 o successivo.
- Per preparare la libreria: un computer con Python 3.9 o successivo (Linux, macOS o
  Windows). Non serve installare altri pacchetti.
- Facoltativo: una pedaliera. Va bene un pedale bluetooth o USB che si presenti come tastiera
  (quasi tutti i modelli per girare pagina lo fanno) o una pedaliera MIDI con presa USB; per
  collegare un cavo USB serve di solito un adattatore OTG e un telefono che lo accetti.

## Scaricare e installare l'app (Android)

1. Sul telefono apri la pagina delle release:
   `https://github.com/Darkglassd3v/TAB-READER-ANDROID/releases/latest`
2. Tocca `TabReader-<versione>.apk` per scaricarlo.
3. Apri il file scaricato dalla notifica o dall'app File.
4. Se Android lo chiede, consenti al browser o all'app File di «installare app
   sconosciute», poi torna indietro e tocca «Installa».
5. Apri **Tab Reader**: in alto vedi il nome e la versione, per esempio «Tab Reader 0.1.0».

## Preparare la libreria sul computer

La cartella dei file grezzi di una band contiene:

- il documento della **scaletta**, con il nome che inizia con «00» o che contiene
  «SCALETTA» o «BRANI»: la prima riga è il nome della scaletta, le altre righe sono i
  brani nell'ordine in cui si suonano, scritti come `TITOLO (ARTISTA) NOTA`, per esempio
  `ROLLING IN THE DEEP (ADELE) NO SEQUENZE`;
- una scheda **accordi** in Word (`.docx`) per brano; le righe di accordi restano accordi,
  le righe come `G|--3--|` diventano tablature, i nomi delle parti (INTRO, STROFA, RIT…) e le
  note brevi diventano titoli di sezione, le frasi lunghe in minuscolo testo cantato; se per
  un brano ci sono più schede, la più recente (data del file) viene per prima; gli accordi
  in notazione italiana (DO, RE-, SIb) diventano notazione inglese (C, Dm, Bb);
- facoltativa, una scheda **scritta a mano** in formato ChordPro (`.cho`) con un nome simile
  al titolo, per esempio `04 PER UN'ORA D'AMORE.cho`: sostituisce le schede Word di quel
  brano ed entra nella libreria così com'è. Le parti si scrivono come
  `{comment: STROFA 1}`, gli accordi come `[C#m] [E] [A]`;
- i **PDF** in più: un nome che inizia con `BASS` o `BASSO` diventa la parte «Basso»,
  uno che contiene `SPARTITO` diventa «Spartito», gli altri «PDF»; il PDF va al brano con
  il titolo più somigliante;
- eventuali **sottocartelle**, per esempio `RESERVE`, che diventano scalette in più
  («Riserve») con i loro brani in ordine alfabetico.

Il nome dei file non deve essere identico al titolo in scaletta: lo script tollera numeri
iniziali, apostrofi, maiuscole e piccoli errori di battitura.

### Linux e macOS

```
git clone https://github.com/Darkglassd3v/TAB-READER-ANDROID.git
cd TAB-READER-ANDROID
python3 tools/normalize.py --band AURA /percorso/dei/file/grezzi --out dist/libreria
```

### Windows (PowerShell)

```
git clone https://github.com/Darkglassd3v/TAB-READER-ANDROID.git
cd TAB-READER-ANDROID
py tools\normalize.py --band AURA C:\percorso\dei\file\grezzi --out dist\libreria
```

Per più bande si ripete `--band NOME CARTELLA`. Lo script stampa quanti brani e scalette ha
trovato, avvisa dei brani in scaletta senza file e scrive lo zip da importare, per esempio
`dist/libreria-aura-2026-12-10.zip`.

## Importare la libreria sul telefono

1. Manda lo zip al telefono: per email, Telegram o WhatsApp a te stesso, Drive, Dropbox o
   cavo USB.
2. Apri lo zip dall'app in cui è arrivato e scegli **Tab Reader** in «Apri con» o
   «Condividi»; in alternativa apri Tab Reader e tocca **Importa** (o «Importa libreria
   (.zip)» al primo avvio) e scegli il file.
3. La home mostra le bande e le scalette. Un nuovo import sostituisce la libreria
   precedente; se lo zip è sbagliato la libreria precedente resta com'era.

## Suonare

1. Nella home tocca la scaletta, poi il primo brano.
2. Gira pagina con «Avanti ▶», con un tocco sulla metà destra dello schermo, con il pedale
   o con il tasto volume giù. Per tornare indietro: «◀ Indietro», metà sinistra, freccia
   sinistra o PagSu del pedale, tasto volume su.
3. Per passare al brano dopo **tieni premuto** «Avanti ▶» o la metà destra dello schermo,
   oppure tieni giù il tasto del pedale o il volume giù; il telefono vibra. «Avanti» è verde
   in cima al brano e giallo mentre suoni; alla fine diventa rosso e dice «tieni premuto ▶
   TITOLO DEL PROSSIMO». Per il brano prima tieni
   premuto «◀ Indietro», la metà sinistra, il tasto indietro del pedale o il volume su.
   Una pressione breve non cambia mai brano.
4. L'app sceglie da sola la grandezza che fa stare la riga più lunga nello schermo, senza
   scendere sotto una misura leggibile. «A−» e «A+» in alto la cambiano del 10% a tocco, per
   quel brano; tenendo premuto uno dei due si torna alla grandezza automatica. Sui PDF
   funzionano allo stesso modo, e il PDF ingrandito si scorre anche di lato.
5. Se un brano ha più parti (Accordi, Basso, Spartito), scegli la parte con i pulsanti
   sotto il titolo. Una parte in PDF resta scelta anche nei brani dopo che ce l'hanno.
6. Il tasto indietro di Android o «‹» in alto torna alla scaletta.

Colori delle parti del brano (si riconoscono anche scritti in inglese o con un numero, per
esempio «Chorus», «Bridge 2», «RIT (x2)»):

| Parte | Colore |
|---|---|
| INTRO | azzurro |
| STROFA, VERSE | verde |
| PRE-RIT, PRE-CHORUS | verde chiaro |
| RIT, RITORNELLO, CHORUS | ambra |
| BRIDGE, PONTE, SPECIAL | viola |
| RIFF | arancione |
| SOLO, ASSOLO | rosa |
| BREAK, STOP, INTERLUDIO | blu |
| FINALE, OUTRO, CODA | grigio chiaro |

Per avere il colore, nella scheda Word scrivi il nome della parte su una riga da sola, per
esempio `RIFF` o `CHORUS`.

## Collegare una pedaliera

### Pedale bluetooth

1. Accendi il pedale in modalità di abbinamento (vedi il suo manuale).
2. Sul telefono: Impostazioni › Dispositivi connessi › Associa nuovo dispositivo, scegli il
   pedale.
3. Apri un brano in Tab Reader: i tasti del pedale girano pagina. Se il pedale ha più
   modalità, scegli quella con le frecce o con PagSu e PagGiù.
4. Per cambiare brano tieni giù il tasto. Se il tuo pedale non cambia brano tenendolo giù
   (alcuni mandano un solo tasto comunque), a fine brano premilo due volte di seguito.

### Pedaliera MIDI via USB

1. Collega la pedaliera al telefono con il cavo USB, se serve con un adattatore OTG. Se la
   pedaliera non è alimentata dal telefono, usa il suo alimentatore.
2. Nella home tocca **Comandi**: in alto deve comparire «MIDI collegato» con il suo nome.
3. Insegna i comandi come spiegato qui sotto.
4. Mentre suoni, in alto nel visore «MIDI» verde vuol dire collegata, «MIDI scollegato» rosso
   vuol dire che il cavo si è staccato.

### Insegnare i comandi

1. Nella home tocca **Comandi**.
2. Tocca «Impara» accanto al comando, per esempio «Brano dopo», e premi il pedale. Sotto il
   comando compare quello che ha mandato. Un comando può avere più pedali; un pedale fa un
   comando solo.
3. «Togli» cancella i pedali imparati per quel comando.

Con due soli pedali conviene insegnare «Pagina avanti» e «Pagina indietro»: per cambiare brano si
tiene giù il pedale bluetooth, mentre con il MIDI si preme due volte di seguito a fine brano.

Se qualcosa non va, guarda «Ultimo segnale ricevuto» in alto nella schermata «Comandi»:

- resta «nessuno»: il pedale non arriva all'app; controlla abbinamento, cavo o adattatore;
- il pedale funziona un colpo sì e uno no: accendi «Pedale MIDI a interruttore»;
- la pedaliera manda Program Change: accendi «Program Change apre il brano» per scegliere il
  brano dal numero, oppure insegna i singoli messaggi con «Impara».

## Aggiornare l'app

1. Scarica il nuovo `TabReader-<versione>.apk` dalla pagina delle release, come per
   l'installazione.
2. Aprilo e tocca «Aggiorna». La libreria importata resta.
3. Se Android risponde che l'app non è compatibile con quella installata (succede solo
   passando da una versione fino alla 0.2.0 a una dalla 0.2.1 in poi), disinstalla la
   versione precedente, installa la nuova e importa di nuovo lo zip della libreria.

## Aggiornare la libreria

Modifica i file grezzi sul computer, rilancia `tools/normalize.py` con lo stesso comando e
importa il nuovo zip: sostituisce quello di prima.
