"""Prova di Tab Reader su un Android vero (telefono collegato o emulatore), con adb.

Installa l'APK, importa lo zip della libreria come farebbe chi lo apre da Drive o Telegram
(«Apri con» e poi «Importa»), apre ogni scaletta e la percorre tutta con il tasto del pedale
(freccia destra), controllando per ogni brano che il titolo sia quello giusto e che non
compaia «non leggibile». Salva uno screenshot per brano.

Uso:
    python3 tools/prova_telefono.py APK ZIP [--shots cartella]

Esce con 0 se tutto va bene, 1 con l'elenco dei problemi. Usa solo la libreria standard.
"""
import argparse
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

PKG = "com.darkglassd3v.tabreader"


def adb(*args, check=True, binary=False):
    out = subprocess.run(["adb", *args], capture_output=True, check=check)
    return out.stdout if binary else out.stdout.decode("utf-8", "replace")


class Pedal:
    """Pedale bluetooth finto: una tastiera HID creata sul telefono con il comando «hid» di Android.

    Serve per tenere premuto: «adb input keyevent --duration» dà al rilascio l'orario della
    pressione, quindi per l'app è sempre un tocco breve.
    """

    # tastiera HID standard: un byte di modificatori, uno riservato, sei tasti
    DESCRIPTOR = [0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01,
                  0x75, 0x01, 0x95, 0x08, 0x81, 0x02, 0x95, 0x01, 0x75, 0x08, 0x81, 0x01, 0x95, 0x06, 0x75, 0x08,
                  0x15, 0x00, 0x25, 0x65, 0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00, 0xC0]
    RIGHT, LEFT = 0x4F, 0x50

    def __init__(self):
        self._hid = subprocess.Popen(["adb", "shell", "hid", "-"], stdin=subprocess.PIPE,
                                     stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, text=True)
        self._send(command="register", name="Pedale di prova", vid=0x18D1, pid=0x2C42, bus="bluetooth",
                   descriptor=self.DESCRIPTOR)
        time.sleep(2)

    def _send(self, **command):
        self._hid.stdin.write(json.dumps({"id": 1, **command}) + "\n")
        self._hid.stdin.flush()

    def press(self, key, seconds=0.1):
        self._send(command="report", report=[0, 0, key, 0, 0, 0, 0, 0])
        time.sleep(seconds)
        self._send(command="report", report=[0] * 8)
        time.sleep(0.8)

    def close(self):
        self._hid.stdin.close()
        self._hid.terminate()


def screen():
    """Testi a schermo con il centro del loro riquadro, dal dump di uiautomator."""
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
        if xml.strip().startswith("<?xml"):
            break
        time.sleep(1)
    nodes = []
    for n in ET.fromstring(xml).iter("node"):
        text = n.get("text") or n.get("content-desc") or ""
        m = re.findall(r"\d+", n.get("bounds", ""))
        if text and len(m) == 4:
            x1, y1, x2, y2 = map(int, m)
            nodes.append((text, (x1 + x2) // 2, (y1 + y2) // 2))
    # il cartello di Android alla prima schermata a tutto schermo copre l'app: si chiude
    for text, x, y in nodes:
        if text in ("Got it", "OK, ho capito", "Ho capito"):
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(0.5)
            return screen()
    return nodes


def wait_text(text, timeout=20, exact=False):
    end = time.time() + timeout
    while time.time() < end:
        for t, x, y in screen():
            if (t == text) if exact else (text in t):
                return x, y
        time.sleep(0.5)
    raise AssertionError(f"non compare a schermo: {text!r}; visibili: {[t for t, _, _ in screen()][:15]}")


def tap_text(text, exact=False):
    x, y = wait_text(text, exact=exact)
    adb("shell", "input", "tap", str(x), str(y))


def import_zip(zip_path):
    remote = "/sdcard/Download/" + Path(zip_path).name
    adb("push", str(zip_path), remote)
    adb("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file://{remote}", check=False)
    time.sleep(2)
    rows = adb("shell", "content", "query", "--uri", "content://media/external/downloads",
               "--projection", "_id:_display_name")
    ids = [m.group(1) for m in re.finditer(r"_id=(\d+), _display_name=" + re.escape(Path(zip_path).name), rows)]
    if not ids:
        raise AssertionError(f"zip non trovato nei Download del telefono: {rows[:300]}")
    uri = f"content://media/external/downloads/{ids[-1]}"
    adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-t", "application/zip", "-d", uri,
        "--grant-read-uri-permission", "-n", f"{PKG}/.MainActivity")
    tap_text("Importa", exact=True)
    wait_text("Libreria importata", timeout=30)


def walk_setlist(name, items, songs, shots, problems, pedal):
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    while not any(t == name for t, _, _ in screen()):
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(0.7)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    tap_text(name, exact=True)
    first = songs[items[0]["song"]]["title"]
    tap_text(first, exact=True)
    for i, item in enumerate(items, 1):
        song = songs[item["song"]]
        header = f"{i}/{len(items)}  {song['title']}"
        try:
            wait_text(header, exact=True, timeout=15)
            time.sleep(1.2)  # schede e PDF si caricano in background
            texts = [t for t, _, _ in screen()]
            bad = [t for t in texts if "non leggibile" in t]
            if bad:
                problems.append(f"{name} {i} {song['title']}: {bad}")
            if song["parts"] and not bad and len(texts) < 6:
                problems.append(f"{name} {i} {song['title']}: schermo quasi vuoto {texts}")
            if shots:
                png = adb("exec-out", "screencap", "-p", binary=True)
                (shots / f"{name[:12]}-{i:02d}.png".replace("/", "-")).write_bytes(png)
        except AssertionError as e:
            problems.append(f"{name} {i} {song['title']}: {e}")
        if i == len(items):
            continue
        # pedale: pressioni brevi fino alla fine del brano, più una; non devono mai cambiare brano
        for _ in range(4):
            here, total = map(int, (page_label() or "1/1").split("/"))
            if here == total:
                break
            adb("shell", "input", "keyevent", *["KEYCODE_DPAD_RIGHT"] * (total - here))
            time.sleep(1.2)
        pedal.press(Pedal.RIGHT)
        if not any(t == header for t, _, _ in screen()):
            problems.append(f"{name} {i} {song['title']}: una pressione breve a fine brano ha cambiato brano")
        # pedale tenuto giù: brano dopo
        pedal.press(Pedal.RIGHT, 1.1)
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    adb("shell", "input", "keyevent", "KEYCODE_BACK")


def home():
    """Torna alla schermata iniziale dell'app."""
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    for _ in range(6):
        if any(t.startswith("Tab Reader ") for t, _, _ in screen()):
            return
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(0.7)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    wait_text("Tab Reader ")


def page_label():
    return next((t for t, _, _ in screen() if re.fullmatch(r"\d+/\d+", t)), None)


def chart_layout():
    """Testi della scheda con la loro posizione: cambia se cambia la grandezza."""
    return [n for n in screen() if n[0] not in ("A+", "A−") and not re.fullmatch(r"\d+/\d+", n[0])]


def check_extra(library, songs, problems):
    """Percorsi fuori dalle scalette: ricerca, riapertura, tasti, carattere, rotazione."""
    first = library["bands"][0]["setlists"][0]
    song = songs[first["items"][0]["song"]]
    steps = []
    try:
        # ricerca senza accenti per artista (usa la regex \p{Mn} della ricerca)
        home()
        tap_text("Tutti i brani")
        tap_text("Cerca titolo o artista")
        adb("shell", "input", "text", song["artist"].split()[0].lower())
        wait_text(song["title"], exact=True)
        others = [s["title"] for s in songs.values() if s["artist"] != song["artist"]]
        if any(t in others for t, _, _ in screen()):
            problems.append("ricerca: compaiono brani di altri artisti")
        steps.append("ricerca")

        # l'app chiusa e riaperta ritrova la libreria
        adb("shell", "am", "force-stop", PKG)
        home()
        wait_text(first["name"], exact=True)
        steps.append("riapertura")

        # nel brano: volume giù avanza di una pagina, volume su torna indietro
        tap_text(first["name"], exact=True)
        tap_text(song["title"], exact=True)
        wait_text(f"1/{len(first['items'])}  {song['title']}", exact=True)
        time.sleep(1)
        before = page_label()
        adb("shell", "input", "keyevent", "KEYCODE_VOLUME_DOWN")
        time.sleep(1)
        after = page_label()
        adb("shell", "input", "keyevent", "KEYCODE_VOLUME_UP")
        time.sleep(1)
        back = page_label()
        if before and before.split("/")[1] != "1" and not (after != before and back == before):
            problems.append(f"tasti volume: pagina {before} poi {after} poi {back}")
        steps.append(f"volume {before}>{after}>{back}")

        # ogni tocco di A+ e A− sposta qualcosa a schermo; tenendo premuto A− torna com'era
        automatic = chart_layout()
        for label in ("A+", "A+", "A−", "A−", "A−", "A−"):
            before = chart_layout()
            tap_text(label, exact=True)
            time.sleep(0.8)
            assert chart_layout() != before, f"{label} non cambia la grandezza"
        x, y = wait_text("A−", exact=True)
        adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "1200")
        time.sleep(0.8)
        assert chart_layout() == automatic, "tenendo premuto A− non torna la grandezza automatica"
        steps.append("A+/A-")

        # tre colpi di pedale veloci avanzano di tre pagine e non cambiano brano
        for _ in range(8):
            tap_text("A+", exact=True)  # testo grande, così il brano è lungo
        time.sleep(0.8)
        total = int(page_label().split("/")[1])
        adb("shell", "input", "keyevent", *["KEYCODE_DPAD_RIGHT"] * 3)
        time.sleep(1.5)
        after = page_label()
        assert after == f"{min(4, total)}/{total}", f"tre colpi veloci: da 1/{total} a {after}"
        for _ in range(8):
            if page_label().startswith("1/"):
                break
            adb("shell", "input", "keyevent", "KEYCODE_DPAD_UP")
            time.sleep(0.8)
        x, y = wait_text("A−", exact=True)
        adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "1200")
        time.sleep(0.8)
        steps.append(f"tre colpi veloci {after}")

        # orizzontale e di nuovo verticale, il brano resta aperto
        adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
        # a metà brano: girando il telefono si resta dove si era, non si torna in cima
        adb("shell", "input", "keyevent", "KEYCODE_DPAD_RIGHT")
        time.sleep(0.8)
        before = page_label()
        adb("shell", "settings", "put", "system", "user_rotation", "1")
        time.sleep(2)
        wait_text(song["title"])
        after = page_label()
        assert after and not after.startswith("1/"), f"girando il telefono il brano è tornato in cima ({before} > {after})"
        # in orizzontale «Avanti» sta sul lato destro, alto quanto lo schermo
        label = "Avanti" if any("Avanti" in t for t, _, _ in screen()) else "tieni premuto"
        x, _ = wait_text(label)
        long_side = max(map(int, re.findall(r"\d+", adb("shell", "wm", "size"))[-2:]))
        assert x > long_side * 0.6, f"in orizzontale «{label}» non sta a destra (x={x} su {long_side})"
        adb("shell", "settings", "put", "system", "user_rotation", "0")
        time.sleep(2)
        wait_text(song["title"])
        back = page_label()
        assert back and not back.startswith("1/"), f"tornando in verticale il brano è tornato in cima ({after} > {back})"
        # di nuovo in cima per i passi dopo
        for _ in range(6):
            adb("shell", "input", "keyevent", "KEYCODE_DPAD_UP")
            time.sleep(0.8)  # più della doppia pressione (600 ms), che in cima cambierebbe brano
        steps.append(f"rotazione {before} > {after} > {back}")

        # tenendo premuto «Avanti» si passa al brano dopo
        x, y = wait_text("Avanti")
        adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "1200")
        second = songs[first["items"][1]["song"]]["title"]
        wait_text(f"2/{len(first['items'])}  {second}", exact=True)
        steps.append("tieni premuto Avanti")

        # tocco lungo sulla metà sinistra dello schermo: brano prima
        w, h = map(int, re.findall(r"\d+", adb("shell", "wm", "size"))[-2:])
        adb("shell", "input", "swipe", str(w // 4), str(h // 2), str(w // 4), str(h // 2), "1200")
        wait_text(f"1/{len(first['items'])}  {song['title']}", exact=True)
        steps.append("tocco lungo a sinistra")
    except AssertionError as e:
        problems.append(f"percorsi extra dopo {steps}: {e}")
    finally:
        adb("shell", "settings", "put", "system", "user_rotation", "0", check=False)
    return steps


def check_stage(library, songs, problems, pedal):
    """Pedale tenuto giù, PDF ingrandito, parte preferita e ripresa dal brano se Android chiude l'app."""
    setlist = library["bands"][0]["setlists"][0]
    found = next(((i, s, p) for i, s in enumerate((songs[x["song"]] for x in setlist["items"]), 1)
                  for p in s["parts"] if p["type"] == "pdf" and len(s["parts"]) > 1), None)
    if not found:
        return ["nessun PDF nella prima scaletta"]
    number, song, part = found
    header = f"{number}/{len(setlist['items'])}  {song['title']}"
    steps = []
    try:
        home()
        tap_text(setlist["name"], exact=True)
        tap_text(song["title"], exact=True)
        wait_text(header, exact=True)
        if number < len(setlist["items"]):
            pedal.press(Pedal.RIGHT, 0.6)
            wait_text(header, exact=True, timeout=3)  # il piede si attarda: gira solo pagina
            pedal.press(Pedal.RIGHT, 1.1)
            wait_text(f"{number + 1}/{len(setlist['items'])}  ", timeout=5)
            pedal.press(Pedal.LEFT, 1.1)
            wait_text(header, exact=True, timeout=5)
            steps.append("pedale tenuto giù")
        tap_text(part["label"], exact=True)
        wait_text("Pagina 1", exact=True)
        time.sleep(1)
        before = int(page_label().split("/")[1])
        for _ in range(5):
            tap_text("A+", exact=True)
        time.sleep(1)
        after = int(page_label().split("/")[1])
        assert after > before, f"A+ non ingrandisce il PDF (pagine {before} > {after})"
        steps.append(f"PDF ingrandito, pagine {before} > {after}")

        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        wait_text(header, exact=True)
        wait_text("Pagina 1", exact=True)
        steps.append("ripresa dal brano e dalla parte aperta")

        x, y = wait_text("A−", exact=True)
        adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "1200")
        time.sleep(1)
        assert page_label().endswith(f"/{before}"), "tenendo premuto A− il PDF non torna come prima"
        tap_text(song["parts"][0]["label"], exact=True)
        home()
        steps.append("ritorno alla home")
    except AssertionError as e:
        problems.append(f"palco dopo {steps}: {e}")
    return steps


def import_with_picker(zip_path, problems):
    """Import dal pulsante «Importa» e dal selettore di file di Android, come da Drive."""
    try:
        home()
        tap_text("Importa", exact=True)
        name = Path(zip_path).name
        end = time.time() + 30
        while time.time() < end:
            nodes = screen()
            hit = [(x, y) for t, x, y in nodes if t == name]
            if hit:
                adb("shell", "input", "tap", str(hit[0][0]), str(hit[0][1]))
                break
            menu = [(x, y) for t, x, y in nodes if t in ("Show roots", "Mostra radici")]
            downloads = [(x, y) for t, x, y in nodes if t in ("Downloads", "Download")]
            if downloads:
                adb("shell", "input", "tap", str(downloads[0][0]), str(downloads[0][1]))
            elif menu:
                adb("shell", "input", "tap", str(menu[0][0]), str(menu[0][1]))
            time.sleep(1)
        wait_text("Libreria importata", timeout=30)
        return True
    except AssertionError as e:
        problems.append(f"import dal selettore: {e}")
        return False


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("apk")
    p.add_argument("zip")
    p.add_argument("--shots", type=Path)
    p.add_argument("--solo", choices=["palco", "extra", "giro"],
                   help="una parte sola: palco (pedale, PDF, ripresa), extra (ricerca, tasti, rotazione), giro (tutti i brani)")
    a = p.parse_args(argv)
    if a.shots:
        a.shots.mkdir(parents=True, exist_ok=True)
    library = json.loads(zipfile.ZipFile(a.zip).read("library.json"))
    songs = {s["id"]: s for s in library["songs"]}

    adb("uninstall", PKG, check=False)
    adb("install", "-r", a.apk)
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    wait_text("Tab Reader ")
    import_zip(a.zip)

    problems, steps, walked = [], [], 0
    pedal = Pedal()
    if a.solo in (None, "palco"):
        steps += check_stage(library, songs, problems, pedal)
    if a.solo in (None, "extra"):
        if import_with_picker(a.zip, problems):
            steps.append("import dal selettore")
        steps += check_extra(library, songs, problems)
    if a.solo in (None, "giro"):
        for band in library["bands"]:
            for setlist in band["setlists"]:
                items = [i for i in setlist["items"] if i["song"] in songs]
                if items:
                    walk_setlist(setlist["name"], items, songs, a.shots, problems, pedal)
                    walked += len(items)
    pedal.close()
    crashes = adb("logcat", "-d", "-b", "crash", check=False)
    if PKG in crashes:
        problems.append("crash nel logcat:\n" + crashes[-2000:])
    print(f"Percorsi: {', '.join(steps) or 'nessuno'}; brani del giro: {walked}")
    if problems:
        print("PROBLEMI:\n- " + "\n- ".join(problems))
        return 1
    print("OK: nessun errore")
    return 0


if __name__ == "__main__":
    sys.exit(main())
