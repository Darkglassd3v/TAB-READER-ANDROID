"""Test dello script che trasforma i file grezzi di una band nella libreria di Tab Reader."""
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

import normalize as n

W = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"'


def make_docx(path, paragraphs):
    """Scrive un .docx minimo: ogni paragrafo è una lista di run (testo, grassetto); \t è una tabulazione."""
    body = []
    for runs in paragraphs:
        if isinstance(runs, str):
            runs = [(runs, False)]
        xml_runs = []
        for text, bold in runs:
            pieces = text.split("\t")
            inner = "<w:tab/>".join(f'<w:t xml:space="preserve">{p}</w:t>' for p in pieces)
            props = "<w:rPr><w:b/></w:rPr>" if bold else ""
            xml_runs.append(f"<w:r>{props}{inner}</w:r>")
        body.append(f"<w:p>{''.join(xml_runs)}</w:p>")
    doc = f'<?xml version="1.0"?><w:document {W}><w:body>{"".join(body)}</w:body></w:document>'
    with zipfile.ZipFile(path, "w") as z:
        z.writestr("word/document.xml", doc)


class LineKindTest(unittest.TestCase):
    def test_righe_di_tablatura(self):
        for line in ["G|-----|", "A|-1~-3~-5~---1~-3~----|", "E|---3-3-|", "e|--0h2--|", "D|-5-5-5-5-------|"]:
            self.assertTrue(n.is_tab_line(line), line)
        for line in ["G D A", "| x2 |", "RE- FA", "Gm|"]:
            self.assertFalse(n.is_tab_line(line), line)

    def test_sezioni_e_testo_cantato(self):
        for line in ["INTRO", "Verse", "RIT (x2)", "THOSE SWEET WORDS", "Rihanna", "BRIDGE (solo tastiera)", "Intro solo base", "Love On The Brain"]:
            self.assertTrue(n.is_section(line), line)
        for line in ["Per un'ora d'amore non so cosa farei", "chiudo gli occhi senza te", "le serate non finiscono mai"]:
            self.assertFalse(n.is_section(line), line)


class ChordLineTest(unittest.TestCase):
    def test_righe_di_accordi_italiani_e_inglesi(self):
        for line in ["RE- FA SIb FA", "Fa#-7 RE LA Fadim FA#- SI MI", "D#m Sib C7 F Sib",
                     "LA LA7+ RE", "DO MI- LA- FA | x2", "Cm7 F", "SOL/SI LA4 Asus4 Cadd9", "RE– FA",
                     # righe vere dei file di AURA: bassi minori, doppie barre, parole e refusi in mezzo
                     "LA-7 MI-7 FA RE-7 SOL/SOL4/SOL", "FA DO/MI RE-7 DO/RE-", "SI- SOL LA/SI- LA",
                     "FA#- SOL#- FA#- SOL#4/SOL#-", "LA- MI- LA- FA MI- DO stop", "SI- LA SOL 4V",
                     "SOL SI- MI- DO LA- SI- RE SOL----", "MI- RE DO Soò SI- RE",
                     "RE-/DO RE-/DO RE-/DO RE-/DO ( PAUSA)", "FA#-SI-7 LA RE SI- SOL RE"]:
            self.assertTrue(n.is_chord_line(line), line)

    def test_righe_che_non_sono_accordi(self):
        for line in ["INTRO", "STROFA", "SOLO", "RIT (x2)", "THOSE SWEET WORDS", "BREAK", "FINALE", "x2", "",
                     "STROFA PONTE RITORNELLO", "RIT (power chords)", "BRIDGE (solo tastiera)", "Rihanna",
                     "INTRO RIFF KEYBOARDS", "FINALE A CAPPELLA"]:
            self.assertFalse(n.is_chord_line(line), line)


class DocxTest(unittest.TestCase):
    def test_paragrafi_con_run_uniti_e_tabulazioni(self):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d, "a.docx")
            make_docx(p, [[("D#", True), ("m\tSib", False)], "", "  INTRO  "])
            self.assertEqual(n.docx_paragraphs(p), ["D#m Sib", "INTRO"])


class ChordProTest(unittest.TestCase):
    def test_sezioni_come_commenti_e_titolo_ripetuto_saltato(self):
        text = n.to_chordpro("BREATH AGAIN", "FRASSETTO",
                             ["BREATH AGAIN", "INTRO", "RE-   RE-", "STROFA", "RE- FA SIb FA"])
        self.assertEqual(text, "{title: BREATH AGAIN}\n{artist: FRASSETTO}\n"
                               "{comment: INTRO}\n[Dm] [Dm]\n{comment: STROFA}\n[Dm] [F] [Bb] [F]\n")

    def test_senza_artista(self):
        self.assertEqual(n.to_chordpro("WHY", "", ["DO MI-"]), "{title: WHY}\n[C] [Em]\n")

    def test_testo_cantato_e_tablature(self):
        text = n.to_chordpro("LEFT OUTSIDE ALONE", "", [
            "LEFT OUTSIDE ALONE", "Verse", "Bb C D", "G|-----|", "A|-1~-3~|", "D G",
            "Per un'ora d'amore non so cosa farei", "E|--3--|"])
        self.assertEqual(text, "{title: LEFT OUTSIDE ALONE}\n{comment: Verse}\n[Bb] [C] [D]\n"
                               "{start_of_tab}\nG|-----|\nA|-1~-3~|\n{end_of_tab}\n[D] [G]\n"
                               "Per un'ora d'amore non so cosa farei\n{start_of_tab}\nE|--3--|\n{end_of_tab}\n")

    def test_scheda_con_il_solo_titolo_e_vuota(self):
        self.assertFalse(n.has_chart("LEFT OUTSIDE ALONE", ["LEFT OUTSIDE ALONE"]))
        self.assertFalse(n.has_chart("A", []))
        self.assertTrue(n.has_chart("WHY", ["WHY", "DO MI-"]))


class EnglishTest(unittest.TestCase):
    def test_accordi_italiani_in_notazione_inglese(self):
        cases = {"DO#-": "C#m", "SIb": "Bb", "Lab-": "Abm", "SOL/SI": "G/B", "RE-7": "Dm7", "DO#4": "C#sus4",
                 "Sim": "Bm", "FA7": "F7", "MIb": "Eb", "Re": "D", "SOL----": "G----", "SOL/SOL4/SOL": "G/Gsus4/G",
                 "LA#": "A#", "SI-7b5": "Bm7b5", "DOmaj7": "Cmaj7", "DO#dim": "C#dim"}
        for italian, english in cases.items():
            self.assertEqual(n.to_english(italian), english, italian)

    def test_accordi_attaccati_senza_spazio_separati(self):
        text = n.to_chordpro("KNOW MY NAME", "", ["LA# DO LA-RE9 SOL", "FA#-SI-7 LA RE"])
        self.assertEqual(text, "{title: KNOW MY NAME}\n[A#] [C] [Am] [D9] [G]\n[F#m] [Bm7] [A] [D]\n")

    def test_accordi_attaccati_con_basso_o_settima_maggiore_separati(self):
        text = n.to_chordpro("PROVA", "", ["LA-SOL/SI MI-DOmaj7 RE-SIm"])
        self.assertEqual(text, "{title: PROVA}\n[Am] [G/B] [Em] [Cmaj7] [Dm] [Bm]\n")

    def test_accordi_inglesi_e_parole_restano_come_sono(self):
        for token in ["Fadd9", "Faug", "Bb", "C#m", "Dm7", "G/B", "Asus4", "stop", "4V", "-", "PAUSA)", "(", "x2"]:
            self.assertEqual(n.to_english(token), token)


class SetlistLineTest(unittest.TestCase):
    def test_titolo_artista_e_nota(self):
        self.assertEqual(n.parse_setlist_line("ROLLING IN THE DEEP (ADELE) NO SEQUENZE"),
                         ("ROLLING IN THE DEEP", "ADELE", "NO SEQUENZE"))
        self.assertEqual(n.parse_setlist_line("THROUGH THE CHANGE (FRASSETTO"), ("THROUGH THE CHANGE", "FRASSETTO", ""))
        self.assertEqual(n.parse_setlist_line("I NEED A PRAY"), ("I NEED A PRAY", "", ""))
        self.assertEqual(n.parse_setlist_line("  WHY  (LENNOX)  "), ("WHY", "LENNOX", ""))


class MatchTest(unittest.TestCase):
    files = ["01 BREATH AGAIN.docx", "03 I_M BURNING FOIR YOU.docx", "04 PER UN_ORA D_AMORE.docx",
             "09 Through the changes CHORDS.docx", "12 MAKE ME FEEL MY LOVE.docx", "16 ONE.docx",
             "17 NO ONE.docx", "14 WE WILL RISE ACCORDI.docx", "13 RISE UP.docx"]

    def test_trova_il_file_anche_con_errori_di_battitura(self):
        cases = {"I’M BURNING FOR YOU": "03 I_M BURNING FOIR YOU.docx",
                 "PER UN’ORA D’AMORE": "04 PER UN_ORA D_AMORE.docx",
                 "THROUGH THE CHANGE": "09 Through the changes CHORDS.docx",
                 "MAKE YOU FEEL MY LOVE": "12 MAKE ME FEEL MY LOVE.docx",
                 "ONE": "16 ONE.docx", "NO ONE": "17 NO ONE.docx",
                 "WE WILL RISE": "14 WE WILL RISE ACCORDI.docx", "RISE UP": "13 RISE UP.docx"}
        for title, expected in cases.items():
            self.assertEqual(n.best_match(title, self.files), expected, title)

    def test_nessun_file_somigliante(self):
        self.assertIsNone(n.best_match("BOHEMIAN RHAPSODY", self.files))

    def test_etichetta_delle_parti_pdf(self):
        self.assertEqual(n.pdf_label("BASS BREATH AGAIN.pdf"), "Basso")
        self.assertEqual(n.pdf_label("18 SAY SOMETHING SPARTITO.pdf"), "Spartito")
        self.assertEqual(n.pdf_label("ONE.pdf"), "PDF")


class BuildTest(unittest.TestCase):
    def test_band_completa_con_scaletta_riserve_e_pdf(self):
        with tempfile.TemporaryDirectory() as d:
            src, out = Path(d, "grezzi"), Path(d, "libreria")
            (src / "RESERVE").mkdir(parents=True)
            make_docx(src / "00 BRANI AURA 2026 provvisoria.docx",
                      ["BRANI  AURA 2026 ( provvisoria)", "", "WHY (LENNOX) PIANO E VOCE", "BREATH AGAIN (FRASSETTO)",
                       "SAY SOMETHING (AGUILERA)"])
            make_docx(src / "01 BREATH AGAIN.docx", ["BREATH AGAIN", [("INTRO", True)], "RE-\tFA"])
            make_docx(src / "06 WHY.docx", ["WHY", "DO MI- LA- FA"])
            make_docx(src / "99 EXTRA.docx", ["DO"])
            (src / "18 SAY SOMETHING SPARTITO.pdf").write_bytes(b"%PDF-1.4 spartito")
            (src / "BASS BREATH AGAIN.pdf").write_bytes(b"%PDF-1.4 basso")
            make_docx(src / "RESERVE" / "Love On The Brain.docx", ["LOVE ON THE BRAIN", "LA- RE"])

            n.build_library([("AURA", src)], out)
            lib = json.loads((out / "library.json").read_text(encoding="utf-8"))

            band = lib["bands"][0]
            self.assertEqual(band["name"], "AURA")
            self.assertEqual([s["name"] for s in band["setlists"]], ["BRANI AURA 2026 (provvisoria)", "Riserve"])
            songs = {s["id"]: s for s in lib["songs"]}
            first = band["setlists"][0]["items"]
            self.assertEqual([songs[i["song"]]["title"] for i in first], ["WHY", "BREATH AGAIN", "SAY SOMETHING"])
            self.assertEqual(first[0]["note"], "PIANO E VOCE")
            self.assertEqual(songs[first[0]["song"]]["artist"], "LENNOX")
            breath = songs[first[1]["song"]]
            self.assertEqual([(p["label"], p["type"]) for p in breath["parts"]], [("Accordi", "chordpro"), ("Basso", "pdf")])
            for p in breath["parts"]:
                self.assertTrue((out / p["file"]).is_file(), p["file"])
            self.assertIn("{comment: INTRO}\n[Dm] [F]", (out / breath["parts"][0]["file"]).read_text(encoding="utf-8"))
            self.assertEqual([p["label"] for p in songs[first[2]["song"]]["parts"]], ["Spartito"])
            reserve = band["setlists"][1]["items"]
            self.assertEqual([songs[i["song"]]["title"] for i in reserve], ["LOVE ON THE BRAIN"])
            self.assertIn("EXTRA", [s["title"] for s in lib["songs"]])
            self.assertEqual(lib["format"], 1)

    def test_scheda_vuota_saltata_e_versione_piu_recente_per_prima(self):
        import os
        with tempfile.TemporaryDirectory() as d:
            src, out = Path(d, "grezzi"), Path(d, "libreria")
            src.mkdir()
            make_docx(src / "00 BRANI.docx", ["SCALETTA", "PER UN’ORA D’AMORE (CASSANO)", "LEFT OUTSIDE ALONE (ANASTACIA)"])
            make_docx(src / "04 PER UN_ORA D_AMORE.docx", ["Per un'ora d'amore", "DO#- MI"])
            make_docx(src / "PER UNORA D'AMORE.docx", ["tutto + 2 semi toni", "Bm D", "Per un'ora d'amore non so cosa farei"])
            make_docx(src / "21 LEFT OUTSIDE ALONE_.docx", ["LEFT OUTSIDE ALONE"])
            make_docx(src / "LEFT OUTSIDE ALONE .docx", ["LEFT OUTSIDE ALONE", "Bb C", "G|---|"])
            os.utime(src / "04 PER UN_ORA D_AMORE.docx", (1_000_000, 1_000_000))
            os.utime(src / "21 LEFT OUTSIDE ALONE_.docx", (1_000_000, 1_000_000))

            lib = n.build_library([("AURA", src)], out)

            songs = {s["title"]: s for s in lib["songs"]}
            self.assertEqual(sorted(songs), ["LEFT OUTSIDE ALONE", "PER UN’ORA D’AMORE"])
            ora = songs["PER UN’ORA D’AMORE"]["parts"]
            self.assertEqual([p["label"] for p in ora], ["Accordi", "Accordi (vecchia)"])
            self.assertIn("non so cosa farei", (out / ora[0]["file"]).read_text(encoding="utf-8"))
            self.assertIn("[C#m] [E]", (out / ora[1]["file"]).read_text(encoding="utf-8"))
            left = songs["LEFT OUTSIDE ALONE"]["parts"]
            self.assertEqual([p["label"] for p in left], ["Accordi"])
            self.assertIn("{start_of_tab}\nG|---|", (out / left[0]["file"]).read_text(encoding="utf-8"))

    def test_scheda_scritta_a_mano_sostituisce_le_schede_docx(self):
        with tempfile.TemporaryDirectory() as d:
            src, out = Path(d, "grezzi"), Path(d, "libreria")
            src.mkdir()
            make_docx(src / "00 BRANI.docx", ["SCALETTA", "PER UN’ORA D’AMORE (CASSANO)", "WHY (LENNOX)"])
            make_docx(src / "04 PER UN_ORA D_AMORE.docx", ["Per un'ora d'amore", "DO#- MI"])
            make_docx(src / "PER UNORA D'AMORE.docx", ["tutto + 2 semi toni", "Bm D", "Per un'ora d'amore non so cosa farei"])
            make_docx(src / "06 WHY.docx", ["WHY", "DO MI-"])
            hand = "{title: PER UN’ORA D’AMORE}\n{artist: CASSANO}\n{comment: INTRO}\n[C#m] [C#dim]\n"
            (src / "04 PER UN'ORA D'AMORE.cho").write_text(hand, encoding="utf-8")

            lib = n.build_library([("AURA", src)], out)

            songs = {s["title"]: s for s in lib["songs"]}
            self.assertEqual(sorted(songs), ["PER UN’ORA D’AMORE", "WHY"])
            ora = songs["PER UN’ORA D’AMORE"]["parts"]
            self.assertEqual([p["label"] for p in ora], ["Accordi"])
            self.assertEqual((out / ora[0]["file"]).read_text(encoding="utf-8"), hand)
            self.assertEqual([p["label"] for p in songs["WHY"]["parts"]], ["Accordi"])

    def test_zip_della_libreria(self):
        with tempfile.TemporaryDirectory() as d:
            out = Path(d, "libreria")
            out.mkdir()
            (out / "library.json").write_text("{}")
            (out / "songs").mkdir()
            (out / "songs" / "a.cho").write_text("DO")
            z = n.zip_library(out, Path(d, "libreria.zip"))
            with zipfile.ZipFile(z) as f:
                self.assertEqual(sorted(f.namelist()), ["library.json", "songs/a.cho"])


if __name__ == "__main__":
    unittest.main()
