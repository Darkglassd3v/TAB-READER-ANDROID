package com.darkglassd3v.tabreader.logic

sealed interface ChartLine {
    /** Nome di una parte del brano: INTRO, STROFA, RIT… */
    data class Section(val text: String) : ChartLine

    /** Riga di soli accordi, scritta come [RE-] [FA]: a schermo gli accordi vanno a capo interi. */
    data class Chords(val tokens: List<String>) : ChartLine

    /** Testo cantato o nota libera. */
    data class Lyrics(val text: String) : ChartLine

    /** Riga di tablatura: si mostra a caratteri di larghezza fissa, spazi compresi. */
    data class Tab(val text: String) : ChartLine

    data object Blank : ChartLine
}

data class Chart(val title: String, val artist: String, val lines: List<ChartLine>)

/**
 * Lettore di un sottoinsieme di ChordPro: title/t, artist/subtitle/st, comment/c/ci/cb come
 * sezioni, start_of_tab/sot … end_of_tab/eot per le tablature; le altre direttive e le righe
 * con # sono ignorate. Una riga fatta solo di [accordi] è una riga di accordi, le altre righe
 * sono testo.
 * shortcut: gli accordi in linea come [Am]parola restano nel testo così come sono; da
 * disegnare sopra le sillabe quando serviranno schede con accordi e testo sulla stessa riga.
 */
object ChordPro {
    // Niente regex con { } [ ]: il motore ICU di Android rifiuta la } e la ] non escapate che
    // la JVM accetta (0.1.0: ogni scheda «non leggibile» sul telefono, test verdi sul PC).
    private val name = Regex("[A-Za-z_]+")
    private val spaces = Regex("\\s+")

    /** {nome: valore} diventa nome to valore; null se la riga non è una direttiva. */
    private fun directive(line: String): Pair<String, String>? {
        if (line.length < 2 || !line.startsWith("{") || !line.endsWith("}")) return null
        val inner = line.substring(1, line.length - 1)
        val key = inner.substringBefore(':').trim()
        if (!name.matches(key)) return null
        return key.lowercase() to inner.substringAfter(':', "").trim()
    }

    /** [RE-] diventa RE-; null se la parola non è un accordo fra quadre. */
    private fun chord(token: String): String? {
        if (token.length < 3 || !token.startsWith("[") || !token.endsWith("]")) return null
        val inner = token.substring(1, token.length - 1)
        return inner.takeIf { '[' !in it && ']' !in it }
    }

    fun parse(text: String): Chart {
        var title = ""
        var artist = ""
        var inTab = false
        val lines = mutableListOf<ChartLine>()
        fun blank() {
            if (lines.isNotEmpty() && lines.last() != ChartLine.Blank) lines += ChartLine.Blank
        }
        text.replace("\r\n", "\n").split('\n').forEach { raw ->
            val line = raw.trim()
            val d = directive(line)
            when {
                d != null -> {
                    val value = d.second
                    when (d.first) {
                        "title", "t" -> title = value
                        "artist", "subtitle", "st" -> artist = value
                        "comment", "c", "ci", "cb", "comment_italic", "comment_box" -> lines += ChartLine.Section(value)
                        "start_of_tab", "sot" -> inTab = true
                        "end_of_tab", "eot" -> inTab = false
                    }
                }
                line.isEmpty() -> blank()
                inTab -> lines += ChartLine.Tab(raw.trimEnd())
                line.startsWith("#") -> Unit
                else -> {
                    val tokens = line.split(spaces)
                    val chords = tokens.map(::chord)
                    lines += if (chords.all { it != null }) ChartLine.Chords(chords.filterNotNull()) else ChartLine.Lyrics(line)
                }
            }
        }
        if (lines.lastOrNull() == ChartLine.Blank) lines.removeAt(lines.lastIndex)
        return Chart(title, artist, lines)
    }
}
