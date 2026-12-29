package com.darkglassd3v.tabreader.logic

import android.view.KeyEvent
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class Turn { NEXT, PREV }

/** Pressione breve: gira pagina. Tenuta (o doppia del pedale a fine brano): cambia brano. */
enum class Press { TAP, HOLD }

sealed interface Step {
    data class ScrollTo(val px: Int) : Step
    data object NextSong : Step
    data object PrevSong : Step
    data object Stay : Step
}

/** Inizio, mezzo e fine del brano: decidono il colore del pulsante «Avanti». */
enum class Progress { START, MIDDLE, END }

object PageTurn {
    /** Quanto di uno schermo scorre un giro di pagina: il resto resta visibile come contesto. */
    private const val PAGE = 0.85

    /** Pedali bluetooth (frecce, PagSu/PagGiù, spazio, invio) e tasti del volume. */
    fun forKey(keyCode: Int): Turn? = when (keyCode) {
        KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_MEDIA_NEXT -> Turn.NEXT
        KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> Turn.PREV
        else -> null
    }

    /**
     * La pressione breve gira solo le pagine e non cambia mai brano: a fine brano resta ferma.
     * Il brano cambia solo tenendo premuto, in qualsiasi punto del brano. Se la pagina sta ancora
     * scorrendo, [heading] è il punto dove sta andando: le pressioni veloci si sommano.
     */
    fun step(
        turn: Turn,
        press: Press,
        scroll: Int,
        max: Int,
        viewport: Int,
        hasNext: Boolean,
        hasPrev: Boolean,
        heading: Int? = null,
    ): Step {
        if (press == Press.HOLD) {
            return when (turn) {
                Turn.NEXT -> if (hasNext) Step.NextSong else Step.Stay
                Turn.PREV -> if (hasPrev) Step.PrevSong else Step.Stay
            }
        }
        if (!measured(max, viewport)) return Step.Stay
        val page = (viewport * PAGE).roundToInt().coerceAtLeast(1)
        val from = heading ?: scroll
        // in fondo o in cima; se ci si sta ancora arrivando non è una pressione rimasta ferma
        val edge = if (heading == null) Step.Stay else Step.ScrollTo(heading)
        return when (turn) {
            Turn.NEXT -> if (from < max) Step.ScrollTo(minOf(max, from + page)) else edge
            Turn.PREV -> if (from > 0) Step.ScrollTo(maxOf(0, from - page)) else edge
        }
    }

    /**
     * Dove scorrere quando il brano cambia altezza (altra grandezza del testo, telefono girato)
     * perché in alto resti la stessa riga.
     */
    fun rescale(scroll: Int, max: Int, viewport: Int, newMax: Int, newViewport: Int): Int {
        if (!measured(max, viewport) || !measured(newMax, newViewport)) return scroll
        val moved = scroll.toDouble() * (newMax + newViewport) / (max + viewport)
        return moved.roundToInt().coerceIn(0, newMax)
    }

    /** Pagina attuale e totale, contate a giri di pagina dall'inizio. */
    fun pageOf(scroll: Int, max: Int, viewport: Int): Pair<Int, Int> {
        if (!measured(max, viewport)) return 1 to 1
        val page = (viewport * PAGE).coerceAtLeast(1.0)
        val total = 1 + ceil(max / page).toInt()
        val current = if (scroll >= max) total else 1 + (scroll / page).roundToInt()
        return current.coerceIn(1, total) to total
    }

    /** A che punto è il brano; un brano che sta in uno schermo è già alla fine. */
    fun progress(scroll: Int, max: Int, viewport: Int): Progress = when {
        !measured(max, viewport) -> Progress.START
        scroll >= max -> Progress.END
        scroll <= 0 -> Progress.START
        else -> Progress.MIDDLE
    }

    /** ScrollState.maxValue vale Int.MAX_VALUE finché il contenuto non è stato misurato. */
    private fun measured(max: Int, viewport: Int) = max != Int.MAX_VALUE && viewport > 0
}
