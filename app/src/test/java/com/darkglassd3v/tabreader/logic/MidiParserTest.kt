package com.darkglassd3v.tabreader.logic

import com.darkglassd3v.tabreader.logic.MidiMessage.ControlChange
import com.darkglassd3v.tabreader.logic.MidiMessage.NoteOff
import com.darkglassd3v.tabreader.logic.MidiMessage.NoteOn
import com.darkglassd3v.tabreader.logic.MidiMessage.ProgramChange
import org.junit.Assert.assertEquals
import org.junit.Test

/** Android consegna i byte MIDI grezzi: più messaggi insieme, spezzati o con il clock in mezzo. */
class MidiParserTest {

    private val parser = MidiParser()

    private fun feed(vararg bytes: Int): List<MidiMessage> =
        parser.feed(ByteArray(bytes.size) { bytes[it].toByte() }, 0, bytes.size)

    @Test
    fun `note, control change e program change con il loro canale`() {
        assertEquals(listOf(NoteOn(1, 60, 127)), feed(0x90, 60, 127))
        assertEquals(listOf(NoteOff(1, 60)), feed(0x80, 60, 0))
        assertEquals(listOf(ControlChange(3, 64, 127)), feed(0xB2, 64, 127))
        assertEquals(listOf(ProgramChange(16, 5)), feed(0xCF, 5))
    }

    @Test
    fun `una nota con forza zero e una nota lasciata`() {
        assertEquals(listOf(NoteOff(1, 60)), feed(0x90, 60, 0))
    }

    @Test
    fun `piu messaggi nello stesso blocco`() {
        assertEquals(listOf(ProgramChange(1, 2), ControlChange(1, 20, 127)), feed(0xC0, 2, 0xB0, 20, 127))
    }

    @Test
    fun `un messaggio spezzato fra due blocchi`() {
        assertEquals(emptyList<MidiMessage>(), feed(0xB0, 64))
        assertEquals(listOf(ControlChange(1, 64, 127)), feed(127))
    }

    @Test
    fun `lo stato non ripetuto vale ancora per i dati che seguono`() {
        assertEquals(listOf(ControlChange(1, 64, 127), ControlChange(1, 64, 0)), feed(0xB0, 64, 127, 64, 0))
        assertEquals(listOf(ControlChange(1, 64, 127)), feed(64, 127))
    }

    @Test
    fun `il clock in mezzo a un messaggio non lo rompe`() {
        assertEquals(listOf(NoteOn(1, 60, 100)), feed(0x90, 0xF8, 60, 0xFE, 100))
    }

    @Test
    fun `i messaggi di sistema sono saltati e i dati orfani ignorati`() {
        assertEquals(emptyList<MidiMessage>(), feed(12, 34))
        assertEquals(listOf(ProgramChange(1, 7)), feed(0xF0, 0x7E, 1, 2, 3, 0xF7, 0xC0, 7))
        // dopo un messaggio di sistema lo stato precedente non vale più
        assertEquals(emptyList<MidiMessage>(), feed(0xF3, 1, 9))
        assertEquals(emptyList<MidiMessage>(), feed(0xE0, 1, 2, 0xD0, 3, 0xA0, 4, 5))
    }

    @Test
    fun `legge solo il pezzo indicato del blocco`() {
        val bytes = byteArrayOf(9, 9, 0xC0.toByte(), 4, 9)
        assertEquals(listOf(ProgramChange(1, 4)), parser.feed(bytes, 2, 2))
    }
}
