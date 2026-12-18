package com.notasederhana.app

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class MainActivity : BaseActivity() {

    private lateinit var content: FrameLayout
    private lateinit var navIcons: List<ImageView>
    private lateinit var navPills: List<FrameLayout>
    private val navOutline = listOf(
        R.drawable.ic_nav_home, R.drawable.ic_nav_box, R.drawable.ic_nav_inbox,
        R.drawable.ic_nav_receipt, R.drawable.ic_nav_report, R.drawable.ic_nav_settings
    )
    private val navFilled = listOf(
        R.drawable.ic_nav_home_fill, R.drawable.ic_nav_box_fill, R.drawable.ic_nav_inbox_fill,
        R.drawable.ic_nav_receipt_fill, R.drawable.ic_nav_report_fill, R.drawable.ic_nav_settings_fill
    )
    private var current = 0
    private val tabNames = listOf("Beranda", "Produk", "Masuk", "Nota", "Laporan", "Atur")

    private val REQ_LOGO = 11
    private val REQ_BACKUP = 12
    private val REQ_RESTORE = 13
    private val REQ_EXPORT = 14

    private var reportYear = Calendar.getInstance().get(Calendar.YEAR)
    private var reportMonth = Calendar.getInstance().get(Calendar.MONTH)
    private var pendingExport: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)
        current = savedInstanceState?.getInt("tab") ?: 0

        val root = vbox().apply { setBackgroundColor(Pal.bg) }
        content = FrameLayout(this)
        root.addView(content, lp(MATCH, 0, 1f))

        val bar = hbox().apply {
            setBackgroundColor(Pal.surface)
            elevation = dp(8).toFloat()
        }
        val icons = ArrayList<ImageView>()
        val pills = ArrayList<FrameLayout>()
        tabNames.forEachIndexed { i, name ->
            val icon = ImageView(this).apply {
                setImageResource(navOutline[i])
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            val pill = FrameLayout(this).apply {
                addView(icon, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(10))
                contentDescription = name
                addView(pill, lp(dp(64), dp(36)))
                setOnClickListener { show(i) }
                setOnLongClickListener {
                    toast(name)
                    true
                }
            }
            icons.add(icon)
            pills.add(pill)
            bar.addView(cell, lp(0, WRAP, 1f))
        }
        navIcons = icons
        navPills = pills
        root.addView(bar, lp(MATCH, WRAP))
        setContentView(root)
        autoCheckUpdate()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", current)
    }

    override fun onResume() {
        super.onResume()
        show(current)
    }

    private fun show(i: Int) {
        current = i
        for (idx in navIcons.indices) {
            val sel = idx == i
            navIcons[idx].setImageResource(if (sel) navFilled[idx] else navOutline[idx])
            navIcons[idx].imageTintList = ColorStateList.valueOf(if (sel) Pal.accent else Pal.muted)
            navPills[idx].background = if (sel) roundBg(Color.argb(36, 15, 107, 99), 0, 18) else null
        }
        content.removeAllViews()
        val v = when (i) {
            0 -> homeView()
            1 -> productsView()
            2 -> stockInView()
            3 -> historyView()
            4 -> reportView()
            else -> settingsView()
        }
        content.addView(v, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // ---------- util tampilan ----------

    private fun page(title: String): Pair<ScrollView, LinearLayout> {
        val col = vbox().apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        col.addView(tv(title, 22f, true).margin(b = 12))
        val sv = ScrollView(this).apply {
            setBackgroundColor(Pal.bg)
            isFillViewport = true
            addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
        }
        return Pair(sv, col)
    }

    private fun section(text: String): TextView =
        tv(text.uppercase(), 12f, true, Pal.muted).margin(t = 18, b = 8)

    private fun stockLabel(p: Product): String =
        if (!p.track) "tanpa stok" else "stok ${p.stock} ${p.unit}"

    private fun stockColor(p: Product): Int =
        if (!p.track) Pal.muted else if (p.stock <= 0) Pal.danger else if (p.stock <= 5) Pal.warn else Pal.good

    private fun receiptRow(r: Receipt): View {
        val row = hbox().apply {
            background = roundBg(Pal.surface, Pal.line)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { openReceipt(r.id) }
        }
        val left = vbox()
        left.addView(tv(r.no, 15f, true))
        left.addView(tv(fmtDate(r.date) + if (r.buyerName.isNotBlank()) "  •  " + r.buyerName else "", 12f, false, Pal.muted))
        row.addView(left, lp(0, WRAP, 1f))
        row.addView(tv(rp(r.total), 15f, true))
        return row.margin(b = 8)
    }

    private fun openReceipt(id: Long) {
        startActivity(Intent(this, ReceiptActivity::class.java).putExtra("id", id))
    }

    // ---------- Beranda ----------

    private fun homeView(): View {
        val (sv, col) = page(prefs.shop.ifBlank { "Nota Sederhana" })

        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis
        val dayEnd = dayStart + 24L * 3600 * 1000
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val monthEnd = cal.timeInMillis
        val today = db.sales(dayStart, dayEnd)
        val month = db.sales(monthStart, monthEnd)

        col.addView(btn("+  Nota baru", primary = true) {
            startActivity(Intent(this, NewReceiptActivity::class.java))
        }.margin(b = 14))

        val stats = hbox()
        fun stat(label: String, v: Pair<Long, Int>): View {
            val c = card()
            c.addView(tv(label, 12f, false, Pal.muted))
            c.addView(tv(rp(v.first), 18f, true).margin(t = 4))
            c.addView(tv("${v.second} nota", 12f, false, Pal.muted).margin(t = 2))
            return c
        }
        stats.addView(stat("Hari ini", today), lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        stats.addView(stat("Bulan ini", month), lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        col.addView(stats)

        val low = db.lowStock()
        if (low.isNotEmpty()) {
            col.addView(section("Stok menipis"))
            for (p in low.take(6)) {
                val row = hbox().apply {
                    background = roundBg(Pal.surface, Pal.line)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                }
                row.addView(tv(p.name, 14f), lp(0, WRAP, 1f))
                row.addView(tv(stockLabel(p), 13f, true, stockColor(p)))
                col.addView(row.margin(b = 6))
            }
        }

        col.addView(section("Nota terakhir"))
        val last = db.receipts("", 5)
        if (last.isEmpty()) col.addView(tv("Belum ada nota. Tekan \"Nota baru\" untuk mulai.", 14f, false, Pal.muted))
        last.forEach { col.addView(receiptRow(it)) }
        return sv
    }

    // ---------- Produk ----------

    private fun productsView(): View {
        val (sv, col) = page("Produk")
        col.addView(btn("+  Tambah produk", primary = true) { productDialog(null) { show(1) } }.margin(b = 10))
        val search = edit("Cari nama atau kode")
        col.addView(search.margin(b = 10))
        val list = vbox()
        col.addView(list)

        fun fill(q: String) {
            list.removeAllViews()
            val items = db.products(q)
            if (items.isEmpty()) {
                list.addView(tv(if (q.isBlank()) "Belum ada produk. Tambahkan produk pertama Anda." else "Tidak ada yang cocok.", 14f, false, Pal.muted))
            }
            for (p in items) {
                val row = hbox().apply {
                    background = roundBg(Pal.surface, Pal.line)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    setOnClickListener { productDialog(p) { show(1) } }
                }
                val left = vbox()
                left.addView(tv(p.name, 15f, true))
                if (p.code.isNotBlank()) left.addView(tv(p.code, 12f, false, Pal.muted))
                row.addView(left, lp(0, WRAP, 1f))
                val right = vbox().apply { gravity = Gravity.END }
                right.addView(tv(rp(p.price), 15f, true))
                right.addView(tv(stockLabel(p), 12f, true, stockColor(p)))
                row.addView(right)
                list.addView(row.margin(b = 8))
            }
        }
        fill("")
        search.onTextChange { fill(it) }
        return sv
    }

    private fun productDialog(p: Product?, onSaved: () -> Unit) {
        val form = vbox().apply { setPadding(dp(20), dp(8), dp(20), 0) }
        val name = edit("Nama produk", p?.name ?: "")
        val code = edit("Kode / barcode (opsional)", p?.code ?: "")
        val price = edit("Harga jual", if (p != null) num(p.price) else "", numeric = true).apply { moneyFormat() }
        val stock = edit("Stok saat ini", if (p != null) p.stock.toString() else "0", numeric = true)
        val unit = edit("Satuan (pcs, kg, bks...)", p?.unit ?: "pcs")
        val track = CheckBox(this).apply {
            typeface = Fonts.body(this@MainActivity)
            text = "Lacak stok (matikan untuk jasa)"
            isChecked = p?.track ?: true
        }
        form.addView(name.margin(b = 8))
        form.addView(code.margin(b = 8))
        form.addView(price.margin(b = 8))
        form.addView(stock.margin(b = 8))
        form.addView(unit.margin(b = 8))
        form.addView(track)
        val sv = ScrollView(this).apply { addView(form) }

        val b = AlertDialog.Builder(this)
            .setTitle(if (p == null) "Produk baru" else "Ubah produk")
            .setView(sv)
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
        if (p != null) b.setNeutralButton("Hapus", null)
        val dlg = b.create()
        dlg.show()
        dlg.window?.decorView?.let { Fonts.applyTree(it, this) }
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val n = name.text.toString().trim()
            if (n.isEmpty()) {
                name.error = "Nama wajib diisi"
                return@setOnClickListener
            }
            db.saveProduct(
                Product(
                    p?.id ?: 0L, code.text.toString().trim(), n, digits(price.text),
                    digits(stock.text), unit.text.toString().trim().ifEmpty { "pcs" }, track.isChecked
                )
            )
            dlg.dismiss()
            onSaved()
        }
        if (p != null) {
            dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dlg.dismiss()
                confirm("Hapus produk \"${p.name}\"? Nota lama tetap tersimpan.", "Hapus") {
                    db.deleteProduct(p.id)
                    onSaved()
                }
            }
        }
    }

    // ---------- Barang masuk ----------

    private fun stockInView(): View {
        val (sv, col) = page("Barang masuk")
        val products = db.products()
        if (products.isEmpty()) {
            col.addView(tv("Tambahkan produk dulu di tab Produk, lalu catat barang masuk di sini.", 14f, false, Pal.muted))
            return sv
        }
        val form = card()
        form.addView(tv("Produk", 12f, false, Pal.muted))
        val spinner = Spinner(this)
        val spinAdapter = StyledAdapter(this, products.map { "${it.name}  (stok ${it.stock})" }, android.R.layout.simple_spinner_item)
        spinAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = spinAdapter
        form.addView(spinner.margin(b = 8))
        val qty = edit("Jumlah masuk", "", numeric = true)
        val note = edit("Catatan (opsional, mis. nama pemasok)")
        form.addView(qty.margin(b = 8))
        form.addView(note.margin(b = 10))
        form.addView(btn("Simpan barang masuk", primary = true) {
            val q = digits(qty.text)
            if (q <= 0) {
                qty.error = "Isi jumlah"
                return@btn
            }
            db.addStockIn(products[spinner.selectedItemPosition].id, q, note.text.toString().trim())
            toast("Stok bertambah $q")
            show(2)
        })
        col.addView(form)

        col.addView(section("Riwayat barang masuk"))
        val ins = db.stockIns()
        if (ins.isEmpty()) col.addView(tv("Belum ada catatan.", 14f, false, Pal.muted))
        for (s in ins) {
            val row = hbox().apply {
                background = roundBg(Pal.surface, Pal.line)
                setPadding(dp(14), dp(10), dp(8), dp(10))
            }
            val left = vbox()
            left.addView(tv(s.name, 14f, true))
            left.addView(tv(fmtDate(s.date) + if (s.note.isNotBlank()) "  •  " + s.note else "", 12f, false, Pal.muted))
            row.addView(left, lp(0, WRAP, 1f))
            row.addView(tv("+${s.qty}", 15f, true, Pal.good).margin(r = 8))
            row.addView(btn("Batal") {
                confirm("Batalkan barang masuk ini? Stok akan dikurangi ${s.qty}.", "Batalkan") {
                    db.undoStockIn(s.id)
                    show(2)
                }
            }.apply { minHeight = dp(36); minimumHeight = dp(36); textSize = 12f })
            col.addView(row.margin(b = 8))
        }
        return sv
    }

    // ---------- Riwayat nota ----------

    private fun historyView(): View {
        val (sv, col) = page("Nota")
        col.addView(btn("+  Nota baru", primary = true) {
            startActivity(Intent(this, NewReceiptActivity::class.java))
        }.margin(b = 10))
        val search = edit("Cari nomor nota, nama, atau no HP")
        col.addView(search.margin(b = 10))
        val list = vbox()
        col.addView(list)

        fun fill(q: String) {
            list.removeAllViews()
            val rs = db.receipts(q)
            if (rs.isEmpty()) list.addView(tv("Belum ada nota.", 14f, false, Pal.muted))
            var lastDay = ""
            for (r in rs) {
                val k = dayKey(r.date)
                if (k != lastDay) {
                    lastDay = k
                    val dayTotal = rs.filter { dayKey(it.date) == k }.sumOf { it.total }
                    val h = hbox()
                    h.addView(tv(fmtDay(r.date), 13f, true, Pal.muted), lp(0, WRAP, 1f))
                    h.addView(tv(rp(dayTotal), 13f, true, Pal.muted))
                    list.addView(h.margin(t = 10, b = 6))
                }
                list.addView(receiptRow(r))
            }
        }
        fill("")
        search.onTextChange { fill(it) }
        return sv
    }

    // ---------- Laporan penjualan ----------

    private fun monthBounds(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { clear(); set(year, month, 1, 0, 0, 0) }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return Pair(start, cal.timeInMillis)
    }

    private fun reportView(): View {
        val (sv, col) = page("Laporan Penjualan")
        val (start, end) = monthBounds(reportYear, reportMonth)
        val rows = db.receiptsBetween(start, end)
        val summary = db.sales(start, end)
        val monthLabel = fmtMonth(start)

        val nav = hbox()
        nav.addView(btn("‹") {
            reportMonth--
            if (reportMonth < 0) {
                reportMonth = 11
                reportYear--
            }
            show(4)
        })
        nav.addView(tv(monthLabel, 16f, true).apply { gravity = Gravity.CENTER }, lp(0, WRAP, 1f))
        nav.addView(btn("›") {
            reportMonth++
            if (reportMonth > 11) {
                reportMonth = 0
                reportYear++
            }
            show(4)
        })
        col.addView(nav.margin(b = 12))

        col.addView(section("Daftar nota"))
        val table = card()
        val head = hbox()
        head.addView(tv("Nomor Nota", 12f, true, Pal.muted), lp(0, WRAP, 1.3f))
        head.addView(tv("Tanggal", 12f, true, Pal.muted), lp(0, WRAP, 1f))
        head.addView(tv("Nama Pembeli", 12f, true, Pal.muted), lp(0, WRAP, 1.4f))
        table.addView(head.margin(b = 6))
        table.addView(View(this).apply { setBackgroundColor(Pal.line) }, lp(MATCH, dp(1)).apply { bottomMargin = dp(6) })

        if (rows.isEmpty()) {
            table.addView(tv("Belum ada nota pada bulan ini.", 14f, false, Pal.muted).margin(t = 4, b = 4))
        } else {
            for (r in rows) {
                val row = hbox()
                row.addView(tv(r.no, 13f, true), lp(0, WRAP, 1.3f))
                row.addView(tv(fmtDateShort(r.date), 13f), lp(0, WRAP, 1f))
                row.addView(tv(r.buyerName.ifBlank { "-" }, 13f), lp(0, WRAP, 1.4f))
                table.addView(row.margin(t = 5, b = 5))
            }
        }
        col.addView(table)

        val sum = card().margin(t = 12)
        val r1 = hbox()
        r1.addView(tv("Jumlah Transaksi", 14f, false, Pal.muted), lp(0, WRAP, 1f))
        r1.addView(tv("${summary.second} nota", 15f, true))
        sum.addView(r1.margin(b = 6))
        val r2 = hbox()
        r2.addView(tv("Total Penjualan", 14f, false, Pal.muted), lp(0, WRAP, 1f))
        r2.addView(tv(rp(summary.first), 16f, true, Pal.accent))
        sum.addView(r2)
        col.addView(sum)

        val exp = hbox()
        exp.addView(btn("Unduh XLS") { exportReport(true) }, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        exp.addView(btn("Unduh PDF") { exportReport(false) }, lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        col.addView(exp.margin(t = 14))
        col.addView(tv("Laporan Penjualan $monthLabel", 12f, false, Pal.muted).apply { gravity = Gravity.CENTER }.margin(t = 8))
        return sv
    }

    private fun exportReport(xls: Boolean) {
        val (start, end) = monthBounds(reportYear, reportMonth)
        val rows = db.receiptsBetween(start, end)
        if (rows.isEmpty()) {
            toast("Tidak ada transaksi pada bulan ini")
            return
        }
        val summary = db.sales(start, end)
        val title = "Laporan Penjualan ${fmtMonth(start)}"
        val base = "Laporan-Penjualan-" + fmtMonth(start).replace(" ", "-")
        toast("Menyiapkan laporan...")
        Thread {
            try {
                val bytes = if (xls) Export.xls(title, rows, summary.second, summary.first)
                else Export.pdf(title, rows, summary.second, summary.first)
                runOnUiThread {
                    pendingExport = bytes
                    val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType(if (xls) "application/vnd.ms-excel" else "application/pdf")
                        .putExtra(Intent.EXTRA_TITLE, base + if (xls) ".xls" else ".pdf")
                    startActivityForResult(i, REQ_EXPORT)
                }
            } catch (e: Exception) {
                runOnUiThread { toast("Gagal membuat laporan: ${e.message ?: "kesalahan"}") }
            }
        }.start()
    }

    // ---------- Pengaturan ----------

    private fun settingsView(): View {
        val (sv, col) = page("Pengaturan")

        col.addView(section("Header nota"))
        val logoImg = ImageView(this).apply { adjustViewBounds = true; maxHeight = dp(90) }
        val lf = prefs.logoFile
        if (lf.exists()) {
            logoImg.setImageBitmap(BitmapFactory.decodeFile(lf.absolutePath))
            col.addView(logoImg.margin(b = 8))
        }
        val logoRow = hbox()
        logoRow.addView(btn(if (lf.exists()) "Ganti logo" else "Pilih logo toko") { pickLogo() }, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        if (lf.exists()) {
            logoRow.addView(btn("Hapus logo", danger = true) {
                lf.delete()
                show(5)
            }, lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        }
        col.addView(logoRow.margin(b = 8))

        val shop = edit("Nama toko", prefs.shop)
        val addr = edit("Alamat toko", prefs.address, multiline = true)
        val phone = edit("No HP / telepon toko", prefs.phone, phone = true)
        shop.onTextChange { prefs.shop = it }
        addr.onTextChange { prefs.address = it }
        phone.onTextChange { prefs.phone = it }
        col.addView(shop.margin(b = 8))
        col.addView(addr.margin(b = 8))
        col.addView(phone.margin(b = 8))

        col.addView(section("Footer nota"))
        val footer = edit("Tulisan di bagian bawah nota", prefs.footer, multiline = true)
        footer.onTextChange { prefs.footer = it }
        col.addView(footer)

        col.addView(section("Printer Bluetooth"))
        val pn = if (prefs.printerMac.isBlank()) "Belum dipilih" else prefs.printerName
        col.addView(tv("Printer: $pn", 14f).margin(b = 8))
        val pr = hbox()
        pr.addView(btn("Pilih printer") { choosePrinter { show(5) } }, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        pr.addView(btn("Cetak percobaan") { printTest() }, lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        col.addView(pr.margin(b = 8))
        col.addView(tv("Pasangkan printer dulu lewat Pengaturan Bluetooth HP, lalu pilih di sini.", 12f, false, Pal.muted).margin(b = 8))

        col.addView(tv("Lebar kertas", 12f, false, Pal.muted).margin(b = 4))
        val rg = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val r58 = RadioButton(this).apply { typeface = Fonts.body(this@MainActivity); text = "58 mm"; id = View.generateViewId(); isChecked = prefs.cols != 48 }
        val r80 = RadioButton(this).apply { typeface = Fonts.body(this@MainActivity); text = "80 mm"; id = View.generateViewId(); isChecked = prefs.cols == 48 }
        rg.addView(r58)
        rg.addView(r80)
        rg.setOnCheckedChangeListener { _, checked -> prefs.cols = if (checked == r80.id) 48 else 32 }
        col.addView(rg)

        col.addView(section("Cadangan data"))
        col.addView(tv("Simpan cadangan secara berkala supaya data tidak hilang jika HP rusak atau aplikasi terhapus.", 12f, false, Pal.muted).margin(b = 8))
        val bk = hbox()
        bk.addView(btn("Cadangkan") { backup() }, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        bk.addView(btn("Pulihkan", danger = true) {
            confirm("Pulihkan dari file cadangan? Semua data saat ini akan diganti.", "Pilih file") { restore() }
        }, lp(0, WRAP, 1f).apply { leftMargin = dp(6) })
        col.addView(bk)

        // ---- Dukung aplikasi (traktir kopi) ----
        col.addView(section("Dukung aplikasi"))
        val cup = card()
        val cupRow = hbox()
        cupRow.addView(
            ImageView(this).apply {
                setImageResource(R.drawable.ic_cup)
                contentDescription = "Traktir kopi"
            },
            lp(dp(56), dp(56)).apply { rightMargin = dp(12) }
        )
        cupRow.addView(
            tv("Sob... ada kafein di balik baris kode ini! Jangan lupa traktir kopi agar aplikasi tetap hidup dan berkembang.", 14f, true),
            lp(0, WRAP, 1f)
        )
        cup.addView(cupRow.margin(b = 8))
        cup.addView(tv("Ketuk cangkir untuk menampilkan QR", 12f, false, Pal.accent))
        cup.background = RippleDrawable(
            ColorStateList.valueOf(Color.argb(40, 15, 107, 99)),
            roundBg(Pal.surface, Pal.line),
            roundBg(Color.WHITE)
        )
        cup.setOnClickListener { showQr() }
        col.addView(cup)

        // ---- Bantuan ----
        col.addView(section("Bantuan"))
        val wa = hbox().apply {
            background = roundBg(Pal.surface, Pal.line)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { openWhatsApp() }
        }
        wa.addView(ImageView(this).apply { setImageResource(R.drawable.ic_wa) }, lp(dp(40), dp(40)).apply { rightMargin = dp(12) })
        val waText = vbox()
        waText.addView(tv("Hubungi via WhatsApp", 15f, true))
        waText.addView(tv("+62817301113", 13f, false, Pal.muted))
        wa.addView(waText, lp(0, WRAP, 1f))
        col.addView(wa)

        if (BuildConfig.ENABLE_GITHUB_UPDATER) {
            col.addView(btn("Periksa pembaruan") { checkUpdateManually() }.margin(t = 10))
        }

        val ver = Updater.installedVersion(this)
        col.addView(tv("Nota Sederhana  •  Versi $ver", 12f, false, Pal.muted).apply { gravity = Gravity.CENTER }.margin(t = 18))
        return sv
    }

    private fun showQr() {
        val qrId = resources.getIdentifier("qr_traktir", "drawable", packageName)
        if (qrId == 0) {
            toast("QR belum dipasang")
            return
        }
        val box = vbox().apply { setPadding(dp(16), dp(8), dp(16), dp(4)) }
        box.addView(
            ImageView(this).apply {
                setImageResource(qrId)
                adjustViewBounds = true
                setBackgroundColor(Color.WHITE)
                setPadding(dp(8), dp(8), dp(8), dp(8))
            },
            lp(MATCH, WRAP)
        )
        box.addView(
            tv("Scan dengan aplikasi bank atau e-wallet apa pun (QRIS). Terima kasih sudah mendukung!", 12f, false, Pal.muted)
                .apply { gravity = Gravity.CENTER }.margin(t = 8)
        )
        val sv = ScrollView(this).apply { addView(box) }
        AlertDialog.Builder(this).setTitle("Traktir kopi").setView(sv).setPositiveButton("Tutup", null).showStyled()
    }

    private fun openUrl(url: String, failMsg: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            toast(failMsg)
        }
    }

    private fun openWhatsApp() = openUrl("https://wa.me/62817301113", "WhatsApp tidak ditemukan")

    // ---------- Pembaruan ----------

    private var latestApkUrl: String? = null

    private fun autoCheckUpdate() {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheck < 12L * 3600 * 1000) return
        prefs.lastUpdateCheck = now
        Updater.check { latest, apkUrl, _ ->
            if (latest != null && !isFinishing && !isDestroyed &&
                Updater.isNewer(latest, Updater.installedVersion(this))
            ) {
                latestApkUrl = apkUrl
                showUpdateDialog(latest)
            }
        }
    }

    private fun checkUpdateManually() {
        toast("Memeriksa pembaruan...")
        Updater.check { latest, apkUrl, err ->
            if (isFinishing || isDestroyed) return@check
            when {
                latest == null -> toast(err ?: "Gagal memeriksa pembaruan")
                Updater.isNewer(latest, Updater.installedVersion(this)) -> {
                    latestApkUrl = apkUrl
                    showUpdateDialog(latest)
                }
                else -> toast("Aplikasi sudah versi terbaru")
            }
        }
    }

    private fun showUpdateDialog(latest: String) {
        AlertDialog.Builder(this)
            .setTitle("Pembaruan tersedia")
            .setMessage(
                "Versi ${latest.removePrefix("v")} sudah tersedia (terpasang: ${Updater.installedVersion(this)}). " +
                    "Unduh sekarang? Setelah selesai diunduh, buka file-nya untuk memasang. Data Anda tetap aman."
            )
            .setPositiveButton("Unduh") { _, _ ->
                val url = latestApkUrl ?: "https://github.com/aksarapenuhmakna-sudo/nota-sederhana/releases/latest"
                openUrl(url, "Tidak bisa membuka browser")
            }
            .setNegativeButton("Nanti", null)
            .showStyled()
    }

    private fun printTest() {
        val sample = Receipt(
            0, "NT-TEST-001", System.currentTimeMillis(), "Pembeli Contoh", "Jl. Contoh No. 1", "081234567890",
            30000, 50000, listOf(Item(0, "Barang contoh", 15000, 2))
        )
        printReceipt(sample)
    }

    // ---------- Logo & cadangan ----------

    private fun pickLogo() {
        val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(i, REQ_LOGO)
    }

    private fun backup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_TITLE, "nota-cadangan.db")
        startActivityForResult(i, REQ_BACKUP)
    }

    private fun restore() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        startActivityForResult(i, REQ_RESTORE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri: Uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        try {
            when (requestCode) {
                REQ_LOGO -> saveLogo(uri)
                REQ_BACKUP -> {
                    Db.reset()
                    contentResolver.openOutputStream(uri)?.use { out ->
                        getDatabasePath(Db.NAME).inputStream().use { it.copyTo(out) }
                    }
                    toast("Cadangan tersimpan")
                }
                REQ_RESTORE -> restoreFrom(uri)
                REQ_EXPORT -> {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(pendingExport ?: ByteArray(0))
                    }
                    pendingExport = null
                    toast("Laporan tersimpan")
                }
            }
        } catch (e: Exception) {
            toast("Gagal: " + (e.message ?: "terjadi kesalahan"))
        }
    }

    private fun saveLogo(uri: Uri) {
        val src = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        if (src == null) {
            toast("Gambar tidak bisa dibaca")
            return
        }
        val maxW = 384
        val w = minOf(maxW, src.width)
        val h = maxOf(1, src.height * w / src.width)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(scaled, 0f, 0f, null)
        FileOutputStream(prefs.logoFile).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        toast("Logo disimpan")
        show(5)
    }

    private fun restoreFrom(uri: Uri) {
        val tmp = File(cacheDir, "restore.db")
        contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(tmp).use { input.copyTo(it) } }
        // pastikan file valid
        val check = SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        var ok = false
        check.rawQuery("SELECT name FROM sqlite_master WHERE name IN ('products','receipts','receipt_items','stock_in')", null)
            .use { ok = it.count == 4 }
        check.close()
        if (!ok) {
            tmp.delete()
            toast("File bukan cadangan Nota Sederhana")
            return
        }
        Db.reset()
        val target = getDatabasePath(Db.NAME)
        File(target.path + "-wal").delete()
        File(target.path + "-shm").delete()
        File(target.path + "-journal").delete()
        tmp.copyTo(target, overwrite = true)
        tmp.delete()
        toast("Data dipulihkan")
        recreate()
    }
}
