package com.notasederhana.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView

class NewReceiptActivity : BaseActivity() {

    private val items = ArrayList<Item>()
    private lateinit var itemsBox: LinearLayout
    private lateinit var totalTv: TextView
    private lateinit var changeTv: TextView
    private lateinit var changeLabel: TextView
    private lateinit var paidEt: EditText
    private lateinit var nameEt: EditText
    private lateinit var addrEt: EditText
    private lateinit var phoneEt: EditText

    private var discPct = false
    private lateinit var discEt: EditText
    private lateinit var pctBtn: android.widget.Button
    private lateinit var rpBtn: android.widget.Button
    private lateinit var subTv: TextView
    private lateinit var discTv: TextView

    private fun subtotal(): Long {
        var t = 0L
        for (i in items) t += i.price * i.qty
        return t
    }

    private fun discount(): Long {
        val s = subtotal()
        val v = digits(discEt.text)
        return if (discPct) minOf(v, 100L) * s / 100L else minOf(v, s)
    }

    private fun total(): Long = subtotal() - discount()

    private fun styleToggle() {
        val on = roundBg(Pal.accent)
        val off = roundBg(Pal.surface, Pal.line)
        pctBtn.background = if (discPct) on else off
        pctBtn.setTextColor(if (discPct) android.graphics.Color.WHITE else Pal.fg)
        rpBtn.background = if (discPct) off else on
        rpBtn.setTextColor(if (discPct) Pal.fg else android.graphics.Color.WHITE)
        discEt.hint = if (discPct) "Diskon (0-100 %)" else "Diskon (nilai Rp)"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = vbox().apply { setBackgroundColor(Pal.bg) }

        val top = hbox().apply {
            setBackgroundColor(Pal.surface)
            setPadding(dp(8), dp(8), dp(16), dp(8))
        }
        top.addView(btn("‹ Kembali") { finish() }.apply { background = null })
        top.addView(tv("Nota baru", 18f, true))
        root.addView(top, lp(MATCH, WRAP))

        val col = vbox().apply { setPadding(dp(16), dp(14), dp(16), dp(24)) }
        val sv = ScrollView(this).apply { addView(col) }
        root.addView(sv, lp(MATCH, 0, 1f))

        col.addView(tv("PEMBELI", 12f, true, Pal.muted).margin(b = 8))
        nameEt = edit("Nama pembeli")
        addrEt = edit("Alamat pembeli", multiline = true)
        phoneEt = edit("No HP pembeli", phone = true)
        col.addView(nameEt.margin(b = 8))
        col.addView(addrEt.margin(b = 8))
        col.addView(phoneEt.margin(b = 8))

        col.addView(tv("BARANG", 12f, true, Pal.muted).margin(t = 14, b = 8))
        itemsBox = vbox()
        col.addView(itemsBox)
        col.addView(btn("+  Tambah barang") { pickProduct() }.margin(t = 4, b = 8))

        col.addView(tv("PEMBAYARAN", 12f, true, Pal.muted).margin(t = 14, b = 8))
        val pay = card()
        val sr = hbox()
        sr.addView(tv("Subtotal", 15f), lp(0, WRAP, 1f))
        subTv = tv(rp(0), 15f, true)
        sr.addView(subTv)
        pay.addView(sr.margin(b = 10))

        val dr = hbox()
        discEt = edit("Diskon (nilai Rp)", numeric = true).apply { moneyFormat { updateTotals() } }
        dr.addView(discEt, lp(0, WRAP, 1f))
        pctBtn = btn("%") {
            discPct = true
            styleToggle()
            updateTotals()
        }.apply { minWidth = dp(52); minimumWidth = dp(52) }
        rpBtn = btn("Rp") {
            discPct = false
            styleToggle()
            updateTotals()
        }.apply { minWidth = dp(52); minimumWidth = dp(52) }
        dr.addView(rpBtn, lp(WRAP, WRAP).apply { leftMargin = dp(8) })
        dr.addView(pctBtn, lp(WRAP, WRAP).apply { leftMargin = dp(4) })
        pay.addView(dr.margin(b = 4))
        discTv = tv("Potongan: -" + rp(0), 12f, false, Pal.muted)
        pay.addView(discTv.margin(b = 10))
        styleToggle()

        val tr = hbox()
        tr.addView(tv("Total", 15f), lp(0, WRAP, 1f))
        totalTv = tv(rp(0), 20f, true)
        tr.addView(totalTv)
        pay.addView(tr.margin(b = 10))
        paidEt = edit("Uang diterima (kosong = uang pas)", numeric = true).apply { moneyFormat { updateTotals() } }
        pay.addView(paidEt.margin(b = 8))
        val quick = hbox()
        quick.addView(btn("Uang pas") { paidEt.setText("") }, lp(0, WRAP, 1f).apply { rightMargin = dp(4) })
        for (amt in listOf(50000L, 100000L)) {
            quick.addView(btn(num(amt / 1000) + " rb") { paidEt.setText(num(amt)) }, lp(0, WRAP, 1f).apply { leftMargin = dp(4) })
        }
        pay.addView(quick.margin(b = 10))
        val cr = hbox()
        changeLabel = tv("Kembali", 15f)
        cr.addView(changeLabel, lp(0, WRAP, 1f))
        changeTv = tv(rp(0), 18f, true, Pal.good)
        cr.addView(changeTv)
        pay.addView(cr)
        col.addView(pay)

        val bar = hbox().apply {
            setBackgroundColor(Pal.surface)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dp(8).toFloat()
        }
        bar.addView(btn("Simpan") { save(false) }, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        bar.addView(btn("Simpan & cetak", primary = true) { save(true) }, lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        root.addView(bar, lp(MATCH, WRAP))

        setContentView(root)
        renderItems()
    }

    private fun updateTotals() {
        val t = total()
        subTv.text = rp(subtotal())
        discTv.text = "Potongan: -" + rp(discount())
        totalTv.text = rp(t)
        val paid = if (paidEt.text.isNullOrBlank()) t else digits(paidEt.text)
        val diff = paid - t
        changeTv.text = rp(Math.abs(diff))
        changeLabel.text = if (diff >= 0) "Kembali" else "Kurang"
        changeTv.setTextColor(if (diff >= 0) Pal.good else Pal.danger)
    }

    private fun renderItems() {
        itemsBox.removeAllViews()
        if (items.isEmpty()) {
            itemsBox.addView(tv("Belum ada barang. Tekan \"Tambah barang\".", 14f, false, Pal.muted).margin(b = 8))
        }
        items.forEachIndexed { idx, item ->
            val c = card()
            val head = hbox()
            head.addView(tv(item.name, 15f, true), lp(0, WRAP, 1f))
            head.addView(tv("×", 24f, true, Pal.danger).apply {
                setPadding(dp(12), dp(4), dp(4), dp(4))
                setOnClickListener {
                    items.removeAt(idx)
                    renderItems()
                }
            })
            c.addView(head)
            c.addView(tv(rp(item.price) + " / satuan", 12f, false, Pal.muted).margin(b = 8))
            val row = hbox()
            row.addView(btn("−") { changeQty(idx, -1) }.apply { minWidth = dp(48); minimumWidth = dp(48) })
            row.addView(tv(item.qty.toString(), 18f, true).apply { gravity = Gravity.CENTER }, lp(dp(56), WRAP))
            row.addView(btn("+") { changeQty(idx, 1) }.apply { minWidth = dp(48); minimumWidth = dp(48) })
            row.addView(View(this), lp(0, 1, 1f))
            row.addView(tv(rp(item.price * item.qty), 16f, true))
            c.addView(row)
            itemsBox.addView(c.margin(b = 8))
        }
        updateTotals()
    }

    private fun changeQty(idx: Int, d: Int) {
        val cur = items[idx]
        val nq = cur.qty + d
        if (nq <= 0) {
            items.removeAt(idx)
        } else {
            val p = db.product(cur.productId)
            if (p != null && p.track && nq > p.stock) {
                toast("Stok ${p.name} tinggal ${p.stock}")
                return
            }
            items[idx] = Item(cur.productId, cur.name, cur.price, nq)
        }
        renderItems()
    }

    private fun addProduct(p: Product): Boolean {
        val idx = items.indexOfFirst { it.productId == p.id }
        val have = if (idx >= 0) items[idx].qty else 0L
        if (p.track && have + 1 > p.stock) {
            toast(if (p.stock <= 0) "${p.name} stok habis" else "Stok ${p.name} tinggal ${p.stock}")
            return false
        }
        if (idx >= 0) items[idx] = Item(p.id, p.name, p.price, have + 1)
        else items.add(Item(p.id, p.name, p.price, 1))
        renderItems()
        return true
    }

    private fun pickProduct() {
        if (db.products().isEmpty()) {
            toast("Tambahkan produk dulu di tab Produk")
            return
        }
        val box = vbox().apply { setPadding(dp(16), dp(8), dp(16), 0) }
        val search = edit("Cari nama atau kode")
        val list = ListView(this)
        box.addView(search.margin(b = 8))
        box.addView(list, lp(MATCH, dp(320)))
        var shown: List<Product> = emptyList()
        fun fill(q: String) {
            shown = db.products(q)
            list.adapter = StyledAdapter(
                this,
                shown.map { "${it.name}\n${rp(it.price)}  •  " + (if (it.track) "stok ${it.stock}" else "tanpa stok") }
            )
        }
        fill("")
        search.onTextChange { fill(it) }
        list.setOnItemClickListener { _, _, pos, _ ->
            if (addProduct(shown[pos])) toast("${shown[pos].name} ditambahkan")
        }
        AlertDialog.Builder(this)
            .setTitle("Pilih barang")
            .setView(box)
            .setPositiveButton("Selesai", null)
            .showStyled()
    }

    private fun save(print: Boolean) {
        if (items.isEmpty()) {
            toast("Tambahkan barang dulu")
            return
        }
        val t = total()
        val paid = if (paidEt.text.isNullOrBlank()) t else digits(paidEt.text)
        try {
            val r = db.createReceipt(
                nameEt.text.toString().trim(), addrEt.text.toString().trim(),
                phoneEt.text.toString().trim(), items.toList(), discount(), paid
            )
            startActivity(
                Intent(this, ReceiptActivity::class.java).putExtra("id", r.id).putExtra("print", print)
            )
            finish()
        } catch (e: IllegalStateException) {
            toast(e.message ?: "Gagal menyimpan")
        }
    }
}
