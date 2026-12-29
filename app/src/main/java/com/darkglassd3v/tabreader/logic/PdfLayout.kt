package com.darkglassd3v.tabreader.logic

import kotlin.math.roundToInt

/**
 * Pagine di un PDF una sotto l'altra, larghe [width] e separate da [gap] pixel. [ratios] è altezza
 * diviso larghezza di ogni pagina. Le altezze si sanno prima di disegnare, così il numero di
 * pagina è giusto subito e si disegnano solo le pagine vicine allo schermo.
 */
class PdfLayout(ratios: List<Float>, width: Int, private val gap: Int) {
    val heights: List<Int> = ratios.map { (it * width).roundToInt().coerceAtLeast(1) }

    /** Pagine a schermo, più quelle a uno schermo di distanza: il giro di pagina le trova pronte. */
    fun visible(scroll: Int, viewport: Int): IntRange {
        val from = scroll - viewport
        val to = scroll + 2 * viewport
        var top = 0
        var first = -1
        var last = -1
        heights.forEachIndexed { i, height ->
            if (top + height > from && top <= to) {
                if (first < 0) first = i
                last = i
            }
            top += height + gap
        }
        return if (first < 0) IntRange.EMPTY else first..last
    }
}
