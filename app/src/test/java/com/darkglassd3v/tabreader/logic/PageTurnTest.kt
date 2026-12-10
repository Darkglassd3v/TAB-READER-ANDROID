package com.darkglassd3v.tabreader.logic

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTurnTest {

    @Test
    fun `i tasti del pedale bluetooth e del volume girano pagina`() {
        listOf(
            KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_ENTER,
        ).forEach { assertEquals("tasto $it", Turn.NEXT, PageTurn.forKey(it)) }
        listOf(
            KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_VOLUME_UP,
        ).forEach { assertEquals("tasto $it", Turn.PREV, PageTurn.forKey(it)) }
    }

    @Test
    fun `gli altri tasti non girano pagina`() {
        assertNull(PageTurn.forKey(KeyEvent.KEYCODE_BACK))
        assertNull(PageTurn.forKey(KeyEvent.KEYCODE_A))
    }

    @Test
    fun `avanti scorre di quasi uno schermo lasciando una riga di contesto`() {
        assertEquals(Step.ScrollTo(850), PageTurn.step(Turn.NEXT, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `avanti vicino alla fine si ferma alla fine`() {
        assertEquals(Step.ScrollTo(3000), PageTurn.step(Turn.NEXT, scroll = 2500, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
    }

    @Test
    fun `avanti alla fine passa al brano dopo, se c'e`() {
        assertEquals(Step.NextSong, PageTurn.step(Turn.NEXT, scroll = 3000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, scroll = 3000, max = 3000, viewport = 1000, hasNext = false, hasPrev = true))
    }

    @Test
    fun `brano che sta in uno schermo passa subito al successivo`() {
        assertEquals(Step.NextSong, PageTurn.step(Turn.NEXT, scroll = 0, max = 0, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `indietro torna su e in cima va al brano prima`() {
        assertEquals(Step.ScrollTo(150), PageTurn.step(Turn.PREV, scroll = 1000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.ScrollTo(0), PageTurn.step(Turn.PREV, scroll = 300, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.PrevSong, PageTurn.step(Turn.PREV, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.PREV, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `numero di pagina dalla posizione`() {
        assertEquals(1 to 1, PageTurn.pageOf(scroll = 0, max = 0, viewport = 1000))
        assertEquals(1 to 4, PageTurn.pageOf(scroll = 0, max = 2550, viewport = 1000))
        assertEquals(2 to 4, PageTurn.pageOf(scroll = 850, max = 2550, viewport = 1000))
        assertEquals(4 to 4, PageTurn.pageOf(scroll = 2550, max = 2550, viewport = 1000))
    }

    @Test
    fun `prima che lo schermo sia misurato la pagina e 1 di 1 e il giro non fa niente`() {
        // ScrollState.maxValue vale Int.MAX_VALUE finché il contenuto non è stato misurato
        assertEquals(1 to 1, PageTurn.pageOf(scroll = 0, max = Int.MAX_VALUE, viewport = 1000))
        assertEquals(1 to 1, PageTurn.pageOf(scroll = 0, max = 2000, viewport = 0))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, scroll = 0, max = Int.MAX_VALUE, viewport = 1000, hasNext = true, hasPrev = false))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, scroll = 0, max = 2000, viewport = 0, hasNext = true, hasPrev = false))
    }
}
