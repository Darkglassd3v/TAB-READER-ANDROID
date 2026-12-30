package com.darkglassd3v.tabreader.logic

/**
 * Pedale bluetooth e tasti del volume. La pressione breve conta al rilascio del tasto; tenuto giù
 * per la durata scelta cambia brano. Molti pedali mandano un colpo solo anche se tenuti giù: per
 * loro, e per il MIDI, due pressioni ravvicinate, quando la prima è rimasta ferma a fine (o
 * inizio) brano, cambiano brano.
 */
class KeyPresses {
    private val down = mutableSetOf<Turn>()
    private var held: Turn? = null
    private var stayed: Pair<Turn, Long>? = null

    fun down(turn: Turn, repeatCount: Int, heldMs: Long = 0, holdMs: Int = ControlSettings.DEFAULT_HOLD_MS): Press? = when {
        repeatCount == 0 -> { down += turn; held = null; null }
        turn !in down || held == turn || heldMs < holdMs -> null
        else -> { held = turn; Press.HOLD }
    }

    fun up(turn: Turn, now: Long, heldMs: Long = 0, holdMs: Int = ControlSettings.DEFAULT_HOLD_MS): Press? {
        // il rilascio di un tasto premuto prima di aprire il brano non è una pressione
        if (!down.remove(turn)) return null
        if (held == turn) {
            held = null
            return null
        }
        return if (heldMs >= holdMs) Press.HOLD else tap(turn, now)
    }

    /** Un colpo senza rilascio, come quelli MIDI. */
    fun tap(turn: Turn, now: Long): Press {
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
