package com.darkglassd3v.tabreader.logic

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comandi imparati dalla pulsantiera: tasti bluetooth e messaggi MIDI, di qualsiasi modello. */
class ControlSettingsTest {

    private val key = Trigger.key(KeyEvent.KEYCODE_F5)
    private val note = Trigger.note(1, 60)

    @Test
    fun `senza niente di imparato valgono i tasti di sempre`() {
        val settings = ControlSettings()
        assertEquals(Command.PAGE_NEXT, settings.commandFor(Trigger.key(KeyEvent.KEYCODE_PAGE_DOWN)))
        assertEquals(Command.PAGE_PREV, settings.commandFor(Trigger.key(KeyEvent.KEYCODE_VOLUME_UP)))
        assertNull(settings.commandFor(key))
        assertNull(settings.commandFor(note))
    }

    @Test
    fun `un tasto e un messaggio midi imparati fanno il comando scelto`() {
        val settings = ControlSettings().learn(key, Command.SONG_NEXT).learn(note, Command.TEXT_BIGGER)
        assertEquals(Command.SONG_NEXT, settings.commandFor(key))
        assertEquals(Command.TEXT_BIGGER, settings.commandFor(note))
        assertNull(settings.commandFor(Trigger.note(2, 60)))
    }

    @Test
    fun `un tasto di sempre si puo imparare per un altro comando`() {
        val enter = Trigger.key(KeyEvent.KEYCODE_ENTER)
        val settings = ControlSettings().learn(enter, Command.SONG_TOP)
        assertEquals(Command.SONG_TOP, settings.commandFor(enter))
        assertEquals(Command.PAGE_NEXT, settings.commandFor(Trigger.key(KeyEvent.KEYCODE_SPACE)))
    }

    @Test
    fun `lo stesso tasto fa un comando solo, un comando puo avere piu tasti`() {
        val settings = ControlSettings().learn(key, Command.SONG_NEXT).learn(key, Command.SONG_PREV).learn(note, Command.SONG_PREV)
        assertEquals(emptyList<Trigger>(), settings.triggersOf(Command.SONG_NEXT))
        assertEquals(listOf(key, note), settings.triggersOf(Command.SONG_PREV))
    }

    @Test
    fun `togliere i tasti di un comando rimette quelli di sempre`() {
        val enter = Trigger.key(KeyEvent.KEYCODE_ENTER)
        val settings = ControlSettings().learn(enter, Command.SONG_TOP).forget(Command.SONG_TOP)
        assertEquals(Command.PAGE_NEXT, settings.commandFor(enter))
    }

    @Test
    fun `si salva e si rilegge, un testo rovinato torna alle impostazioni di partenza`() {
        val settings = ControlSettings(holdMs = 1200, programOpensSong = true, latching = true).learn(note, Command.NEXT_PART)
        assertEquals(settings, ControlSettings.decode(settings.encode()))
        assertEquals(ControlSettings(), ControlSettings.decode(null))
        assertEquals(ControlSettings(), ControlSettings.decode("{rotto"))
    }

    @Test
    fun `il program change apre il brano con quel numero solo se acceso e non imparato per altro`() {
        val program = Trigger.program(1, 2)
        assertNull(ControlSettings().songFor(program, count = 5))
        val on = ControlSettings(programOpensSong = true)
        // il programma 0 è il primo brano
        assertEquals(2, on.songFor(program, count = 5))
        assertEquals(0, on.songFor(Trigger.program(9, 0), count = 5))
        assertNull(on.songFor(Trigger.program(1, 5), count = 5))
        assertNull(on.songFor(note, count = 100))
        assertNull(on.learn(program, Command.SONG_TOP).songFor(program, count = 5))
    }

    @Test
    fun `sa se serve il midi`() {
        assertTrue(!ControlSettings().learn(key, Command.SONG_NEXT).usesMidi)
        assertTrue(ControlSettings().learn(note, Command.SONG_NEXT).usesMidi)
        assertTrue(ControlSettings(programOpensSong = true).usesMidi)
    }
}
