package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class SectionKindTest {

    @Test
    fun `riconosce le parti in italiano e in inglese, anche con numeri e note dopo`() {
        val cases = mapOf(
            "INTRO" to SectionKind.INTRO, "Intro solo base" to SectionKind.INTRO, "INTRO RIFF KEYBOARDS" to SectionKind.INTRO,
            "STROFA" to SectionKind.VERSE, "Verse" to SectionKind.VERSE, "STROFA ( POWER CHORDS)" to SectionKind.VERSE,
            "PRE-RIT" to SectionKind.PRE_CHORUS, "Pre chorus" to SectionKind.PRE_CHORUS, "PRERIT" to SectionKind.PRE_CHORUS,
            "RIT" to SectionKind.CHORUS, "Rit." to SectionKind.CHORUS, "RITORNELLO" to SectionKind.CHORUS,
            "CHORUS" to SectionKind.CHORUS, "RIT (power chords)" to SectionKind.CHORUS,
            "BRIDGE" to SectionKind.BRIDGE, "Bridge1" to SectionKind.BRIDGE, "BRIDGE 3" to SectionKind.BRIDGE,
            "PONTE" to SectionKind.BRIDGE, "SPECIAL" to SectionKind.BRIDGE,
            "RIFF" to SectionKind.RIFF, "RIFF KEYBOARDS" to SectionKind.RIFF,
            "SOLO" to SectionKind.SOLO, "SOLO GTR" to SectionKind.SOLO, "ASSOLO" to SectionKind.SOLO,
            "BREAK" to SectionKind.BREAK, "BREAK (Assolo)" to SectionKind.BREAK, "STOP" to SectionKind.BREAK,
            "INTERLUDIO" to SectionKind.BREAK,
            "FINALE" to SectionKind.ENDING, "Finale" to SectionKind.ENDING, "OUTRO" to SectionKind.ENDING, "CODA" to SectionKind.ENDING,
        )
        cases.forEach { (text, kind) -> assertEquals(text, kind, SectionKind.of(text)) }
    }

    @Test
    fun `note e titoli che non sono parti restano note`() {
        listOf("THOSE SWEET WORDS", "(chitarra elettrica clean)", "Rihanna", "L,FRASSETTO", "(Tutti)", "", "RE- FA")
            .forEach { assertEquals(it, SectionKind.OTHER, SectionKind.of(it)) }
    }
}
