package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pedale bluetooth e tasti del volume: pressione, tasto tenuto giù, doppia pressione a fine brano. */
class KeyPressesTest {

    private val keys = KeyPresses()

    @Test
    fun `una pressione breve conta quando il tasto si alza`() {
        assertNull(keys.down(Turn.NEXT, repeatCount = 0))
        assertEquals(Press.TAP, keys.up(Turn.NEXT, now = 1_000))
    }

    @Test
    fun `il tasto tenuto giu cambia brano una volta sola e al rilascio non gira pagina`() {
        assertNull(keys.down(Turn.NEXT, repeatCount = 0))
        assertEquals(Press.HOLD, keys.down(Turn.NEXT, repeatCount = 1))
        assertNull(keys.down(Turn.NEXT, repeatCount = 2))
        assertNull(keys.up(Turn.NEXT, now = 2_000))
    }

    @Test
    fun `due pressioni ravvicinate a fine brano cambiano brano`() {
        keys.down(Turn.NEXT, 0)
        keys.up(Turn.NEXT, now = 1_000)
        keys.stepped(Turn.NEXT, Step.Stay, now = 1_000)
        keys.down(Turn.NEXT, 0)
        assertEquals(Press.HOLD, keys.up(Turn.NEXT, now = 1_400))
    }

    @Test
    fun `la seconda pressione troppo tardi resta una pressione`() {
        keys.down(Turn.NEXT, 0)
        keys.up(Turn.NEXT, now = 1_000)
        keys.stepped(Turn.NEXT, Step.Stay, now = 1_000)
        keys.down(Turn.NEXT, 0)
        assertEquals(Press.TAP, keys.up(Turn.NEXT, now = 1_000 + KeyPresses.DOUBLE_MS + 1))
    }

    @Test
    fun `due pressioni ravvicinate mentre la pagina scorre non cambiano brano`() {
        keys.down(Turn.NEXT, 0)
        keys.up(Turn.NEXT, now = 1_000)
        keys.stepped(Turn.NEXT, Step.ScrollTo(3000), now = 1_000)
        keys.down(Turn.NEXT, 0)
        assertEquals(Press.TAP, keys.up(Turn.NEXT, now = 1_200))
    }

    @Test
    fun `la doppia pressione vale solo nella stessa direzione`() {
        keys.down(Turn.NEXT, 0)
        keys.up(Turn.NEXT, now = 1_000)
        keys.stepped(Turn.NEXT, Step.Stay, now = 1_000)
        keys.down(Turn.PREV, 0)
        assertEquals(Press.TAP, keys.up(Turn.PREV, now = 1_200))
    }
}
