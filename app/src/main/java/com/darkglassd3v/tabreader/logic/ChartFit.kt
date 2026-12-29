package com.darkglassd3v.tabreader.logic

/**
 * Grandezza del testo di una scheda: prima quella automatica, che fa stare la riga più lunga in
 * una riga sola, poi la percentuale scelta con A− e A+. La percentuale si applica dopo: se si
 * applicasse prima, la riga più lunga verrebbe ristretta di nuovo e A+ non farebbe niente.
 */
object ChartFit {
    const val AUTO_PERCENT = 100
    const val MIN_PERCENT = 50
    const val MAX_PERCENT = 200
    private const val STEP_PERCENT = 10

    /**
     * Grandezza automatica: [preferred] se la riga più lunga ci sta, altrimenti più piccola in
     * proporzione ma mai sotto [min] (allora la riga va a capo).
     */
    fun fontSize(preferred: Float, widestAtPreferred: Float, available: Float, min: Float): Float {
        if (widestAtPreferred <= 0f || available <= 0f || widestAtPreferred <= available) return preferred
        return maxOf(min, preferred * available / widestAtPreferred)
    }

    /** La grandezza automatica ingrandita o rimpicciolita; oltre lo schermo gli accordi vanno a capo. */
    fun scaled(automatic: Float, percent: Int): Float = automatic * percent / AUTO_PERCENT

    /** Un tocco di A+ ([up]) o di A−. */
    fun step(percent: Int, up: Boolean): Int =
        (percent + if (up) STEP_PERCENT else -STEP_PERCENT).coerceIn(MIN_PERCENT, MAX_PERCENT)
}
