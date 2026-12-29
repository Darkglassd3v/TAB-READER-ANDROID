package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartFitTest {

    @Test
    fun `se la riga piu lunga ci sta resta la grandezza scelta`() {
        assertEquals(34f, ChartFit.fontSize(preferred = 34f, widestAtPreferred = 300f, available = 360f, min = 20f), 0.01f)
    }

    @Test
    fun `se la riga piu lunga non ci sta il testo si rimpicciolisce quanto basta`() {
        assertEquals(17f, ChartFit.fontSize(preferred = 34f, widestAtPreferred = 720f, available = 360f, min = 10f), 0.01f)
    }

    @Test
    fun `non scende sotto il minimo leggibile e allora la riga va a capo`() {
        assertEquals(20f, ChartFit.fontSize(preferred = 34f, widestAtPreferred = 2000f, available = 360f, min = 20f), 0.01f)
    }

    @Test
    fun `scheda vuota o larghezza ancora sconosciuta tengono la grandezza scelta`() {
        assertEquals(34f, ChartFit.fontSize(preferred = 34f, widestAtPreferred = 0f, available = 360f, min = 20f), 0.01f)
        assertEquals(34f, ChartFit.fontSize(preferred = 34f, widestAtPreferred = 500f, available = 0f, min = 20f), 0.01f)
    }

    @Test
    fun `ogni passo di A+ cambia la grandezza, anche se quella automatica e gia ristretta`() {
        val automatic = ChartFit.fontSize(preferred = 34f, widestAtPreferred = 720f, available = 360f, min = 10f)
        val percents = generateSequence(ChartFit.MIN_PERCENT) { ChartFit.step(it, up = true) }.take(16).toList()
        assertEquals(ChartFit.MAX_PERCENT, percents.last())
        val sizes = percents.map { ChartFit.scaled(automatic, it) }
        sizes.zipWithNext().forEach { (a, b) -> assertTrue("$b non è più grande di $a", b > a) }
    }

    @Test
    fun `al cento per cento la grandezza e quella automatica`() {
        assertEquals(17f, ChartFit.scaled(17f, ChartFit.AUTO_PERCENT), 0.01f)
        assertEquals(18.7f, ChartFit.scaled(17f, ChartFit.step(ChartFit.AUTO_PERCENT, up = true)), 0.01f)
        assertEquals(15.3f, ChartFit.scaled(17f, ChartFit.step(ChartFit.AUTO_PERCENT, up = false)), 0.01f)
    }

    @Test
    fun `ai limiti la percentuale si ferma`() {
        assertEquals(ChartFit.MAX_PERCENT, ChartFit.step(ChartFit.MAX_PERCENT, up = true))
        assertEquals(ChartFit.MIN_PERCENT, ChartFit.step(ChartFit.MIN_PERCENT, up = false))
    }
}
