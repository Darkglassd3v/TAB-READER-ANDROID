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
        assertEquals(Press.HOLD, keys.down(Turn.NEXT, repeatCount = 1, heldMs = 800, holdMs = 800))
        assertNull(keys.down(Turn.NEXT, repeatCount = 2, heldMs = 850, holdMs = 800))
        assertNull(keys.up(Turn.NEXT, now = 2_000, heldMs = 900, holdMs = 800))
    }

    @Test
    fun `il piede che si attarda sul pedale non cambia brano`() {
        keys.down(Turn.NEXT, repeatCount = 0)
        assertNull(keys.down(Turn.NEXT, repeatCount = 1, heldMs = 400, holdMs = 800))
        assertNull(keys.down(Turn.NEXT, repeatCount = 2, heldMs = 450, holdMs = 800))
        assertEquals(Press.TAP, keys.up(Turn.NEXT, now = 1_000, heldMs = 500, holdMs = 800))
    }

    @Test
    fun `tenuto giu senza ripetizioni del tasto cambia brano quando si alza`() {
        keys.down(Turn.NEXT, repeatCount = 0)
        assertEquals(Press.HOLD, keys.up(Turn.NEXT, now = 2_000, heldMs = 900, holdMs = 800))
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
