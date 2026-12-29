package com.darkglassd3v.tabreader.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.darkglassd3v.tabreader.logic.Bounds
import com.darkglassd3v.tabreader.logic.MarginCrop
import java.io.Closeable
import java.io.File
import kotlin.math.roundToInt

/**
 * Un PDF aperto, che disegna una pagina alla volta alla larghezza richiesta e senza i margini
 * bianchi. PdfRenderer accetta una sola pagina aperta per volta: per questo tutto è synchronized.
 * Si usa fuori dal thread dell'interfaccia.
 */
class PdfDocument private constructor(private val file: ParcelFileDescriptor, private val renderer: PdfRenderer) : Closeable {
    private var closed = false

    /** Riquadro di ogni pagina senza margini, in punti del PDF. */
    private val crops: List<Bounds> = (0 until renderer.pageCount).map(::crop)

    /** Altezza diviso larghezza di ogni pagina ritagliata. */
    val ratios: List<Float> = crops.map { (it.bottom - it.top).toFloat() / (it.right - it.left) }

    private fun crop(index: Int): Bounds = renderer.openPage(index).use { page ->
        val scale = SCAN_WIDTH.toFloat() / page.width.coerceAtLeast(1)
        val height = (page.height * scale).roundToInt().coerceIn(1, SCAN_WIDTH * MAX_RATIO)
        val bitmap = Bitmap.createBitmap(SCAN_WIDTH, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        val pixels = IntArray(SCAN_WIDTH * height)
        bitmap.getPixels(pixels, 0, SCAN_WIDTH, 0, 0, SCAN_WIDTH, height)
        bitmap.recycle()
        val ink = MarginCrop.contentBounds(pixels, SCAN_WIDTH, height, pad = SCAN_WIDTH / 50)
        if (ink == null) {
            Bounds(0, 0, page.width, page.height)
        } else {
            val left = (ink.left / scale).toInt()
            val top = (ink.top / scale).toInt()
            Bounds(
                left, top,
                (ink.right / scale).roundToInt().coerceIn(left + 1, maxOf(left + 1, page.width)),
                (ink.bottom / scale).roundToInt().coerceIn(top + 1, maxOf(top + 1, page.height)),
            )
        }
    }

    /** La pagina larga [width] pixel; null se nel frattempo il PDF è stato chiuso. */
    @Synchronized
    fun render(index: Int, width: Int): ImageBitmap? {
        if (closed) return null
        val crop = crops[index]
        val target = width.coerceIn(1, MAX_WIDTH)
        val scale = target.toFloat() / (crop.right - crop.left)
        val height = ((crop.bottom - crop.top) * scale).roundToInt().coerceAtLeast(1)
        return renderer.openPage(index).use { page ->
            val full = Bitmap.createBitmap(target, height, Bitmap.Config.ARGB_8888)
            full.eraseColor(Color.WHITE)
            val matrix = Matrix().apply {
                postTranslate(-crop.left.toFloat(), -crop.top.toFloat())
                postScale(scale, scale)
            }
            page.render(full, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            // RGB_565: metà memoria per le pagine che restano pronte attorno allo schermo
            val small = full.copy(Bitmap.Config.RGB_565, false)
            full.recycle()
            small.asImageBitmap()
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        renderer.close()
        file.close()
    }

    companion object {
        private const val SCAN_WIDTH = 800
        private const val MAX_RATIO = 20

        /** Oltre, una pagina ingrandita su un tablet non starebbe in memoria; resta leggibile. */
        private const val MAX_WIDTH = 3000

        fun open(file: File): PdfDocument {
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            var renderer: PdfRenderer? = null
            try {
                renderer = PdfRenderer(descriptor)
                return PdfDocument(descriptor, renderer)
            } catch (e: Throwable) {
                renderer?.close()
                descriptor.close()
                throw e
            }
        }
    }
}
