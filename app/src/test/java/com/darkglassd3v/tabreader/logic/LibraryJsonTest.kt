package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryJsonTest {

    private val sample = """
        {
          "format": 1,
          "songs": [
            {"id": "aura-breath-again", "title": "BREATH AGAIN", "artist": "FRASSETTO",
             "parts": [
               {"label": "Accordi", "type": "chordpro", "file": "songs/aura-breath-again.cho"},
               {"label": "Basso", "type": "pdf", "file": "pdf/aura-breath-again-basso.pdf"}
             ]},
            {"id": "aura-why", "title": "WHY", "artist": "LENNOX",
             "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/aura-why.cho"}]}
          ],
          "bands": [
            {"id": "aura", "name": "AURA", "setlists": [
              {"id": "aura-provvisoria", "name": "Brani AURA 2026 (provvisoria)", "items": [
                {"song": "aura-why", "note": "PIANO E VOCE"},
                {"song": "aura-breath-again"},
                {"song": "brano-che-non-esiste"}
              ]}
            ]}
          ]
        }
    """.trimIndent()

    @Test
    fun `legge bande, scalette e brani con le loro parti`() {
        val library = LibraryJson.parse(sample)

        assertEquals(listOf("AURA"), library.bands.map { it.name })
        assertEquals(2, library.songs.size)
        assertEquals(listOf("Accordi", "Basso"), library.song("aura-breath-again")!!.parts.map { it.label })
        assertEquals(PartType.PDF, library.song("aura-breath-again")!!.parts[1].kind)
    }

    @Test
    fun `una scaletta elenca i brani nel suo ordine con la nota e salta quelli che mancano`() {
        val library = LibraryJson.parse(sample)
        val setlist = library.bands[0].setlists[0]

        val entries = library.entriesOf(setlist)

        assertEquals(listOf("WHY", "BREATH AGAIN"), entries.map { it.song.title })
        assertEquals(listOf("PIANO E VOCE", ""), entries.map { it.note })
    }

    @Test
    fun `brano sconosciuto restituisce null`() {
        assertNull(LibraryJson.parse(sample).song("nessuno"))
    }

    @Test
    fun `i campi in piu sono ignorati e quelli facoltativi hanno un valore di partenza`() {
        val library = LibraryJson.parse(
            """{"format": 1, "generated": "2026-12-10", "songs": [{"id": "a", "title": "A"}], "bands": []}"""
        )
        assertEquals("", library.songs[0].artist)
        assertEquals(emptyList<Part>(), library.songs[0].parts)
    }

    @Test(expected = LibraryException::class)
    fun `testo che non e JSON viene rifiutato`() {
        LibraryJson.parse("non è json")
    }

    @Test(expected = LibraryException::class)
    fun `formato piu nuovo di quello conosciuto viene rifiutato`() {
        LibraryJson.parse("""{"format": 99, "songs": [], "bands": []}""")
    }

    @Test(expected = LibraryException::class)
    fun `un file che esce dalla cartella della libreria viene rifiutato`() {
        LibraryJson.parse(
            """{"format": 1, "songs": [{"id": "a", "title": "A", "parts": [
               {"label": "x", "type": "pdf", "file": "../../shared_prefs/x.pdf"}]}], "bands": []}"""
        )
    }

    @Test(expected = LibraryException::class)
    fun `un percorso assoluto viene rifiutato`() {
        LibraryJson.parse(
            """{"format": 1, "songs": [{"id": "a", "title": "A", "parts": [
               {"label": "x", "type": "pdf", "file": "/sdcard/x.pdf"}]}], "bands": []}"""
        )
    }

    @Test(expected = LibraryException::class)
    fun `un tipo di parte sconosciuto viene rifiutato`() {
        LibraryJson.parse(
            """{"format": 1, "songs": [{"id": "a", "title": "A", "parts": [
               {"label": "x", "type": "mp3", "file": "a.mp3"}]}], "bands": []}"""
        )
    }

    @Test
    fun `la ricerca ignora maiuscole e accenti e cerca anche nell'artista`() {
        val library = LibraryJson.parse(sample)

        assertEquals(listOf("WHY"), library.search("lènnox").map { it.title })
        assertEquals(listOf("BREATH AGAIN"), library.search("breath").map { it.title })
        assertEquals(listOf("BREATH AGAIN", "WHY"), library.search("  ").map { it.title })
    }

    private val a = Song("a", "A", parts = listOf(Part("Accordi", "chordpro", "songs/a.cho"), Part("Basso", "pdf", "pdf/a.pdf")))
    private val b = Song("b", "B", parts = listOf(Part("Accordi", "chordpro", "songs/b.cho")))
    private val evening = Setlist("s", "Serata", listOf(SetlistItem("a"), SetlistItem("b", "PIANO"), SetlistItem("a")))
    private val live = Library(songs = listOf(b, a), bands = listOf(Band("x", "BAND", listOf(evening))))

    @Test
    fun `si apre la parte preferita se il brano ce l'ha, altrimenti la prima`() {
        assertEquals(1, a.partIndex("Basso"))
        assertEquals(0, b.partIndex("Basso"))
        assertEquals(0, a.partIndex(null))
        assertEquals(0, Song("c", "C").partIndex("Basso"))
    }

    @Test
    fun `si riprende dal brano aperto nella sua scaletta`() {
        val resumed = live.resume(LastSong(setlist = "s", song = "a", index = 2))!!
        assertEquals("Serata", resumed.title)
        assertEquals("BAND", resumed.subtitle)
        assertEquals(listOf("a", "b", "a"), resumed.entries.map { it.song.id })
        assertEquals(2, resumed.index)
    }

    @Test
    fun `se la scaletta e cambiata si cerca il brano, se non c'e piu non si riprende`() {
        assertEquals(1, live.resume(LastSong("s", "b", index = 0))!!.index)
        assertEquals(null, live.resume(LastSong("s", "z", index = 0)))
        assertEquals(null, live.resume(LastSong("altra", "a", index = 0)))
    }

    @Test
    fun `da tutti i brani si riprende nell'elenco completo`() {
        val resumed = live.resume(LastSong(setlist = null, song = "b", index = 0))!!
        assertEquals(listOf("a", "b"), resumed.entries.map { it.song.id })
        assertEquals(1, resumed.index)
    }

    @Test
    fun `l'ultimo brano si salva e si rilegge`() {
        val last = LastSong("s", "a", 2)
        assertEquals(last, LastSong.decode(last.encode()))
        assertEquals(null, LastSong.decode(null))
        assertEquals(null, LastSong.decode("rotto"))
    }
}
