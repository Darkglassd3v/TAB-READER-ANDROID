package com.darkglassd3v.tabreader.ui

import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
import java.io.File

/** Prova dell'app intera sulla JVM: dalla home alla scaletta, al brano, al brano dopo. */
@RunWith(RobolectricTestRunner::class)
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
        File(root, "library.json").writeText(
            """{"format": 1, "songs": [
                 {"id": "a", "title": "PRIMO", "artist": "FRASSETTO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/a.cho"}]},
                 {"id": "b", "title": "SECONDO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/b.cho"}]},
                 {"id": "c", "title": "LUNGO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/c.cho"}]}],
               "bands": [{"id": "aura", "name": "AURA", "setlists": [{"id": "p", "name": "Brani AURA 2026 (provvisoria)",
                 "items": [{"song": "a", "note": "NO SEQUENZE"}, {"song": "b"}]},
                 {"id": "l", "name": "Prove", "items": [{"song": "c"}, {"song": "a"}]}]}]}"""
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
            if (held) it.dispatchKeyEvent(KeyEvent(time, time + 500, KeyEvent.ACTION_DOWN, code, 1))
            it.dispatchKeyEvent(KeyEvent(time, time + if (held) 600 else 50, KeyEvent.ACTION_UP, code, 0))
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
            compose.onNodeWithText("▶ SECONDO").performTouchInput { longClick() }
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

    @Test
    fun `fuori dal visore i tasti del volume non sono presi dall'app`() {
        installLibrary()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(null, activity.onTurn)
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
