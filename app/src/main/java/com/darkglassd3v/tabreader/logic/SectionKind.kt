package com.darkglassd3v.tabreader.logic

/** Tipo di una parte del brano, per darle un colore riconoscibile mentre si suona. */
enum class SectionKind {
    INTRO, VERSE, PRE_CHORUS, CHORUS, BRIDGE, RIFF, SOLO, BREAK, ENDING, OTHER;

    companion object {
        private val firstWord = Regex("[A-Za-zÀ-ÿ]+")

        /** Dalla prima parola del titolo della sezione: «Bridge1», «RIT (x2)», «PRE-RIT»… */
        fun of(text: String): SectionKind {
            val word = firstWord.find(text)?.value?.uppercase() ?: return OTHER
            return when {
                word.startsWith("INTRO") -> INTRO
                word.startsWith("STROF") || word.startsWith("VERSE") -> VERSE
                word.startsWith("PRE") -> PRE_CHORUS
                word.startsWith("RIT") || word.startsWith("CHORUS") -> CHORUS
                word.startsWith("BRIDGE") || word.startsWith("PONTE") || word.startsWith("SPECIAL") -> BRIDGE
                word.startsWith("RIFF") -> RIFF
                word == "SOLO" || word.startsWith("ASSOLO") -> SOLO
                word.startsWith("BREAK") || word == "STOP" || word.startsWith("INTERLUD") || word.startsWith("INTERMEZZ") -> BREAK
                word.startsWith("FINAL") || word.startsWith("OUTRO") || word == "CODA" || word == "FINE" -> ENDING
                else -> OTHER
            }
        }
    }
}
