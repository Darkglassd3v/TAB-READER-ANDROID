package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarginCropTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val lightGrey = 0xFFF5F5F5.toInt()

    private fun page(width: Int, height: Int, ink: List<Pair<Int, Int>>, background: Int = white) =
        IntArray(width * height) { background }.also { px -> ink.forEach { (x, y) -> px[y * width + x] = black } }

    @Test
    fun `trova il riquadro dell'inchiostro con un po' di margine`() {
        val px = page(100, 200, listOf(20 to 30, 70 to 150))

        assertEquals(Bounds(15, 25, 76, 156), MarginCrop.contentBounds(px, 100, 200, pad = 5))
    }

    @Test
    fun `il margine non esce dalla pagina`() {
        val px = page(10, 10, listOf(0 to 0, 9 to 9))

        assertEquals(Bounds(0, 0, 10, 10), MarginCrop.contentBounds(px, 10, 10, pad = 5))
    }

    @Test
    fun `pagina bianca o quasi bianca non ha contenuto`() {
        assertNull(MarginCrop.contentBounds(page(10, 10, emptyList()), 10, 10, pad = 2))
        assertNull(MarginCrop.contentBounds(page(10, 10, emptyList(), background = lightGrey), 10, 10, pad = 2))
    }

    @Test
    fun `i pixel trasparenti contano come carta`() {
        val px = IntArray(16) { 0x00000000 }.also { it[5] = black }

        assertEquals(Bounds(1, 1, 2, 2), MarginCrop.contentBounds(px, 4, 4, pad = 0))
    }
}
