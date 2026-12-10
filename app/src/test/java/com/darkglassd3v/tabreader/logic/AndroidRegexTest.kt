package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Android compila le regex con ICU, che rifiuta { e } non escapate accettate dalla JVM: nella
 * 0.1.0 ogni scheda era «non leggibile» sul telefono mentre tutti i test sul PC erano verdi.
 * Qui si controllano i testi delle Regex(...) del codice dell'app.
 */
class AndroidRegexTest {

    private val literal = Regex("Regex\\(\\s*(\"\"\"(.*?)\"\"\"|\"((?:[^\"\\\\]|\\\\.)*)\")", RegexOption.DOT_MATCHES_ALL)

    /** Toglie escape, \p{..} e quantificatori {n,m}: quello che resta non deve avere graffe. */
    private fun bareBraces(pattern: String): Boolean {
        val cleaned = pattern
            .replace(Regex("\\\\\\\\p\\{[A-Za-z_]+}|\\\\p\\{[A-Za-z_]+}"), "")
            .replace(Regex("\\{\\d+(,\\d*)?}"), "")
            .replace(Regex("\\\\\\\\[{}]|\\\\[{}]"), "")
        return '{' in cleaned || '}' in cleaned
    }

    @Test
    fun `nessuna regex dell'app ha graffe non escapate`() {
        val offenders = File("src/main/java").walk().filter { it.extension == "kt" }.flatMap { file ->
            literal.findAll(file.readText()).map { it.groupValues[2] + it.groupValues[3] }
                .filter(::bareBraces).map { "${file.name}: $it" }
        }.toList()

        assertEquals(emptyList<String>(), offenders)
    }
}
