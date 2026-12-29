package com.darkglassd3v.tabreader.logic

import org.junit.Assert.assertEquals
import org.junit.Test

/** Dove stanno le pagine di un PDF e quali vanno disegnate: tenerle tutte in memoria non si può. */
class PdfLayoutTest {

    /** Dieci pagine alte 1,5 volte la larghezza, a 1000 px: 1500 px l'una più 10 di stacco. */
    private val layout = PdfLayout(ratios = List(10) { 1.5f }, width = 1000, gap = 10)

    @Test
    fun `altezza delle pagine dalla loro forma e dalla larghezza`() {
        assertEquals(List(10) { 1500 }, layout.heights)
        assertEquals(List(10) { 3000 }, PdfLayout(List(10) { 1.5f }, width = 2000, gap = 10).heights)
    }

    @Test
    fun `si disegnano le pagine a schermo e quelle a uno schermo di distanza`() {
        assertEquals(0..1, layout.visible(scroll = 0, viewport = 1000))
        // da 4530 a 5530 si vede la quarta; con uno schermo prima e uno dopo, da 3530 a 6530
        assertEquals(2..4, layout.visible(scroll = 4530, viewport = 1000))
        assertEquals(8..9, layout.visible(scroll = 14_090, viewport = 1000))
    }

    @Test
    fun `prima della misura si disegna solo la prima pagina`() {
        assertEquals(0..0, layout.visible(scroll = 0, viewport = 0))
        assertEquals(IntRange.EMPTY, PdfLayout(emptyList(), 1000, 10).visible(0, 1000))
    }
}
