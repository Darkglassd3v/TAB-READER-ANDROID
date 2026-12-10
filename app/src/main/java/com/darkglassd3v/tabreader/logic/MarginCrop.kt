package com.darkglassd3v.tabreader.logic

/** Riquadro in pixel: right e bottom esclusi. */
data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Toglie i margini bianchi delle pagine PDF, così sul telefono le note e gli accordi sono più grandi. */
object MarginCrop {
    private const val PAPER = 235

    fun contentBounds(pixels: IntArray, width: Int, height: Int, pad: Int): Bounds? {
        var left = width
        var top = height
        var right = -1
        var bottom = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (isInk(pixels[row + x])) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    bottom = y
                }
            }
        }
        if (right < 0) return null
        return Bounds(
            maxOf(0, left - pad), maxOf(0, top - pad),
            minOf(width, right + 1 + pad), minOf(height, bottom + 1 + pad),
        )
    }

    private fun isInk(argb: Int): Boolean {
        if ((argb ushr 24) < 128) return false
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return r < PAPER || g < PAPER || b < PAPER
    }
}
