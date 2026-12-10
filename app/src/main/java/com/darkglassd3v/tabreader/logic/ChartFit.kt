package com.darkglassd3v.tabreader.logic

object ChartFit {
    /**
     * Grandezza del testo perché la riga più lunga stia in una riga sola: la scelta di chi suona
     * se ci sta, altrimenti più piccola in proporzione ma mai sotto [min] (allora la riga va a capo).
     */
    fun fontSize(preferred: Float, widestAtPreferred: Float, available: Float, min: Float): Float {
        if (widestAtPreferred <= 0f || available <= 0f || widestAtPreferred <= available) return preferred
        return maxOf(min, preferred * available / widestAtPreferred)
    }
}
