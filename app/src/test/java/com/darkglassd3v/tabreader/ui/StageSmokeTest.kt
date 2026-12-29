package com.darkglassd3v.tabreader.ui

import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.darkglassd3v.tabreader.BuildConfig
import com.darkglassd3v.tabreader.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Prova dell'app intera sulla JVM: dalla home alla scaletta, al brano, al brano dopo. Grafica
 * NATIVE: quella predefinita misura i testi in modo finto e un A+ che non fa niente passerebbe.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StageSmokeTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    /** La libreria e le schede si leggono in background: si aspetta che il testo compaia. */
    private fun waitFor(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun installLibrary() {
        val root = File(ApplicationProvider.getApplicationContext<android.content.Context>().filesDir, "library")
        File(root, "songs").mkdirs()
        File(root, "songs/a.cho").writeText("{title: PRIMO}\n{comment: INTRO}\n[RE-] [FA] [SIb] [DO]\n")
        File(root, "songs/b.cho").writeText("{title: SECONDO}\n[DO] [MI-] [LA-] [FA]\n")
        // un brano lungo parecchi schermi, per l'inizio, il mezzo e la fine
        File(root, "songs/c.cho").writeText(
            "{title: LUNGO}\n" + (1..40).joinToString("") { "{comment: STROFA $it}\n[C] [G] [Am] [F]\n[C] [G] [F] [C]\n" },
        )
        // una riga più larga dello schermo: la misura automatica è già ristretta
        File(root, "songs/d.cho").writeText("{title: LARGO}\n[Bbmaj7] [C#m7] [F#m7] [G#m7] [Amaj7] [Bsus4]\n")
        File(root, "songs/e.cho").writeText("{title: CANTATO}\n[C]\nuna riga di testo cantato lunga abbastanza da andare a capo sul telefono\n")
        File(root, "library.json").writeText(
            """{"format": 1, "songs": [
                 {"id": "a", "title": "PRIMO", "artist": "FRASSETTO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/a.cho"}]},
                 {"id": "b", "title": "SECONDO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/b.cho"}]},
                 {"id": "c", "title": "LUNGO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/c.cho"}]},
                 {"id": "d", "title": "LARGO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/d.cho"}]},
                 {"id": "e", "title": "CANTATO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/e.cho"}]}],
               "bands": [{"id": "aura", "name": "AURA", "setlists": [{"id": "p", "name": "Brani AURA 2026 (provvisoria)",
                 "items": [{"song": "a", "note": "NO SEQUENZE"}, {"song": "b"}]},
                 {"id": "l", "name": "Prove", "items": [{"song": "c"}, {"song": "a"}]},
                 {"id": "w", "name": "Larghi", "items": [{"song": "d"}, {"song": "c"}, {"song": "e"}]}]}]}"""
        )
    }

    @Test
    fun `senza libreria la home mostra la versione e il pulsante per importarla`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Tab Reader ${BuildConfig.VERSION_NAME}").assertExists()
            waitFor("Importa libreria (.zip)")
        }
    }

    @Test
    fun `schermo sempre acceso e luminosita al massimo`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val attrs = activity.window.attributes
                assertTrue(attrs.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
                assertEquals(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL, attrs.screenBrightness)
            }
        }
    }

    private fun key(scenario: ActivityScenario<MainActivity>, code: Int, time: Long, held: Boolean = false) {
        scenario.onActivity {
            it.dispatchKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0))
            if (held) it.dispatchKeyEvent(KeyEvent(time, time + 900, KeyEvent.ACTION_DOWN, code, 1))
            it.dispatchKeyEvent(KeyEvent(time, time + if (held) 950 else 50, KeyEvent.ACTION_UP, code, 0))
        }
    }

    @Test
    fun `dalla scaletta al brano, il brano cambia solo tenendo premuto`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor("AURA")
            compose.onNodeWithText("Brani AURA 2026 (provvisoria)").performClick()
            compose.onNodeWithText("NO SEQUENZE").assertExists()
            compose.onNodeWithText("PRIMO").performClick()

            compose.onNodeWithText("1/2  PRIMO").assertExists()
            waitFor("INTRO")
            compose.onNodeWithText("FRASSETTO  ·  NO SEQUENZE").assertExists()
            // il brano sta in uno schermo: il pulsante dice come si passa al prossimo
            compose.onNodeWithText("tieni premuto").assertExists()
            compose.onNodeWithText("▶ SECONDO").performClick()
            compose.onNodeWithText("1/2  PRIMO").assertExists()
            compose.onNodeWithText("▶ SECONDO").performTouchInput { longClick(durationMillis = 1_000) }
            compose.onNodeWithText("2/2  SECONDO").assertExists()

            // pedale bluetooth: una pressione in cima al brano non torna indietro, tenuto giù sì
            key(scenario, KeyEvent.KEYCODE_DPAD_LEFT, time = 10_000)
            compose.onNodeWithText("2/2  SECONDO").assertExists()
            key(scenario, KeyEvent.KEYCODE_DPAD_LEFT, time = 20_000, held = true)
            compose.onNodeWithText("1/2  PRIMO").assertExists()

            // pedale che non sa «tenere giù»: due pressioni ravvicinate a fine brano
            key(scenario, KeyEvent.KEYCODE_DPAD_RIGHT, time = 30_000)
            compose.onNodeWithText("1/2  PRIMO").assertExists()
            key(scenario, KeyEvent.KEYCODE_DPAD_RIGHT, time = 30_300)
            compose.onNodeWithText("2/2  SECONDO").assertExists()
        }
    }

    private fun nextButton(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    @Test
    fun `il pulsante avanti e verde in cima, giallo in mezzo, rosso a fine brano`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("AURA")
            compose.onNodeWithText("Prove").performClick()
            compose.onNodeWithText("LUNGO").performClick()
            waitFor("STROFA 1")
            compose.onNodeWithText("Avanti ▶").assert(nextButton("Inizio del brano"))
            compose.onNodeWithText("Avanti ▶").performClick()
            compose.onNodeWithText("Avanti ▶").assert(nextButton("Brano in corso"))
            repeat(40) {
                if (compose.onAllNodesWithText("Avanti ▶").fetchSemanticsNodes().isNotEmpty()) {
                    compose.onNodeWithText("Avanti ▶").performClick()
                }
            }
            compose.onNodeWithText("▶ PRIMO").assert(nextButton("Fine del brano: tieni premuto"))
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land")
    fun `in orizzontale i pulsanti stanno ai lati, alti quanto lo schermo`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("AURA")
            compose.onNodeWithText("Prove").performClick()
            compose.onNodeWithText("LUNGO").performClick()
            waitFor("STROFA 1")
            val screen = compose.onRoot().getBoundsInRoot()
            val next = compose.onNodeWithText("Avanti ▶").getBoundsInRoot()
            val prev = compose.onNodeWithText("◀ Indietro").getBoundsInRoot()
            val chords = compose.onNodeWithText("STROFA 1").getBoundsInRoot()
            assertTrue("Avanti a destra: $next su $screen", next.left > screen.right * 0.6f)
            assertTrue("Avanti alto: $next su $screen", next.bottom - next.top > (screen.bottom - screen.top) * 0.5f)
            assertTrue("Indietro a sinistra: $prev", prev.right < screen.right * 0.4f)
            assertTrue("accordi tra i pulsanti: $chords", chords.left >= prev.right && chords.top < next.bottom)
        }
    }

    private fun textHeight(text: String): Float =
        compose.onNodeWithText(text).getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }

    /** «3/12»: il numero di pagina del visore, in verticale. */
    private fun page(): String = compose
        .onAllNodes(SemanticsMatcher("numero di pagina") { n -> n.texts().any { it.matches(Regex("\\d+/\\d+")) } })
        .fetchSemanticsNodes().single().texts().single()

    private fun SemanticsNode.texts(): List<String> = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    @Test
    fun `ogni tocco di A+ e A− cambia la grandezza anche se la riga e piu larga dello schermo`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("AURA")
            compose.onNodeWithText("Larghi").performClick()
            compose.onNodeWithText("LARGO").performClick()
            waitFor("Bbmaj7")
            val automatic = textHeight("Bbmaj7")
            var before = automatic
            repeat(3) {
                compose.onNodeWithText("A+").performClick()
                val now = textHeight("Bbmaj7")
                assertTrue("A+ numero ${it + 1}: da $before a $now", now > before)
                before = now
            }
            repeat(5) {
                compose.onNodeWithText("A−").performClick()
                val now = textHeight("Bbmaj7")
                assertTrue("A− numero ${it + 1}: da $before a $now", now < before)
                before = now
            }
            // tenendo premuto A− si torna alla misura automatica
            compose.onNodeWithText("A−").performTouchInput { longClick(durationMillis = 1_000) }
            assertEquals(automatic, textHeight("Bbmaj7"), 0.01f)
        }
    }

    @Test
    fun `il testo cantato ingrandito non si sovrappone fra una riga e l'altra`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("AURA")
            compose.onNodeWithText("Larghi").performClick()
            compose.onNodeWithText("CANTATO").performClick()
            waitFor("C")
            repeat(10) { compose.onNodeWithText("A+").performClick() }
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText("una riga di testo", substring = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            val line = layout.getLineBottom(0) - layout.getLineTop(0)
            val font = with(layout.layoutInput.density) { layout.layoutInput.style.fontSize.toPx() }
            assertTrue("più righe: ${layout.lineCount}", layout.lineCount > 1)
            assertTrue("riga alta $line px con caratteri da $font px", line >= font)
        }
    }

    @Test
    fun `la grandezza scelta vale per quel brano e resta riaprendo l'app`() {
        installLibrary()
        fun open(song: String, wait: String) {
            waitFor("AURA")
            compose.onNodeWithText("Larghi").performClick()
            compose.onNodeWithText(song).performClick()
            waitFor(wait)
        }
        // si esce dal brano, altrimenti l'app riparte da lì
        fun leave() {
            compose.onNodeWithContentDescription("Torna alla scaletta").performClick()
            compose.waitForIdle()
        }
        var bigger = 0f
        var other = 0f
        ActivityScenario.launch(MainActivity::class.java).use {
            open("LUNGO", "STROFA 1")
            other = textHeight("STROFA 1")
            leave()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            open("LARGO", "Bbmaj7")
            val automatic = textHeight("Bbmaj7")
            repeat(2) { compose.onNodeWithText("A+").performClick() }
            bigger = textHeight("Bbmaj7")
            assertTrue("da $automatic a $bigger", bigger > automatic)
            leave()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            open("LARGO", "Bbmaj7")
            assertEquals(bigger, textHeight("Bbmaj7"), 0.01f)
            leave()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            open("LUNGO", "STROFA 1")
            assertEquals(other, textHeight("STROFA 1"), 0.01f)
        }
    }

    private fun openLongSong() {
        waitFor("AURA")
        compose.onNodeWithText("Prove").performClick()
        compose.onNodeWithText("LUNGO").performClick()
        waitFor("STROFA 1")
    }

    @Test
    fun `tre colpi di pedale veloci avanzano di tre pagine`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openLongSong()
            assertEquals("1", page().substringBefore('/'))
            compose.mainClock.autoAdvance = false
            repeat(3) {
                key(scenario, KeyEvent.KEYCODE_DPAD_RIGHT, time = 10_000L + it * 100)
                compose.mainClock.advanceTimeBy(48) // la pagina sta ancora scorrendo
            }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            assertEquals("4", page().substringBefore('/'))
        }
    }

    /** Prima STROFA che si vede, anche solo in parte. */
    private fun firstVisibleVerse(): Int = (1..40).first { n ->
        compose.onNodeWithText("STROFA $n").getBoundsInRoot().let { it.bottom > it.top }
    }

    @Test
    fun `cambiando grandezza a meta brano si resta sulla stessa strofa`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use {
            openLongSong()
            repeat(8) { compose.onNodeWithText("Avanti ▶").performClick() }
            val before = firstVisibleVerse()
            assertTrue("a metà brano: STROFA $before", before in 10..35)
            repeat(4) { compose.onNodeWithText("A−").performClick() }
            val after = firstVisibleVerse()
            assertTrue("da STROFA $before a STROFA $after", after in before - 1..before + 1)
        }
    }

    @Test
    fun `fuori dal visore i tasti del volume non sono presi dall'app`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(null, activity.input.stage)
            }
        }
    }

    @Test
    fun `uno zip arrivato da un'altra app chiede conferma prima di sostituire la libreria`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor("AURA")
            scenario.onActivity { it.incomingZip.value = android.net.Uri.parse("content://altra.app/libreria.zip") }

            waitFor("Importare questo file come libreria?")
            compose.onNodeWithText("Annulla").performClick()

            compose.onNodeWithText("Importare questo file come libreria?").assertDoesNotExist()
            compose.onNodeWithText("AURA").assertExists()
        }
    }
}
