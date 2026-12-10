package com.darkglassd3v.tabreader.logic

/**
 * Pedale bluetooth e tasti del volume. La pressione breve conta al rilascio del tasto; tenuto giù
 * (alla prima ripetizione del tasto) cambia brano. Molti pedali non ripetono il tasto tenuto
 * giù: per loro due pressioni ravvicinate, quando la prima è rimasta ferma a fine (o inizio)
 * brano, cambiano brano.
 */
class KeyPresses {
    private var held: Turn? = null
    private var stayed: Pair<Turn, Long>? = null

    fun down(turn: Turn, repeatCount: Int): Press? = when {
        repeatCount == 0 -> { held = null; null }
        held == turn -> null
        else -> { held = turn; Press.HOLD }
    }

    fun up(turn: Turn, now: Long): Press? {
        if (held == turn) {
            held = null
            return null
        }
        val last = stayed
        return if (last != null && last.first == turn && now - last.second <= DOUBLE_MS) Press.HOLD else Press.TAP
    }

    /** Quello che ha fatto il visore: una pressione rimasta ferma apre la finestra della doppia. */
    fun stepped(turn: Turn, step: Step, now: Long) {
        stayed = if (step == Step.Stay) turn to now else null
    }

    companion object {
        const val DOUBLE_MS = 600L
    }
}
