package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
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
}
