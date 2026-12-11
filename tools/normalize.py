"""Trasforma i file grezzi di una band (docx e pdf) nella libreria di Tab Reader.

Uso:
    python3 tools/normalize.py --band AURA files --out dist/libreria

Per ogni band si indica la cartella dei file grezzi:
- il documento della scaletta ha il nome che inizia con «00» o contiene «SCALETTA» o «BRANI»:
  la prima riga è il nome della scaletta, le altre sono i brani, scritti come
  «TITOLO (ARTISTA) NOTA», per esempio «ROLLING IN THE DEEP (ADELE) NO SEQUENZE»;
- ogni .docx è la scheda accordi di un brano, convertita in ChordPro (parti «Accordi»);
- ogni .pdf diventa una parte in più del brano a cui somiglia il nome: «BASS …» o «BASSO …»
  diventa «Basso», «… SPARTITO» diventa «Spartito», gli altri «PDF»;
- ogni sottocartella (es. RESERVE) diventa una scaletta in più con i suoi brani.

Esce la cartella della libreria (library.json, songs/*.cho, pdf/*.pdf) e lo zip da importare
nell'app. Usa solo la libreria standard di Python.
"""
import argparse
import datetime
import difflib
import json
import re
import shutil
import sys
import unicodedata
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"

_ROOT = r"(?:DO|RE|MI|FA|SOL|LA|SI|[A-G])"
_ONE = rf"{_ROOT}(?:#|b)?(?:-|m(?!aj))?(?:maj|min|dim|aug|sus|add|°|\+|\d)*"
# accordo con eventuali bassi o passaggi (SOL/SOL4/SOL) e trattini di tenuta (SOL----)
_CHORD = re.compile(rf"^-?{_ONE}(?:[/-]{_ONE})*-*$", re.IGNORECASE)
_FILLER = re.compile(r"^(?:\||\|\||/|%|-|\.+|\(?x\d+\)?)$", re.IGNORECASE)
# riga di tablatura: nome della corda e poi solo tratti, tasti e simboli di tecnica
_TAB = re.compile(r"^[A-Ga-g][#b]?\s*\|[-0-9~hpbrsxX/\\|().^* ]*-[-0-9~hpbrsxX/\\|().^* ]*$")
_SECTION_WORDS = re.compile(
    r"^\(?\s*(INTRO|STROFA|RIT|RITORNELLO|BRIDGE|PONTE|BREAK|SOLO|ASSOLO|FINALE|OUTRO|CODA|RIFF|"
    r"VERSE|CHORUS|PRE|PRERIT|SPECIAL|INTERLUDIO|INTERMEZZO|STOP|FINE)\b",
    re.IGNORECASE,
)
_NOISE_WORDS = {"CHORDS", "CHORD", "ACCORDI", "SPARTITO", "TAB", "TABS", "BASS", "BASSO"}
_SETLIST_HINT = re.compile(r"^\s*00|SCALETTA|^\s*BRANI", re.IGNORECASE)
_IT_ROOTS = {"DO": "C", "RE": "D", "MI": "E", "FA": "F", "SOL": "G", "LA": "A", "SI": "B"}
_IT_CHORD = re.compile(r"^(DO|RE|MI|FA|SOL|LA|SI)(#|b)?(.*)$", re.IGNORECASE)
# due accordi italiani senza spazio, come LA-RE9 (LA- RE9), FA#-SI-7 o LA-SOL/SI
_GLUED = re.compile(r"(?<=-)(?=(?:DO|RE|MI|FA|SOL|LA|SI)(?:#|b)?(?:[-/m]|\d|$))")
# già inglese: Fadd9 o Faug non vanno letti come FA + «dd9» o «ug»
_EN_CHORD = re.compile(r"^[A-G](#|b)?(m(?!aj))?(maj|min|dim|aug|sus|add|°|\+|\d)*-*$")


def _clean(text):
    """Spazi uniformi e trattini tipografici trasformati nel trattino semplice."""
    text = text.replace("–", "-").replace("—", "-").replace(" ", " ")
    return re.sub(r"\s+", " ", text).strip()


def is_chord_line(line):
    """Almeno metà delle parole (barre e «x2» escluse) sono accordi: tollera refusi e parole come «stop»."""
    words = [t for t in _clean(line).split() if not _FILLER.match(t)]
    chords = sum(1 for t in words if _CHORD.match(t))
    return chords > 0 and chords * 2 >= len(words)


def _english_part(part):
    if _EN_CHORD.match(part):
        return part
    m = _IT_CHORD.match(part)
    if not m:
        return None
    root, acc, rest = _IT_ROOTS[m.group(1).upper()], (m.group(2) or "").replace("B", "b"), m.group(3)
    if rest.startswith("-") and not rest.startswith("--"):
        rest = "m" + rest[1:]
    elif rest == "4":
        rest = "sus4"
    return root + acc + rest


def to_english(token):
    """Accordo in notazione inglese: DO#- diventa C#m, SIb Bb, SOL/SI G/B, DO#4 C#sus4.
    Gli accordi già inglesi e le parole che non sono accordi restano come sono."""
    parts = [_english_part(p) for p in token.split("/")]
    return token if None in parts else "/".join(parts)


def is_tab_line(line):
    return bool(_TAB.match(line.strip()))


def is_section(line):
    """Nome di una parte o nota breve; le frasi lunghe in minuscolo sono testo cantato."""
    line = _clean(line)
    words = line.split()
    title_case = all(w[0].isupper() for w in words if w[0].isalpha())
    return (bool(_SECTION_WORDS.match(line)) or len(words) <= 3 or line.startswith("(")
            or line == line.upper() or title_case)


def has_chart(title, paragraphs):
    """Una scheda con il solo titolo (o niente) non è una scheda."""
    body = paragraphs[1:] if paragraphs and _same_title(paragraphs[0], title) else paragraphs
    return bool(body)


def _same_title(line, title):
    return difflib.SequenceMatcher(None, _key(line), _key(title)).ratio() >= 0.8


def docx_paragraphs(path):
    """Testo dei paragrafi non vuoti di un .docx; le tabulazioni diventano spazi."""
    with zipfile.ZipFile(path) as z:
        root = ET.fromstring(z.read("word/document.xml"))
    out = []
    for p in root.iter(f"{W}p"):
        parts = []
        for node in p.iter():
            if node.tag == f"{W}t":
                parts.append(node.text or "")
            elif node.tag in (f"{W}tab", f"{W}br", f"{W}cr"):
                parts.append(" ")
        raw = "".join(parts)
        text = raw.strip() if is_tab_line(raw) else _clean(raw)
        if text:
            out.append(text)
    return out


def _key(text):
    """Chiave per confrontare titoli e nomi di file: senza numeri iniziali, accenti, apostrofi e parole di servizio."""
    text = unicodedata.normalize("NFD", text)
    text = "".join(c for c in text if not unicodedata.combining(c)).upper()
    text = re.sub(r"\.(DOCX|PDF|CHO)$", "", text)
    text = re.sub(r"[’'`_]", "", text)
    text = re.sub(r"^\s*\d+\s*", "", text)
    words = [w for w in re.split(r"[^A-Z0-9]+", text) if w and w not in _NOISE_WORDS]
    return " ".join(words)


def best_match(title, names, threshold=0.75):
    """Il nome di file più somigliante al titolo, o None se nessuno somiglia abbastanza."""
    target = _key(title)
    scored = [(difflib.SequenceMatcher(None, target, _key(n)).ratio(), n) for n in names]
    scored = [s for s in scored if s[0] >= threshold]
    return max(scored, key=lambda s: s[0])[1] if scored else None


def pdf_label(name):
    upper = name.upper()
    if re.match(r"^\s*(\d+\s*)?BASS", upper):
        return "Basso"
    if "SPARTITO" in upper:
        return "Spartito"
    return "PDF"


def parse_setlist_line(line):
    """«TITOLO (ARTISTA) NOTA» diventa (titolo, artista, nota); la parentesi chiusa può mancare."""
    line = _clean(line)
    m = re.match(r"^(.*?)\s*\(([^)]*)\)?\s*(.*)$", line)
    if not m:
        return line, "", ""
    return m.group(1).strip(), m.group(2).strip(), m.group(3).strip()


def to_chordpro(title, artist, paragraphs):
    lines = [f"{{title: {title}}}"]
    if artist:
        lines.append(f"{{artist: {artist}}}")
    body = list(paragraphs)
    if body and _same_title(body[0], title):
        body = body[1:]
    in_tab = False
    for p in body:
        tab = is_tab_line(p)
        if tab != in_tab:
            lines.append("{start_of_tab}" if tab else "{end_of_tab}")
            in_tab = tab
        if tab:
            lines.append(p.strip())
            continue
        p = _clean(p)
        if is_chord_line(p):
            lines.append(" ".join(f"[{to_english(t)}]" for w in p.split() for t in _GLUED.split(w)))
        elif is_section(p):
            lines.append(f"{{comment: {p}}}")
        else:
            lines.append(p)
    if in_tab:
        lines.append("{end_of_tab}")
    return "\n".join(lines) + "\n"


def slug(text):
    return re.sub(r"[^a-z0-9]+", "-", _key(text).lower()).strip("-") or "brano"


def _title_from_file(name):
    stem = re.sub(r"\.(docx|pdf|cho)$", "", name, flags=re.IGNORECASE)
    stem = re.sub(r"^\s*\d+\s*", "", stem).replace("_", "'")
    return _clean(stem.rstrip("'")).upper()


class _Band:
    """Costruisce brani e scalette di una band scrivendo i file in out."""

    def __init__(self, name, folder, out, songs):
        self.name, self.folder, self.out, self.songs = name, Path(folder), Path(out), songs
        self.prefix = slug(name)

    def _new_song(self, title, artist):
        base = f"{self.prefix}-{slug(title)}"
        sid, i = base, 2
        while sid in self.songs:
            sid, i = f"{base}-{i}", i + 1
        self.songs[sid] = {"id": sid, "title": title, "artist": artist, "parts": []}
        return self.songs[sid]

    def _add_docx_versions(self, song, paths):
        """Schede accordi di un brano, la più recente per prima; quelle con il solo titolo sono saltate."""
        for path in sorted(paths, key=lambda p: p.stat().st_mtime, reverse=True):
            paragraphs = docx_paragraphs(path)
            if not has_chart(song["title"], paragraphs):
                print(f"  {self.name}: «{path.name}» ha solo il titolo, saltata", file=sys.stderr)
                continue
            n = sum(1 for p in song["parts"] if p["type"] == "chordpro")
            rel = f"songs/{song['id']}.cho" if n == 0 else f"songs/{song['id']}-{n + 1}.cho"
            (self.out / rel).write_text(to_chordpro(song["title"], song["artist"], paragraphs), encoding="utf-8")
            label = "Accordi" if n == 0 else "Accordi (vecchia)"
            song["parts"].append({"label": label, "type": "chordpro", "file": rel})

    def _add_hand_chart(self, song, path):
        """Scheda scritta a mano (.cho): sostituisce le schede .docx del brano ed è copiata così com'è."""
        rel = f"songs/{song['id']}.cho"
        shutil.copyfile(path, self.out / rel)
        song["parts"].append({"label": "Accordi", "type": "chordpro", "file": rel})

    def _add_pdf(self, song, path):
        label = pdf_label(path.name)
        rel = f"pdf/{song['id']}-{slug(label)}.pdf"
        n = 2
        while (self.out / rel).exists():
            rel, n = f"pdf/{song['id']}-{slug(label)}-{n}.pdf", n + 1
        shutil.copyfile(path, self.out / rel)
        song["parts"].append({"label": label, "type": "pdf", "file": rel})

    def _songs_from(self, folder, order=()):
        """Brani di una cartella: prima quelli elencati in order (titolo, artista, nota), poi gli altri.
        Più file per lo stesso brano diventano più versioni della sua scheda."""
        docx = sorted(p.name for p in folder.glob("*.docx") if not _SETLIST_HINT.search(p.name))
        pdfs = sorted(p.name for p in folder.glob("*.pdf"))
        chos = sorted(p.name for p in folder.glob("*.cho"))
        items, listed, docs, free = [], {}, {}, list(docx)
        for title, artist, note in order:
            song = self._new_song(title, artist)
            items.append({"song": song["id"], "note": note})
            listed.setdefault(title, song)
            f = best_match(title, free)
            if f:
                free.remove(f)
                docs.setdefault(song["id"], []).append(f)
        extra = {}
        for f in free:
            match = best_match(f, list(listed))
            title = _title_from_file(f)
            song = listed[match] if match else extra.get(_key(title))
            if song is None:
                song = extra[_key(title)] = self._new_song(title, "")
            docs.setdefault(song["id"], []).append(f)
        hand = {}
        for f in chos:
            candidates = {s["title"]: s for s in list(listed.values()) + list(extra.values())}
            match = best_match(f, list(candidates))
            song = candidates[match] if match else extra.get(_key(f))
            if song is None:
                song = extra[_key(f)] = self._new_song(_title_from_file(f), "")
            hand[song["id"]] = folder / f
        for sid, names in docs.items():
            if sid not in hand:
                self._add_docx_versions(self.songs[sid], [folder / name for name in names])
        for sid, path in hand.items():
            self._add_hand_chart(self.songs[sid], path)
        extra = list(extra.values())
        candidates = {s["title"]: s for s in list(listed.values()) + extra}
        for f in pdfs:
            match = best_match(f, list(candidates))
            song = candidates[match] if match else self._new_song(_title_from_file(f), "")
            if not match:
                extra.append(song)
                candidates[song["title"]] = song
            self._add_pdf(song, folder / f)
        return items, extra

    def build(self):
        setlists = []
        sheet = next((p for p in sorted(self.folder.glob("*.docx")) if _SETLIST_HINT.search(p.name)), None)
        order, name = [], None
        if sheet:
            lines = docx_paragraphs(sheet)
            name = re.sub(r"\(\s*", "(", re.sub(r"\s*\)", ")", lines[0])) if lines else sheet.stem
            order = [parse_setlist_line(line) for line in lines[1:]]
        items, extra = self._songs_from(self.folder, order)
        if sheet:
            setlists.append({"id": f"{self.prefix}-{slug(name)}", "name": name, "items": items})
        for song in extra:
            print(f"  {self.name}: «{song['title']}» non è nella scaletta: solo in Tutti i brani", file=sys.stderr)
        for sub in sorted(p for p in self.folder.iterdir() if p.is_dir()):
            sub_items, sub_extra = self._songs_from(sub)
            sub_items += [{"song": s["id"], "note": ""} for s in sub_extra]
            sub_items.sort(key=lambda i: self.songs[i["song"]]["title"])
            label = "Riserve" if sub.name.upper() in ("RESERVE", "RISERVE") else sub.name.title()
            setlists.append({"id": f"{self.prefix}-{slug(label)}", "name": label, "items": sub_items})
        missing = [self.songs[i["song"]]["title"] for i in items if not self.songs[i["song"]]["parts"]]
        for title in missing:
            print(f"  {self.name}: nessun file per «{title}»", file=sys.stderr)
        return {"id": self.prefix, "name": self.name, "setlists": setlists}


def build_library(bands, out):
    """bands: lista di (nome, cartella dei file grezzi). Riscrive out da zero."""
    out = Path(out)
    if out.exists():
        shutil.rmtree(out)
    (out / "songs").mkdir(parents=True)
    (out / "pdf").mkdir()
    songs, built = {}, []
    for name, folder in bands:
        built.append(_Band(name, folder, out, songs).build())
    library = {
        "format": 1,
        "generated": datetime.date.today().isoformat(),
        "songs": list(songs.values()),
        "bands": built,
    }
    (out / "library.json").write_text(json.dumps(library, ensure_ascii=False, indent=2), encoding="utf-8")
    return library


def zip_library(folder, zip_path):
    folder, zip_path = Path(folder), Path(zip_path)
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
        for p in sorted(folder.rglob("*")):
            if p.is_file():
                z.write(p, p.relative_to(folder).as_posix())
    return zip_path


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--band", nargs=2, action="append", metavar=("NOME", "CARTELLA"), required=True)
    parser.add_argument("--out", default="dist/libreria", help="cartella della libreria (riscritta da zero)")
    args = parser.parse_args(argv)
    library = build_library([(name, Path(folder)) for name, folder in args.band], args.out)
    names = "-".join(slug(name) for name, _ in args.band)
    zip_path = zip_library(args.out, Path(args.out).parent / f"libreria-{names}-{library['generated']}.zip")
    lists = sum(len(b["setlists"]) for b in library["bands"])
    print(f"{len(library['songs'])} brani, {lists} scalette: {zip_path}")


if __name__ == "__main__":
    main()
