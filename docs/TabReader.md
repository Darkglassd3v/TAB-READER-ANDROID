# Tab Reader

Tab Reader è un lettore Android di accordi e spartiti pensato per il palco. Mentre si suona
lo schermo resta sempre acceso e alla luminosità massima, le pagine si girano con pulsanti
grandi, con un tocco sullo schermo, con un pedale bluetooth o con i tasti del volume, e alla
fine di un brano si passa al successivo della scaletta senza tornare all'elenco.

La musica è organizzata in una **libreria**: una o più **bande**, ciascuna con le sue
**scalette**, e i **brani**. Ogni brano può avere più **parti**: la scheda degli accordi
(scritta grande e adattata allo schermo del telefono) e uno o più PDF, per esempio la parte
del basso o lo spartito.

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
  riferimento. Alla fine del brano il pulsante mostra il titolo del brano successivo.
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
- Facoltativo: un pedale bluetooth per girare pagina che si presenti come tastiera
  (quasi tutti i modelli per musicisti lo fanno).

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
  un brano ci sono più schede, la più recente (data del file) viene per prima;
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
3. Alla fine del brano il pulsante diventa «▶ TITOLO DEL PROSSIMO»: un altro «Avanti» apre
   il brano successivo.
4. «A−» e «A+» in alto rimpiccioliscono o ingrandiscono gli accordi; se la riga più lunga
   non ci sta, l'app riduce da sola il testo quanto basta, senza scendere sotto una
   grandezza leggibile.
5. Se un brano ha più parti (Accordi, Basso, Spartito), scegli la parte con i pulsanti
   sotto il titolo.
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

## Collegare un pedale bluetooth

1. Accendi il pedale in modalità di abbinamento (vedi il suo manuale).
2. Sul telefono: Impostazioni › Dispositivi connessi › Associa nuovo dispositivo, scegli il
   pedale.
3. Apri un brano in Tab Reader: i tasti del pedale girano pagina. Se il pedale ha più
   modalità, scegli quella con le frecce o con PagSu e PagGiù.

## Aggiornare l'app

1. Scarica il nuovo `TabReader-<versione>.apk` dalla pagina delle release, come per
   l'installazione.
2. Aprilo e tocca «Aggiorna». La libreria importata resta.
3. Se Android risponde che l'app non è compatibile con quella installata, disinstalla la
   versione precedente, installa la nuova e importa di nuovo lo zip della libreria.

## Aggiornare la libreria

Modifica i file grezzi sul computer, rilancia `tools/normalize.py` con lo stesso comando e
importa il nuovo zip: sostituisce quello di prima.
