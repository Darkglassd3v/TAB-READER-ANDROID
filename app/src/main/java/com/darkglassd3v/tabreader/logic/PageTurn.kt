package com.darkglassd3v.tabreader.logic

import android.view.KeyEvent
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class Turn { NEXT, PREV }

sealed interface Step {
    data class ScrollTo(val px: Int) : Step
    data object NextSong : Step
    data object PrevSong : Step
    data object Stay : Step
}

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

    fun step(turn: Turn, scroll: Int, max: Int, viewport: Int, hasNext: Boolean, hasPrev: Boolean): Step {
        if (!measured(max, viewport)) return Step.Stay
        val page = (viewport * PAGE).roundToInt().coerceAtLeast(1)
        return when (turn) {
            Turn.NEXT -> when {
                scroll < max -> Step.ScrollTo(minOf(max, scroll + page))
                hasNext -> Step.NextSong
                else -> Step.Stay
            }
            Turn.PREV -> when {
                scroll > 0 -> Step.ScrollTo(maxOf(0, scroll - page))
                hasPrev -> Step.PrevSong
                else -> Step.Stay
            }
        }
    }

    /** Pagina attuale e totale, contate a giri di pagina dall'inizio. */
    fun pageOf(scroll: Int, max: Int, viewport: Int): Pair<Int, Int> {
        if (!measured(max, viewport)) return 1 to 1
        val page = (viewport * PAGE).coerceAtLeast(1.0)
        val total = 1 + ceil(max / page).toInt()
        val current = if (scroll >= max) total else 1 + (scroll / page).roundToInt()
        return current.coerceIn(1, total) to total
    }

    /** ScrollState.maxValue vale Int.MAX_VALUE finché il contenuto non è stato misurato. */
    private fun measured(max: Int, viewport: Int) = max != Int.MAX_VALUE && viewport > 0
}
