package com.notasederhana.app

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView

class ReceiptActivity : BaseActivity() {

    private var receipt: Receipt? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val r = db.receipt(intent.getLongExtra("id", -1))
        if (r == null) {
            finish()
            return
        }
        receipt = r

        val root = vbox().apply { setBackgroundColor(Pal.bg) }
        val top = hbox().apply {
            setBackgroundColor(Pal.surface)
            setPadding(dp(8), dp(8), dp(16), dp(8))
        }
        top.addView(btn("‹ Kembali") { finish() }.apply { background = null })
        top.addView(tv(r.no, 18f, true))
        root.addView(top, lp(MATCH, WRAP))

        val col = vbox().apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        val sv = ScrollView(this).apply { addView(col) }
        root.addView(sv, lp(MATCH, 0, 1f))

        // Kertas nota
        val paper = vbox().apply {
            setBackgroundColor(Pal.surface)
            setPadding(dp(14), dp(16), dp(14), dp(16))
        }
        val logo = ReceiptFormat.logoBitmap(prefs)
        for (l in ReceiptFormat.layout(r, prefs, logo != null)) {
            if (l.logo) {
                paper.addView(ImageView(this).apply {
                    setImageBitmap(logo)
                    adjustViewBounds = true
                    maxHeight = dp(80)
                }, lp(WRAP, WRAP).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(6) })
                continue
            }
            val t = TextView(this).apply {
                text = l.text
                typeface = if (l.bold) Fonts.monoBold(this@ReceiptActivity) else Fonts.mono(this@ReceiptActivity)
                setTextColor(Pal.fg)
                textSize = if (l.big) 15f else if (prefs.cols >= 48) 10f else 12f
                gravity = if (l.center) Gravity.CENTER_HORIZONTAL else Gravity.START
                setHorizontallyScrolling(true)
            }
            paper.addView(t, lp(MATCH, WRAP))
        }
        val hs = HorizontalScrollView(this).apply {
            isFillViewport = true
            addView(paper, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))
        }
        col.addView(hs.margin(b = 14))

        col.addView(btn("Cetak ke printer Bluetooth", primary = true) { printReceipt(r) }.margin(b = 8))
        col.addView(btn("Bagikan nota (teks)") { share(r) }.margin(b = 8))
        if (r.buyerPhone.isNotBlank()) {
            col.addView(btn("Kirim WhatsApp ke pembeli (gambar)") { whatsappImage(r) }.margin(b = 8))
        }
        col.addView(btn("Hapus nota", danger = true) {
            confirm("Hapus nota ${r.no}? Stok barang akan dikembalikan.", "Hapus") {
                db.deleteReceipt(r.id)
                toast("Nota dihapus")
                finish()
            }
        })
        setContentView(root)

        if (savedInstanceState == null && intent.getBooleanExtra("print", false)) {
            root.post { printReceipt(r) }
        }
    }

    private fun share(r: Receipt) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, ReceiptFormat.plainText(r, prefs))
        startActivity(Intent.createChooser(i, "Bagikan nota"))
    }

    private fun whatsappImage(r: Receipt) {
        try {
            // Render nota menjadi gambar
            val bmp = ReceiptImage.render(this, r, prefs)
            val file = ReceiptImage.save(this, bmp, r.no)
            val imageUri = NotaProvider.uriFor(packageName, file)

            // Intent untuk WhatsApp dengan gambar
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Coba langsung ke WhatsApp, jika tidak ada fallback ke chooser
            try {
                intent.setPackage("com.whatsapp")
                startActivity(intent)
            } catch (e: Exception) {
                try {
                    intent.setPackage("com.whatsapp.w4b") // WhatsApp Business
                    startActivity(intent)
                } catch (e2: Exception) {
                    // Fallback ke chooser jika WhatsApp tidak ditemukan
                    startActivity(Intent.createChooser(intent, "Bagikan gambar nota"))
                }
            }
        } catch (e: Exception) {
            toast("Gagal membuat gambar: ${e.message}")
        }
    }

    private fun whatsapp(r: Receipt) {
        var ph = r.buyerPhone.filter { it.isDigit() }
        if (ph.startsWith("0")) ph = "62" + ph.substring(1)
        val text = ReceiptFormat.plainText(r, prefs)
        val uri = Uri.parse("https://wa.me/$ph?text=" + Uri.encode(text))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {
            toast("WhatsApp tidak ditemukan")
        }
    }
}
