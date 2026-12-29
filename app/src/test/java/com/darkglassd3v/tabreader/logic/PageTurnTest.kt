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
        assertEquals(Step.ScrollTo(850), PageTurn.step(Turn.NEXT, Press.TAP, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `avanti vicino alla fine si ferma alla fine`() {
        assertEquals(Step.ScrollTo(3000), PageTurn.step(Turn.NEXT, Press.TAP, scroll = 2500, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
    }

    @Test
    fun `una pressione alla fine del brano non cambia brano`() {
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, Press.TAP, scroll = 3000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, Press.TAP, scroll = 0, max = 0, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `indietro torna su e in cima una pressione non cambia brano`() {
        assertEquals(Step.ScrollTo(150), PageTurn.step(Turn.PREV, Press.TAP, scroll = 1000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.ScrollTo(0), PageTurn.step(Turn.PREV, Press.TAP, scroll = 300, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.PREV, Press.TAP, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
    }

    @Test
    fun `tenere premuto cambia brano in qualsiasi punto, se c'e`() {
        assertEquals(Step.NextSong, PageTurn.step(Turn.NEXT, Press.HOLD, scroll = 1000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.PrevSong, PageTurn.step(Turn.PREV, Press.HOLD, scroll = 1000, max = 3000, viewport = 1000, hasNext = true, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, Press.HOLD, scroll = 3000, max = 3000, viewport = 1000, hasNext = false, hasPrev = true))
        assertEquals(Step.Stay, PageTurn.step(Turn.PREV, Press.HOLD, scroll = 0, max = 3000, viewport = 1000, hasNext = true, hasPrev = false))
    }

    @Test
    fun `tenere premuto cambia brano anche prima che lo schermo sia misurato`() {
        assertEquals(Step.NextSong, PageTurn.step(Turn.NEXT, Press.HOLD, scroll = 0, max = Int.MAX_VALUE, viewport = 0, hasNext = true, hasPrev = false))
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
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, Press.TAP, scroll = 0, max = Int.MAX_VALUE, viewport = 1000, hasNext = true, hasPrev = false))
        assertEquals(Step.Stay, PageTurn.step(Turn.NEXT, Press.TAP, scroll = 0, max = 2000, viewport = 0, hasNext = true, hasPrev = false))
    }

    @Test
    fun `il colore del pulsante segue il punto del brano`() {
        // prima della misura e in cima: inizio; in mezzo: in corso; in fondo: fine
        assertEquals(Progress.START, PageTurn.progress(scroll = 0, max = Int.MAX_VALUE, viewport = 1000))
        assertEquals(Progress.START, PageTurn.progress(scroll = 0, max = 2000, viewport = 1000))
        assertEquals(Progress.MIDDLE, PageTurn.progress(scroll = 850, max = 2000, viewport = 1000))
        assertEquals(Progress.END, PageTurn.progress(scroll = 2000, max = 2000, viewport = 1000))
    }

    @Test
    fun `un brano che sta in uno schermo e gia alla fine`() {
        assertEquals(Progress.END, PageTurn.progress(scroll = 0, max = 0, viewport = 1000))
    }

    @Test
    fun `una pressione mentre la pagina scorre parte da dove la pagina sta andando`() {
        assertEquals(Step.ScrollTo(1700), PageTurn.step(Turn.NEXT, Press.TAP, scroll = 200, max = 3000, viewport = 1000, hasNext = true, hasPrev = true, heading = 850))
        assertEquals(Step.ScrollTo(0), PageTurn.step(Turn.PREV, Press.TAP, scroll = 200, max = 3000, viewport = 1000, hasNext = true, hasPrev = true, heading = 850))
    }

    @Test
    fun `una pressione mentre si arriva in fondo non vale come prima delle due che cambiano brano`() {
        assertEquals(Step.ScrollTo(3000), PageTurn.step(Turn.NEXT, Press.TAP, scroll = 2600, max = 3000, viewport = 1000, hasNext = true, hasPrev = true, heading = 3000))
        assertEquals(Step.ScrollTo(0), PageTurn.step(Turn.PREV, Press.TAP, scroll = 300, max = 3000, viewport = 1000, hasNext = true, hasPrev = true, heading = 0))
    }

    @Test
    fun `se il brano si allunga o si accorcia resta in alto la stessa riga`() {
        // alto 4000 con uno schermo da 1000: a 1500 c'è la riga a tre ottavi del brano
        assertEquals(3000, PageTurn.rescale(scroll = 1500, max = 3000, viewport = 1000, newMax = 7000, newViewport = 1000))
        assertEquals(750, PageTurn.rescale(scroll = 1500, max = 3000, viewport = 1000, newMax = 1000, newViewport = 1000))
        // girando il telefono cambia anche l'altezza dello schermo
        assertEquals(1500, PageTurn.rescale(scroll = 1500, max = 3000, viewport = 1000, newMax = 3600, newViewport = 400))
    }

    @Test
    fun `in cima si resta in cima e non si va oltre la fine`() {
        assertEquals(0, PageTurn.rescale(scroll = 0, max = 3000, viewport = 1000, newMax = 9000, newViewport = 1000))
        assertEquals(1000, PageTurn.rescale(scroll = 3000, max = 3000, viewport = 1000, newMax = 1000, newViewport = 1000))
        assertEquals(0, PageTurn.rescale(scroll = 1500, max = 3000, viewport = 1000, newMax = 0, newViewport = 1000))
    }

    @Test
    fun `prima della misura la posizione resta quella che e`() {
        assertEquals(700, PageTurn.rescale(scroll = 700, max = Int.MAX_VALUE, viewport = 0, newMax = 3000, newViewport = 1000))
    }
}
