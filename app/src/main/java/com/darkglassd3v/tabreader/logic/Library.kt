package com.darkglassd3v.tabreader.logic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Normalizer

/** Errore leggibile da mostrare a chi importa una libreria sbagliata. */
class LibraryException(message: String, cause: Throwable? = null) : Exception(message, cause)

enum class PartType { CHORDPRO, PDF }

@Serializable
data class Part(val label: String, val type: String, val file: String) {
    val kind: PartType
        get() = when (type) {
            "chordpro" -> PartType.CHORDPRO
            "pdf" -> PartType.PDF
            else -> throw LibraryException("Tipo di parte sconosciuto: $type")
        }
}

@Serializable
data class Song(val id: String, val title: String, val artist: String = "", val parts: List<Part> = emptyList()) {
    /** La parte da aprire: quella preferita (es. «Basso») se il brano ce l'ha, altrimenti la prima. */
    fun partIndex(preferred: String?): Int = parts.indexOfFirst { it.label == preferred }.coerceAtLeast(0)
}

@Serializable
data class SetlistItem(val song: String, val note: String = "")

@Serializable
data class Setlist(val id: String, val name: String, val items: List<SetlistItem> = emptyList())

@Serializable
data class Band(val id: String, val name: String, val setlists: List<Setlist> = emptyList())

/** Un brano dentro una scaletta, con la nota di quella scaletta (es. «PIANO E VOCE»). */
data class SetlistEntry(val song: Song, val note: String)

@Serializable
data class Library(
    val format: Int = 1,
    val songs: List<Song> = emptyList(),
    val bands: List<Band> = emptyList(),
) {
    private val byId by lazy { songs.associateBy { it.id } }

    fun song(id: String): Song? = byId[id]

    /** I brani della scaletta nel suo ordine; un riferimento a un brano che non c'è viene saltato. */
    fun entriesOf(setlist: Setlist): List<SetlistEntry> =
        setlist.items.mapNotNull { item -> song(item.song)?.let { SetlistEntry(it, item.note) } }

    /** Tutti i brani in ordine di titolo; la ricerca ignora maiuscole e accenti e guarda anche l'artista. */
    fun search(query: String): List<Song> {
        val q = fold(query.trim())
        return songs.filter { q.isEmpty() || fold(it.title).contains(q) || fold(it.artist).contains(q) }
            .sortedBy { fold(it.title) }
    }

    private fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
}

object LibraryJson {
    const val FILE_NAME = "library.json"
    private const val FORMAT = 1
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    fun parse(text: String): Library {
        val library = try {
            json.decodeFromString(Library.serializer(), text)
        } catch (e: Exception) {
            throw LibraryException("$FILE_NAME non è leggibile: ${e.message}", e)
        }
        if (library.format > FORMAT) {
            throw LibraryException("$FILE_NAME è nel formato ${library.format}: aggiorna Tab Reader")
        }
        library.songs.flatMap { it.parts }.forEach { part ->
            part.kind
            if (!isSafeRelativePath(part.file)) throw LibraryException("Percorso non valido: ${part.file}")
        }
        return library
    }

    fun encode(library: Library): String = json.encodeToString(Library.serializer(), library)

    /** Solo percorsi dentro la cartella della libreria: niente assoluti e niente «..». */
    fun isSafeRelativePath(path: String): Boolean =
        path.isNotBlank() && !path.startsWith("/") && !path.startsWith("\\") && !path.contains(':') &&
            path.split('/', '\\').none { it == ".." }
}
