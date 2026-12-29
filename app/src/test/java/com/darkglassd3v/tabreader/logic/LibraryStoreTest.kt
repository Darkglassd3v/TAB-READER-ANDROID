package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LibraryStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val json = """{"format": 1, "songs": [{"id": "a", "title": "A", "parts": [
        {"label": "Accordi", "type": "chordpro", "file": "songs/a.cho"}]}], "bands": []}"""

    private fun zip(vararg entries: Pair<String, String>): ByteArrayInputStream {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            entries.forEach { (name, text) ->
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray())
                z.closeEntry()
            }
        }
        return ByteArrayInputStream(out.toByteArray())
    }

    @Test
    fun `senza libreria importata load restituisce null`() {
        assertNull(LibraryStore(tmp.root).load())
    }

    @Test
    fun `importa uno zip e poi lo ricarica`() {
        val store = LibraryStore(tmp.root)

        store.import(zip("library.json" to json, "songs/a.cho" to "{title: A}\nDO"))
        val loaded = store.load()!!

        assertEquals("A", loaded.library.songs[0].title)
        assertEquals("{title: A}\nDO", loaded.file(loaded.library.songs[0].parts[0]).readText())
    }

    @Test
    fun `accetta lo zip di una cartella con la libreria dentro`() {
        val store = LibraryStore(tmp.root)

        store.import(zip("libreria/library.json" to json, "libreria/songs/a.cho" to "DO"))

        assertEquals("DO", store.load()!!.let { it.file(it.library.songs[0].parts[0]) }.readText())
    }

    @Test
    fun `un nuovo import sostituisce quello di prima`() {
        val store = LibraryStore(tmp.root)
        store.import(zip("library.json" to json, "songs/a.cho" to "vecchio"))

        store.import(zip("library.json" to json.replace("\"A\"", "\"B\""), "songs/a.cho" to "nuovo"))

        val loaded = store.load()!!
        assertEquals("B", loaded.library.songs[0].title)
        assertEquals("nuovo", loaded.file(loaded.library.songs[0].parts[0]).readText())
    }

    @Test
    fun `uno zip sbagliato non tocca la libreria che c'era`() {
        val store = LibraryStore(tmp.root)
        store.import(zip("library.json" to json, "songs/a.cho" to "DO"))

        val failed = runCatching { store.import(zip("altro.txt" to "niente")) }

        assertTrue(failed.exceptionOrNull() is LibraryException)
        assertEquals("A", store.load()!!.library.songs[0].title)
    }

    @Test(expected = LibraryException::class)
    fun `una parte che manca nello zip viene rifiutata`() {
        LibraryStore(tmp.root).import(zip("library.json" to json))
    }

    @Test
    fun `una voce dello zip che esce dalla cartella viene rifiutata e non scrive niente fuori`() {
        val store = LibraryStore(tmp.root.resolve("app").apply { mkdirs() })

        val failed = runCatching {
            store.import(zip("library.json" to json, "songs/a.cho" to "DO", "../fuori.txt" to "x"))
        }

        assertTrue(failed.exceptionOrNull() is LibraryException)
        assertFalse(tmp.root.resolve("fuori.txt").exists())
    }

    @Test(expected = LibraryException::class)
    fun `un file che non e uno zip viene rifiutato`() {
        LibraryStore(tmp.root).import(ByteArrayInputStream("ciao".toByteArray()))
    }

    @Test
    fun `accetta gli zip fatti su windows con le barre rovesciate`() {
        val store = LibraryStore(tmp.root)

        store.import(zip("library.json" to json, "songs\\a.cho" to "DO"))

        assertEquals("DO", store.load()!!.let { it.file(it.library.songs[0].parts[0]) }.readText())
    }

    @Test
    fun `se l'import si e interrotto a meta dello scambio torna la libreria di prima`() {
        val store = LibraryStore(tmp.root)
        store.import(zip("library.json" to json, "songs/a.cho" to "DO"))
        // l'app è stata chiusa dopo aver messo da parte la libreria e prima di salvare la nuova
        assertTrue(File(tmp.root, "library").renameTo(File(tmp.root, "library-old")))

        val loaded = LibraryStore(tmp.root).load()

        assertEquals("DO", loaded?.let { it.file(it.library.songs[0].parts[0]) }?.readText())
        assertFalse(File(tmp.root, "library-old").exists())
    }
}
