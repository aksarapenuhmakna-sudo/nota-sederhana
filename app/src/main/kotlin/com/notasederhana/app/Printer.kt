package com.notasederhana.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.text.Normalizer
import java.util.UUID

/** Satu baris pada nota. Dipakai bersama untuk tampilan layar, teks bagikan, dan ESC/POS. */
class Line(
    val text: String = "",
    val center: Boolean = false,
    val bold: Boolean = false,
    val big: Boolean = false,
    val logo: Boolean = false
)

object ReceiptFormat {

    private fun ascii(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        val sb = StringBuilder()
        for (ch in n) {
            if (ch == '\n' || ch.code in 32..126) sb.append(ch) else sb.append('?')
        }
        return sb.toString()
    }

    private fun wrap(s: String, w: Int): List<String> {
        val out = ArrayList<String>()
        for (para in s.split("\n")) {
            var cur = ""
            for (word in para.split(" ").filter { it.isNotEmpty() }) {
                var wd = word
                while (wd.length > w) {
                    if (cur.isNotEmpty()) {
                        out.add(cur)
                        cur = ""
                    }
                    out.add(wd.substring(0, w))
                    wd = wd.substring(w)
                }
                if (cur.isEmpty()) cur = wd
                else if (cur.length + 1 + wd.length <= w) cur += " $wd"
                else {
                    out.add(cur)
                    cur = wd
                }
            }
            out.add(cur)
        }
        return out
    }

    private fun lr(l: String, r: String, w: Int): String {
        val sp = w - l.length - r.length
        return if (sp >= 1) l + " ".repeat(sp) + r
        else l.take(maxOf(0, w - r.length - 1)) + " " + r
    }

    fun layout(r: Receipt, p: Prefs, hasLogo: Boolean): List<Line> {
        val w = p.cols
        val out = ArrayList<Line>()
        fun center(t: String, bold: Boolean = false, big: Boolean = false) {
            val width = if (big) w / 2 else w
            for (x in wrap(ascii(t), width)) out.add(Line(x, center = true, bold = bold, big = big))
        }
        fun left(t: String, bold: Boolean = false) = out.add(Line(t, bold = bold))
        fun rule() = out.add(Line("-".repeat(w)))
        fun kv(label: String, value: String) {
            val prefix = label.padEnd(9) + ": "
            val lines = wrap(ascii(value), w - prefix.length)
            lines.forEachIndexed { i, s -> left((if (i == 0) prefix else " ".repeat(prefix.length)) + s) }
        }

        if (hasLogo) out.add(Line(logo = true, center = true))
        center(p.shop, bold = true, big = true)
        if (p.address.isNotBlank()) center(p.address)
        if (p.phone.isNotBlank()) center("Telp " + p.phone)
        rule()
        kv("No", r.no)
        kv("Tanggal", fmtDate(r.date))
        if (r.buyerName.isNotBlank()) kv("Pembeli", r.buyerName)
        if (r.buyerAddress.isNotBlank()) kv("Alamat", r.buyerAddress)
        if (r.buyerPhone.isNotBlank()) kv("No HP", r.buyerPhone)
        rule()
        for (i in r.items) {
            for (x in wrap(ascii(i.name), w)) left(x)
            left(lr("  ${i.qty} x ${num(i.price)}", num(i.price * i.qty), w))
            if (i.disc > 0) left(lr("  Diskon", "-" + num(i.disc), w))
        }
        rule()
        if (r.discount > 0) {
            left(lr("Subtotal", num(r.total + r.discount), w))
            left(lr("Diskon", "-" + num(r.discount), w))
        }
        out.add(Line(lr("TOTAL", num(r.total), w), bold = true))
        left(lr("Bayar", num(r.paid), w))
        val diff = r.paid - r.total
        left(lr(if (diff >= 0) "Kembali" else "Kurang", num(Math.abs(diff)), w))
        if (p.footer.isNotBlank()) {
            rule()
            center(p.footer)
        }
        return out
    }

    fun logoBitmap(p: Prefs): Bitmap? {
        val f = p.logoFile
        return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }

    fun plainText(r: Receipt, p: Prefs): String {
        val w = p.cols
        val sb = StringBuilder()
        for (l in layout(r, p, false)) {
            if (l.center) {
                val pad = maxOf(0, (w - l.text.length) / 2)
                sb.append(" ".repeat(pad))
            }
            sb.append(l.text).append('\n')
        }
        return sb.toString()
    }

    private fun b(vararg v: Int): ByteArray = ByteArray(v.size) { v[it].toByte() }

    private fun raster(bmp: Bitmap, cols: Int): ByteArray {
        val dots = if (cols >= 48) 576 else 384
        val w = (dots / 2) / 8 * 8
        val h = (bmp.height * w / bmp.width.toFloat()).toInt().coerceIn(8, 200)
        val sc = Bitmap.createScaledBitmap(bmp, w, h, true)
        val wb = w / 8
        val data = ByteArray(wb * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val px = sc.getPixel(x, y)
                val lum = 0.299 * Color.red(px) + 0.587 * Color.green(px) + 0.114 * Color.blue(px)
                if (Color.alpha(px) > 128 && lum < 140) {
                    val idx = y * wb + x / 8
                    data[idx] = (data[idx].toInt() or (0x80 shr (x % 8))).toByte()
                }
            }
        }
        val o = ByteArrayOutputStream()
        o.write(b(0x1D, 0x76, 0x30, 0, wb and 0xFF, (wb shr 8) and 0xFF, h and 0xFF, (h shr 8) and 0xFF))
        o.write(data)
        return o.toByteArray()
    }

    fun escpos(r: Receipt, p: Prefs): ByteArray {
        val logo = logoBitmap(p)
        val o = ByteArrayOutputStream()
        o.write(b(0x1B, 0x40))
        for (l in layout(r, p, logo != null)) {
            if (l.logo) {
                if (logo != null) {
                    o.write(b(0x1B, 0x61, 1))
                    o.write(raster(logo, p.cols))
                    o.write(b(0x0A))
                }
                continue
            }
            o.write(b(0x1B, 0x61, if (l.center) 1 else 0))
            o.write(b(0x1B, 0x45, if (l.bold) 1 else 0))
            o.write(b(0x1D, 0x21, if (l.big) 0x11 else 0))
            o.write(ascii(l.text).toByteArray(Charsets.US_ASCII))
            o.write(b(0x0A))
        }
        o.write(b(0x1B, 0x45, 0))
        o.write(b(0x1D, 0x21, 0))
        o.write(b(0x1B, 0x61, 0))
        o.write(b(0x0A, 0x0A, 0x0A))
        o.write(b(0x1D, 0x56, 0))
        return o.toByteArray()
    }
}

object BtPrinter {
    private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun bonded(ctx: Context): List<BluetoothDevice> {
        val ad = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
        return try {
            ad.bondedDevices.toList()
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun send(ctx: Context, mac: String, data: ByteArray, done: (String?) -> Unit) {
        val app = ctx.applicationContext
        Thread {
            var err: String? = null
            try {
                val ad = app.getSystemService(BluetoothManager::class.java)?.adapter
                    ?: throw IllegalStateException("Bluetooth tidak tersedia di perangkat ini")
                if (!ad.isEnabled) throw IllegalStateException("Bluetooth belum menyala")
                val dev = ad.getRemoteDevice(mac)
                ad.cancelDiscovery()
                val sock = dev.createRfcommSocketToServiceRecord(SPP)
                sock.connect()
                val os = sock.outputStream
                var i = 0
                while (i < data.size) {
                    val n = minOf(512, data.size - i)
                    os.write(data, i, n)
                    os.flush()
                    i += n
                    Thread.sleep(30)
                }
                Thread.sleep(400)
                sock.close()
            } catch (e: Exception) {
                err = e.message ?: "Gagal mencetak. Pastikan printer menyala dan berada dekat."
            }
            Handler(Looper.getMainLooper()).post { done(err) }
        }.start()
    }
}
