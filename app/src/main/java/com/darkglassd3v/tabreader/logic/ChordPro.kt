package com.darkglassd3v.tabreader.logic

sealed interface ChartLine {
    /** Nome di una parte del brano: INTRO, STROFA, RIT… */
    data class Section(val text: String) : ChartLine

    /** Riga di accordi (o di testo), divisa in parole che a schermo vanno a capo intere. */
    data class Chords(val tokens: List<String>) : ChartLine

    data object Blank : ChartLine
}

data class Chart(val title: String, val artist: String, val lines: List<ChartLine>)

/**
 * Lettore di un sottoinsieme di ChordPro: title/t, artist/subtitle/st, comment/c/ci/cb come
 * sezioni; le altre direttive e le righe con # sono ignorate.
 * shortcut: gli accordi in linea come [Am]parola restano nel testo così come sono; da
 * disegnare sopra le sillabe quando arriveranno schede con il testo cantato.
 */
object ChordPro {
    private val directive = Regex("""^\{\s*([A-Za-z_]+)\s*(?::\s*(.*?))?\s*}$""")

    fun parse(text: String): Chart {
        var title = ""
        var artist = ""
        val lines = mutableListOf<ChartLine>()
        text.replace("\r\n", "\n").split('\n').forEach { raw ->
            val line = raw.trim()
            val d = directive.matchEntire(line)
            when {
                d != null -> {
                    val value = d.groupValues[2]
                    when (d.groupValues[1].lowercase()) {
                        "title", "t" -> title = value
                        "artist", "subtitle", "st" -> artist = value
                        "comment", "c", "ci", "cb", "comment_italic", "comment_box" -> lines += ChartLine.Section(value)
                    }
                }
                line.startsWith("#") -> Unit
                line.isEmpty() -> if (lines.isNotEmpty() && lines.last() != ChartLine.Blank) lines += ChartLine.Blank
                else -> lines += ChartLine.Chords(line.split(Regex("\\s+")))
            }
        }
        if (lines.lastOrNull() == ChartLine.Blank) lines.removeAt(lines.lastIndex)
        return Chart(title, artist, lines)
    }
}
