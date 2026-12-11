package com.darkglassd3v.tabreader.ui

import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.ui.test.junit4.createEmptyComposeRule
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
        File(root, "library.json").writeText(
            """{"format": 1, "songs": [
                 {"id": "a", "title": "PRIMO", "artist": "FRASSETTO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/a.cho"}]},
                 {"id": "b", "title": "SECONDO", "parts": [{"label": "Accordi", "type": "chordpro", "file": "songs/b.cho"}]}],
               "bands": [{"id": "aura", "name": "AURA", "setlists": [{"id": "p", "name": "Brani AURA 2026 (provvisoria)",
                 "items": [{"song": "a", "note": "NO SEQUENZE"}, {"song": "b"}]}]}]}"""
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
