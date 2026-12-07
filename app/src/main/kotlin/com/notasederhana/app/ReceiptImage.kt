package com.notasederhana.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.File

/** Menggambar nota menjadi gambar PNG (untuk dikirim lewat WhatsApp). */
object ReceiptImage {

    fun render(ctx: Context, r: Receipt, p: Prefs): Bitmap {
        val logo = ReceiptFormat.logoBitmap(p)
        val lines = ReceiptFormat.layout(r, p, logo != null)
        val cols = p.cols
        val pad = 40f
        val normalSize = 30f
        val bigSize = 44f

        fun paint(bold: Boolean, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (bold) Fonts.monoBold(ctx) else Fonts.mono(ctx)
            textSize = size
            color = Color.BLACK
        }

        // Lebar kertas mengikuti jumlah kolom dengan font monospasi
        val base = paint(false, normalSize)
        val charW = base.measureText("M")
        val textW = charW * cols
        val width = (textW + pad * 2).toInt()
        val lineH = normalSize * 1.45f
        val bigH = bigSize * 1.45f

        val logoW = (width * 0.55f)
        val logoH = if (logo != null) logoW * logo.height / logo.width else 0f

        var height = pad * 2
        for (l in lines) height += if (l.logo) logoH + 16f else if (l.big) bigH else lineH

        val bmp = Bitmap.createBitmap(width, height.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        var y = pad
        for (l in lines) {
            if (l.logo) {
                if (logo != null) {
                    val left = (width - logoW) / 2f
                    val dst = android.graphics.RectF(left, y, left + logoW, y + logoH)
                    c.drawBitmap(logo, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                }
                y += logoH + 16f
                continue
            }
            val size = if (l.big) bigSize else normalSize
            val pt = paint(l.bold, size)
            val h = if (l.big) bigH else lineH
            val baseline = y + h * 0.72f
            val x = if (l.center) (width - pt.measureText(l.text)) / 2f else pad
            c.drawText(l.text, x, baseline, pt)
            y += h
        }
        return bmp
    }

    fun save(ctx: Context, bmp: Bitmap, name: String): File {
        val dir = File(ctx.cacheDir, "nota").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }
}
