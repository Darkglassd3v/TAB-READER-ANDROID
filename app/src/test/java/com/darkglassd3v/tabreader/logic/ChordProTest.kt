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
            RE-   RE-
            RE-  FA

            {c: STROFA}
            RE- FA SIb FA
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
            "{t:WHY}\n{st: LENNOX}\n# nota per chi scrive\n{key: C}\n{ci: RIT}\nDO MI- LA- FA\n"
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
        val chart = ChordPro.parse("\n\nDO\n\n\n\nRE\n\n")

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
        val chart = ChordPro.parse("{title: A}\r\nDO RE\r\n")
        assertEquals("A", chart.title)
        assertEquals(listOf(ChartLine.Chords(listOf("DO", "RE"))), chart.lines)
    }
}
