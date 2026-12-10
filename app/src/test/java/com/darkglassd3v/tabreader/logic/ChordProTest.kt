package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class ChordProTest {

    @Test
    fun `legge titolo, artista, sezioni e righe di accordi`() {
        val chart = ChordPro.parse(
            """
            {title: BREATH AGAIN}
            {artist: FRASSETTO}
            {comment: INTRO}
            [RE-]   [RE-]
            [RE-]  [FA]

            {c: STROFA}
            [RE-] [FA] [SIb] [FA]
            """.trimIndent()
        )

        assertEquals("BREATH AGAIN", chart.title)
        assertEquals("FRASSETTO", chart.artist)
        assertEquals(
            listOf(
                ChartLine.Section("INTRO"),
                ChartLine.Chords(listOf("RE-", "RE-")),
                ChartLine.Chords(listOf("RE-", "FA")),
                ChartLine.Blank,
                ChartLine.Section("STROFA"),
                ChartLine.Chords(listOf("RE-", "FA", "SIb", "FA")),
            ),
            chart.lines,
        )
    }

    @Test
    fun `accetta le forme brevi, ignora le direttive sconosciute e i commenti con cancelletto`() {
        val chart = ChordPro.parse(
            "{t:WHY}\n{st: LENNOX}\n# nota per chi scrive\n{key: C}\n{ci: RIT}\n[DO] [MI-] [LA-] [FA]\n"
        )

        assertEquals("WHY", chart.title)
        assertEquals("LENNOX", chart.artist)
        assertEquals(
            listOf(ChartLine.Section("RIT"), ChartLine.Chords(listOf("DO", "MI-", "LA-", "FA"))),
            chart.lines,
        )
    }

    @Test
    fun `piu righe vuote di fila diventano una sola e quelle in cima e in fondo spariscono`() {
        val chart = ChordPro.parse("\n\n[DO]\n\n\n\n[RE]\n\n")

        assertEquals(
            listOf(ChartLine.Chords(listOf("DO")), ChartLine.Blank, ChartLine.Chords(listOf("RE"))),
            chart.lines,
        )
    }

    @Test
    fun `testo vuoto da una scheda vuota`() {
        val chart = ChordPro.parse("")
        assertEquals("", chart.title)
        assertEquals(emptyList<ChartLine>(), chart.lines)
    }

    @Test
    fun `accetta le righe di windows`() {
        val chart = ChordPro.parse("{title: A}\r\n[DO] [RE]\r\n")
        assertEquals("A", chart.title)
        assertEquals(listOf(ChartLine.Chords(listOf("DO", "RE"))), chart.lines)
    }

    @Test
    fun `il testo cantato resta una riga di testo, distinta dagli accordi`() {
        val chart = ChordPro.parse("[Bm] [D] [G] [Em]\nPer un'ora d'amore non so cosa farei\n")

        assertEquals(
            listOf(
                ChartLine.Chords(listOf("Bm", "D", "G", "Em")),
                ChartLine.Lyrics("Per un'ora d'amore non so cosa farei"),
            ),
            chart.lines,
        )
    }

    @Test
    fun `le tablature restano com'erano, spazi compresi, fino alla fine del blocco`() {
        val chart = ChordPro.parse(
            "{c: Verse}\n{start_of_tab}\nG|------|\nA|-1~ -3~|\n\n{end_of_tab}\n[D] [G]\n{sot}\nE|--3--|\n{eot}\n"
        )

        assertEquals(
            listOf(
                ChartLine.Section("Verse"),
                ChartLine.Tab("G|------|"),
                ChartLine.Tab("A|-1~ -3~|"),
                ChartLine.Blank,
                ChartLine.Chords(listOf("D", "G")),
                ChartLine.Tab("E|--3--|"),
            ),
            chart.lines,
        )
    }

    @Test
    fun `gli accordi dentro il testo restano nel testo`() {
        // shortcut documentato in ChordPro.kt: niente accordi sopra le sillabe per ora
        assertEquals(listOf(ChartLine.Lyrics("[Am]Hello [C]world")), ChordPro.parse("[Am]Hello [C]world").lines)
    }
}
