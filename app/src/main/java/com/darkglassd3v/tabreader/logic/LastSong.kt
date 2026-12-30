package com.darkglassd3v.tabreader.logic

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Il brano aperto nel visore, per ripartire da lì se Android chiude l'app durante il concerto. */
@Serializable
data class LastSong(
    /** id della scaletta; null se il brano era aperto da «Tutti i brani». */
    val setlist: String?,
    val song: String,
    val index: Int,
) {
    fun encode(): String = Json.encodeToString(serializer(), this)

    companion object {
        fun decode(text: String?): LastSong? =
            text?.let { runCatching { Json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

/** Dove ripartire: l'elenco di brani, con il suo titolo, e il brano da aprire. */
data class ResumePoint(val title: String, val subtitle: String, val entries: List<SetlistEntry>, val index: Int)

/** null se la scaletta o il brano non ci sono più. */
fun Library.resume(last: LastSong): ResumePoint? {
    val band = bands.firstOrNull { b -> b.setlists.any { it.id == last.setlist } }
    val setlist = band?.setlists?.first { it.id == last.setlist }
    if (last.setlist != null && setlist == null) return null
    val entries = if (setlist != null) entriesOf(setlist) else search("").map { SetlistEntry(it, "") }
    // lo stesso brano può stare due volte in scaletta: prima si guarda il posto dov'era
    val index = if (entries.getOrNull(last.index)?.song?.id == last.song) last.index else entries.indexOfFirst { it.song.id == last.song }
    if (index < 0) return null
    return ResumePoint(setlist?.name ?: ALL_SONGS, band?.name.orEmpty(), entries, index)
}

/** Titolo dell'elenco con tutti i brani della libreria. */
const val ALL_SONGS = "Tutti i brani"
