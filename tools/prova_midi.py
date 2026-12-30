"""Prova dei comandi MIDI e della schermata «Comandi» su un emulatore, con adb.

Usa la build di debug, che contiene un pedale MIDI finto (app/src/debug): l'APK pubblicato non lo
ha. Controlla che un messaggio MIDI si impari e comandi il visore, che dopo aver staccato e
riattaccato il pedale funzioni ancora e che si impari anche un tasto da tastiera bluetooth.
Un pedale vero via USB va provato a parte: l'emulatore non ha porte USB.

Uso, dopo ./gradlew :app:assembleDebug:
    python3 tools/prova_midi.py app/build/outputs/apk/debug/app-debug.apk ZIP

Attenzione: disinstalla l'app, quindi non va usata sul telefono dei concerti.
"""
import json
import sys
import time
import zipfile

from prova_telefono import PKG, adb, home, import_zip, screen, tap_text, wait_text


def pedal(*args):
    adb("shell", "am", "broadcast", "-n", f"{PKG}/.VirtualPedalReceiver", *args)
    time.sleep(1)


def learn(command, signal, label):
    """Tocca «Impara» sulla riga del comando, manda il segnale e controlla che compaia."""
    _, y = wait_text(command, exact=True)
    buttons = [(x, by) for t, x, by in screen() if t.startswith("Impara")]
    x, by = min(buttons, key=lambda b: abs(b[1] - y))
    adb("shell", "input", "tap", str(x), str(by))
    wait_text("Premi il pedale")
    signal()
    wait_text(label, exact=True, timeout=5)


def main(apk, zip_path):
    library = json.loads(zipfile.ZipFile(zip_path).read("library.json"))
    songs = {s["id"]: s for s in library["songs"]}
    setlist = library["bands"][0]["setlists"][0]
    items = setlist["items"]

    def header(n):
        return f"{n}/{len(items)}  {songs[items[n - 1]['song']]['title']}"

    adb("uninstall", PKG, check=False)
    adb("install", "-r", apk)
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    wait_text("Tab Reader ")
    import_zip(zip_path)
    steps = []
    try:
        tap_text("Comandi", exact=True)
        wait_text("MIDI collegato: ", timeout=5)
        steps.append("collegato")
        learn("Brano dopo", lambda: pedal("--es", "hex", "B0147FB01400"), "MIDI control 20, canale 1")
        learn("Brano prima", lambda: adb("shell", "input", "keyevent", "KEYCODE_F5"), "Tasto F5")
        steps.append("impara")

        home()
        tap_text(setlist["name"], exact=True)
        tap_text(songs[items[0]["song"]]["title"], exact=True)
        wait_text(header(1), exact=True)
        pedal("--es", "hex", "B0147FB01400")
        wait_text(header(2), exact=True, timeout=5)
        steps.append("brano dopo col MIDI")
        adb("shell", "input", "keyevent", "KEYCODE_F5")
        wait_text(header(1), exact=True, timeout=5)
        steps.append("brano prima col tasto imparato")

        pedal("--ez", "collegato", "false")
        wait_text("MIDI scollegato", exact=True, timeout=10)
        pedal("--ez", "collegato", "true")
        wait_text("MIDI", exact=True, timeout=10)
        pedal("--es", "hex", "B0147FB01400")
        wait_text(header(2), exact=True, timeout=5)
        steps.append("staccato e riattaccato")

        # app messa da parte e riaperta in fretta: un colpo resta un colpo solo
        for _ in range(4):
            adb("shell", f"input keyevent KEYCODE_HOME; am start -n {PKG}/.MainActivity")
        wait_text("MIDI", exact=True, timeout=10)
        pedal("--es", "hex", "B0147FB01400")
        wait_text(header(3), exact=True, timeout=5)
        steps.append("riaperta in fretta")
    except AssertionError as e:
        print(f"PROBLEMA dopo {steps}: {e}")
        return 1
    if PKG in adb("logcat", "-d", "-b", "crash", check=False):
        print("PROBLEMA: crash nel logcat")
        return 1
    print(f"OK: {', '.join(steps)}")
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    sys.exit(main(*sys.argv[1:]))
