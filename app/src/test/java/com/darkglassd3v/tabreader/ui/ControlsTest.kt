package com.darkglassd3v.tabreader.ui

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.darkglassd3v.tabreader.MainActivity
import com.darkglassd3v.tabreader.logic.Command
import com.darkglassd3v.tabreader.logic.ControlSettings
import com.darkglassd3v.tabreader.logic.MidiMessage
import com.darkglassd3v.tabreader.logic.MidiPresses
import com.darkglassd3v.tabreader.logic.Trigger
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pulsantiera generica: si impara premendola, bluetooth o MIDI, e comanda il visore. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ControlsTest {

    @get:Rule
    val compose = createEmptyComposeRule()
    private val presses = MidiPresses()

    @Before
    fun installLibrary() {
        val root = File(ApplicationProvider.getApplicationContext<Context>().filesDir, "library")
        File(root, "songs").mkdirs()
        val songs = listOf("UNO", "DUE", "TRE")
        songs.forEach { File(root, "songs/$it.cho").writeText("{title: $it}\n[C] [G]\n") }
        File(root, "songs/v.cho").writeText("{title: UNO}\n[Am] [E]\n")
        fun part(label: String, file: String) = """{"label": "$label", "type": "chordpro", "file": "songs/$file.cho"}"""
        val bass = """{"label": "Basso", "type": "pdf", "file": "pdf/basso.pdf"}"""
        File(root, "library.json").writeText(
            """{"format": 1, "songs": [
                 {"id": "UNO", "title": "UNO", "parts": [${part("Accordi", "UNO")}, ${part("Accordi (vecchia)", "v")}]},
                 {"id": "DUE", "title": "DUE", "parts": [${part("Accordi", "DUE")}, $bass]},
                 {"id": "TRE", "title": "TRE", "parts": [${part("Accordi", "TRE")}, $bass]}],
               "bands": [{"id": "b", "name": "BAND", "setlists": [{"id": "s", "name": "Serata",
                 "items": [{"song": "UNO"}, {"song": "DUE"}, {"song": "TRE"}]}]}]}"""
        )
    }

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ActivityScenario<MainActivity>.key(code: Int, time: Long = 10_000, heldMs: Long = 50) {
        onActivity {
            it.dispatchKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0))
            if (heldMs > 400) it.dispatchKeyEvent(KeyEvent(time, time + heldMs, KeyEvent.ACTION_DOWN, code, 1))
            it.dispatchKeyEvent(KeyEvent(time, time + heldMs, KeyEvent.ACTION_UP, code, 0))
        }
        compose.waitForIdle()
    }

    private fun ActivityScenario<MainActivity>.midi(vararg messages: MidiMessage) {
        onActivity { a -> messages.forEach { a.input.midi(it, presses, 10_000) } }
        compose.waitForIdle()
    }

    private fun ActivityScenario<MainActivity>.set(settings: ControlSettings) = onActivity { it.input.update(settings) }

    private fun learn(command: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Impara $command"))
        compose.onNodeWithContentDescription("Impara $command").performClick()
        compose.onNodeWithText("Premi il pedale", substring = true).assertIsDisplayed()
    }

    private fun openFirstSong() {
        waitFor("Serata")
        compose.onNodeWithText("Serata").performClick()
        compose.onNodeWithText("UNO").performClick()
        waitFor("G")
    }

    @Test
    fun `un tasto imparato cambia brano e resta riaprendo l'app`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            waitFor("Comandi")
            compose.onNodeWithText("Comandi").performClick()
            learn("Brano dopo")
            app.key(KeyEvent.KEYCODE_F5)
            // Robolectric non sa il nome dei tasti e mette il numero: vale lo stesso testo dell'app
            compose.onNodeWithText(Trigger.key(KeyEvent.KEYCODE_F5).label).assertExists()
        }
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            app.key(KeyEvent.KEYCODE_F5)
            compose.onNodeWithText("2/3  DUE").assertExists()
        }
    }

    @Test
    fun `un pedale midi imparato gira i brani`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            waitFor("Comandi")
            compose.onNodeWithText("Comandi").performClick()
            learn("Brano dopo")
            app.midi(MidiMessage.ControlChange(1, 20, 127), MidiMessage.ControlChange(1, 20, 0))
            compose.onNodeWithText("MIDI control 20, canale 1").assertExists()
            compose.onNodeWithText("‹ Indietro").performClick()

            openFirstSong()
            app.midi(MidiMessage.ControlChange(1, 20, 127), MidiMessage.ControlChange(1, 20, 0))
            compose.onNodeWithText("2/3  DUE").assertExists()
            app.midi(MidiMessage.ControlChange(1, 20, 127))
            compose.onNodeWithText("3/3  TRE").assertExists()
        }
    }

    @Test
    fun `il tasto indietro di android annulla e non viene imparato`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            waitFor("Comandi")
            compose.onNodeWithText("Comandi").performClick()
            learn("Pagina avanti")
            app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
            compose.onNodeWithText("Premi il pedale", substring = true).assertDoesNotExist()
            // la schermata resta aperta: si è annullato solo l'ascolto
            compose.onNodeWithContentDescription("Impara Pagina avanti").assertExists()
            app.onActivity { assertEquals(ControlSettings(), it.input.settings) }
        }
    }

    @Test
    fun `il program change apre il brano con quel numero solo se acceso`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            app.midi(MidiMessage.ProgramChange(1, 2))
            compose.onNodeWithText("1/3  UNO").assertExists()
            app.set(ControlSettings(programOpensSong = true))
            app.midi(MidiMessage.ProgramChange(1, 2))
            compose.onNodeWithText("3/3  TRE").assertExists()
            app.midi(MidiMessage.ProgramChange(1, 9))
            compose.onNodeWithText("3/3  TRE").assertExists()
        }
    }

    @Test
    fun `cambia parte passa alla prossima e poi torna alla prima`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.set(ControlSettings().learn(Trigger.note(1, 40), Command.NEXT_PART))
            openFirstSong()
            app.midi(MidiMessage.NoteOn(1, 40, 90))
            waitFor("Am")
            app.midi(MidiMessage.NoteOn(1, 40, 90))
            waitFor("G")
        }
    }

    @Test
    fun `la durata del tieni premuto vale per il pedale e per i pulsanti`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.set(ControlSettings(holdMs = 1200))
            openFirstSong()
            app.key(KeyEvent.KEYCODE_PAGE_DOWN, time = 10_000, heldMs = 900)
            compose.onNodeWithText("1/3  UNO").assertExists()
            compose.onNodeWithText("▶ DUE").performTouchInput { down(center); advanceEventTime(900); up() }
            compose.onNodeWithText("1/3  UNO").assertExists()
            app.key(KeyEvent.KEYCODE_PAGE_DOWN, time = 20_000, heldMs = 1300)
            compose.onNodeWithText("2/3  DUE").assertExists()
            compose.onNodeWithText("▶ TRE").performTouchInput { longClick(durationMillis = 1300) }
            compose.onNodeWithText("3/3  TRE").assertExists()
        }
    }

    @Test
    fun `il visore dice se la pedaliera midi e collegata`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            compose.onNodeWithText("MIDI", substring = true).assertDoesNotExist()
            app.set(ControlSettings(programOpensSong = true))
            compose.onNodeWithText("MIDI scollegato").assertExists()
            app.onActivity { it.input.midiDevices = listOf("Pedaliera") }
            compose.onNodeWithText("MIDI").assertExists()
        }
    }

    private fun ActivityScenario<MainActivity>.nextSong() = onActivity { it.input.stage!!.run(Command.SONG_NEXT) }.also { compose.waitForIdle() }

    @Test
    fun `la parte in pdf scelta si apre anche nei brani dopo che ce l'hanno`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            app.nextSong()
            compose.onNodeWithText("Accordi").assertIsSelected()
            compose.onNodeWithText("Basso").performClick()
            app.nextSong()
            compose.onNodeWithText("3/3  TRE").assertExists()
            compose.onNodeWithText("Basso").assertIsSelected()
            // tornando agli accordi la preferenza finisce
            compose.onNodeWithText("Accordi").performClick()
            app.onActivity { it.input.stage!!.run(Command.SONG_PREV) }
            compose.onNodeWithText("2/3  DUE").assertExists()
            compose.onNodeWithText("Accordi").assertIsSelected()
        }
    }

    @Test
    fun `se android chiude l'app si riparte dal brano aperto`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            app.nextSong()
        }
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            waitFor("2/3  DUE")
            // indietro torna alla scaletta e poi alla home, come sempre
            app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("TRE")
            app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("Serata")
        }
    }

    @Test
    fun `usciti dal brano l'app riparte dalla home`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            openFirstSong()
            app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("TRE")
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Serata")
            compose.onNodeWithText("1/3  UNO").assertDoesNotExist()
        }
    }

    @Test
    fun `colpi doppi vicino alla fine della scaletta si fermano all'ultimo brano`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.set(ControlSettings().learn(Trigger.note(1, 40), Command.SONG_NEXT).learn(Trigger.note(1, 41), Command.SONG_PREV))
            openFirstSong()
            app.nextSong()
            // arrivano tutti prima che lo schermo si ridisegni
            app.midi(MidiMessage.NoteOn(1, 40, 90), MidiMessage.NoteOn(1, 40, 90), MidiMessage.NoteOn(1, 40, 90))
            compose.onNodeWithText("3/3  TRE").assertExists()
            app.midi(*Array(5) { MidiMessage.NoteOn(1, 41, 90) })
            compose.onNodeWithText("1/3  UNO").assertExists()
        }
    }

    @Test
    fun `se un colpo manda due messaggi se ne impara uno solo`() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            waitFor("Comandi")
            compose.onNodeWithText("Comandi").performClick()
            learn("Brano dopo")
            app.midi(MidiMessage.ProgramChange(1, 3), MidiMessage.ControlChange(1, 20, 127))
            app.onActivity { assertEquals(listOf(Trigger.program(1, 3)), it.input.settings.triggersOf(Command.SONG_NEXT)) }
        }
    }
}
