package com.darkglassd3v.tabreader.logic

import com.darkglassd3v.tabreader.logic.MidiMessage.ControlChange
import com.darkglassd3v.tabreader.logic.MidiMessage.NoteOff
import com.darkglassd3v.tabreader.logic.MidiMessage.NoteOn
import com.darkglassd3v.tabreader.logic.MidiMessage.ProgramChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Quale messaggio MIDI conta come un colpo di pedale. */
class MidiPressesTest {

    private val presses = MidiPresses()
    private val cc = Trigger.control(channel = 1, number = 64)

    @Test
    fun `la nota conta quando si preme, non quando si lascia`() {
        assertEquals(Trigger.note(1, 60), presses.of(NoteOn(1, 60, 100), latching = false))
        assertNull(presses.of(NoteOff(1, 60), latching = false))
    }

    @Test
    fun `ogni program change conta`() {
        assertEquals(Trigger.program(1, 5), presses.of(ProgramChange(1, 5), latching = false))
        assertEquals(Trigger.program(1, 5), presses.of(ProgramChange(1, 5), latching = false))
    }

    @Test
    fun `pedale a molla, 127 premuto e 0 lasciato, conta una volta per pressione`() {
        assertEquals(cc, presses.of(ControlChange(1, 64, 127), latching = false))
        assertNull(presses.of(ControlChange(1, 64, 0), latching = false))
        assertEquals(cc, presses.of(ControlChange(1, 64, 127), latching = false))
    }

    @Test
    fun `pedale che manda sempre 127 e mai 0 conta a ogni pressione`() {
        repeat(3) { assertEquals(cc, presses.of(ControlChange(1, 64, 127), latching = false)) }
    }

    @Test
    fun `pedale di espressione conta una volta sola quando passa la meta`() {
        val hits = listOf(10, 40, 63, 64, 80, 100, 127, 90, 30).count { presses.of(ControlChange(1, 64, it), latching = false) != null }
        assertEquals(1, hits)
    }

    @Test
    fun `pedale a interruttore, un colpo accende e quello dopo spegne, conta a ogni colpo`() {
        assertEquals(cc, presses.of(ControlChange(1, 64, 127), latching = true))
        assertEquals(cc, presses.of(ControlChange(1, 64, 0), latching = true))
        assertEquals(cc, presses.of(ControlChange(1, 64, 127), latching = true))
    }

    @Test
    fun `controlli diversi non si confondono`() {
        assertEquals(cc, presses.of(ControlChange(1, 64, 100), latching = false))
        assertEquals(Trigger.control(2, 64), presses.of(ControlChange(2, 64, 127), latching = false))
        assertEquals(Trigger.control(1, 65), presses.of(ControlChange(1, 65, 127), latching = false))
    }
}
