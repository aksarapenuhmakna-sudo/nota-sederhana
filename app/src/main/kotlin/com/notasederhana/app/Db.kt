package com.notasederhana.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Product(
    val id: Long,
    val code: String,
    val name: String,
    val price: Long,
    val stock: Long,
    val unit: String,
    val track: Boolean
)

data class Item(val productId: Long, val name: String, val price: Long, val qty: Long, val disc: Long = 0L)

data class Receipt(
    val id: Long,
    val no: String,
    val date: Long,
    val buyerName: String,
    val buyerAddress: String,
    val buyerPhone: String,
    val total: Long,
    val paid: Long,
    val items: List<Item>,
    val discount: Long = 0L
)

data class StockIn(val id: Long, val date: Long, val productId: Long, val name: String, val qty: Long, val note: String)

class Db private constructor(ctx: Context) : SQLiteOpenHelper(ctx, NAME, null, 3) {

    init {
        setWriteAheadLoggingEnabled(false)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE products(id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL DEFAULT '', " +
                "name TEXT NOT NULL, price INTEGER NOT NULL DEFAULT 0, stock INTEGER NOT NULL DEFAULT 0, " +
                "unit TEXT NOT NULL DEFAULT 'pcs', track INTEGER NOT NULL DEFAULT 1)"
        )
        db.execSQL(
            "CREATE TABLE receipts(id INTEGER PRIMARY KEY AUTOINCREMENT, no TEXT NOT NULL, date INTEGER NOT NULL, " +
                "buyer_name TEXT NOT NULL DEFAULT '', buyer_address TEXT NOT NULL DEFAULT '', " +
                "buyer_phone TEXT NOT NULL DEFAULT '', total INTEGER NOT NULL, paid INTEGER NOT NULL, " +
                "discount INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE receipt_items(id INTEGER PRIMARY KEY AUTOINCREMENT, receipt_id INTEGER NOT NULL, " +
                "product_id INTEGER NOT NULL, name TEXT NOT NULL, price INTEGER NOT NULL, qty INTEGER NOT NULL, " +
                "disc INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE stock_in(id INTEGER PRIMARY KEY AUTOINCREMENT, date INTEGER NOT NULL, " +
                "product_id INTEGER NOT NULL, name TEXT NOT NULL, qty INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '')"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE receipts ADD COLUMN discount INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE receipt_items ADD COLUMN disc INTEGER NOT NULL DEFAULT 0")
        }
    }

    // ---------- Produk ----------

    private fun readProduct(c: android.database.Cursor) = Product(
        c.getLong(0), c.getString(1), c.getString(2), c.getLong(3), c.getLong(4), c.getString(5), c.getInt(6) == 1
    )

    private val productCols = "id, code, name, price, stock, unit, track"

    fun products(query: String = ""): List<Product> {
        val out = ArrayList<Product>()
        val q = "%" + query.trim() + "%"
        readableDatabase.rawQuery(
            "SELECT $productCols FROM products WHERE name LIKE ? OR code LIKE ? ORDER BY name COLLATE NOCASE",
            arrayOf(q, q)
        ).use { c -> while (c.moveToNext()) out.add(readProduct(c)) }
        return out
    }

    fun product(id: Long): Product? {
        readableDatabase.rawQuery("SELECT $productCols FROM products WHERE id=?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) return readProduct(c) }
        return null
    }

    fun lowStock(limit: Long = 5): List<Product> {
        val out = ArrayList<Product>()
        readableDatabase.rawQuery(
            "SELECT $productCols FROM products WHERE track=1 AND stock<=? ORDER BY stock, name COLLATE NOCASE",
            arrayOf(limit.toString())
        ).use { c -> while (c.moveToNext()) out.add(readProduct(c)) }
        return out
    }

    fun saveProduct(p: Product) {
        val cv = ContentValues()
        cv.put("code", p.code)
        cv.put("name", p.name)
        cv.put("price", p.price)
        cv.put("stock", p.stock)
        cv.put("unit", p.unit)
        cv.put("track", if (p.track) 1 else 0)
        if (p.id == 0L) writableDatabase.insert("products", null, cv)
        else writableDatabase.update("products", cv, "id=?", arrayOf(p.id.toString()))
    }

    fun deleteProduct(id: Long) {
        writableDatabase.delete("products", "id=?", arrayOf(id.toString()))
    }

    // ---------- Nota ----------

    fun createReceipt(
        buyerName: String,
        buyerAddress: String,
        buyerPhone: String,
        items: List<Item>,
        paid: Long
    ): Receipt {
        val d = writableDatabase
        d.beginTransaction()
        try {
            for (i in items) {
                val p = product(i.productId)
                if (p != null && p.track && p.stock < i.qty) {
                    throw IllegalStateException("Stok ${p.name} tinggal ${p.stock}")
                }
            }
            val now = System.currentTimeMillis()
            val prefix = "NT-" + SimpleDateFormat("yyMMdd", Locale.US).format(Date(now)) + "-"
            var seq = 1
            d.rawQuery(
                "SELECT no FROM receipts WHERE no LIKE ? ORDER BY no DESC LIMIT 1",
                arrayOf("$prefix%")
            ).use { c ->
                if (c.moveToFirst()) seq = (c.getString(0).substringAfterLast('-').toIntOrNull() ?: 0) + 1
            }
            val no = prefix + seq.toString().padStart(3, '0')
            var sub = 0L
            var disc = 0L
            val clean = items.map { it.copy(disc = it.disc.coerceIn(0L, it.price * it.qty)) }
            for (i in clean) {
                sub += i.price * i.qty
                disc += i.disc
            }
            val total = sub - disc

            val cv = ContentValues()
            cv.put("no", no)
            cv.put("date", now)
            cv.put("buyer_name", buyerName)
            cv.put("buyer_address", buyerAddress)
            cv.put("buyer_phone", buyerPhone)
            cv.put("total", total)
            cv.put("paid", paid)
            cv.put("discount", disc)
            val rid = d.insert("receipts", null, cv)

            for (i in clean) {
                val iv = ContentValues()
                iv.put("receipt_id", rid)
                iv.put("product_id", i.productId)
                iv.put("name", i.name)
                iv.put("price", i.price)
                iv.put("qty", i.qty)
                iv.put("disc", i.disc)
                d.insert("receipt_items", null, iv)
                d.execSQL(
                    "UPDATE products SET stock=stock-? WHERE id=? AND track=1",
                    arrayOf<Any>(i.qty, i.productId)
                )
            }
            d.setTransactionSuccessful()
            return Receipt(rid, no, now, buyerName, buyerAddress, buyerPhone, total, paid, clean, disc)
        } finally {
            d.endTransaction()
        }
    }

    private fun readReceipt(c: android.database.Cursor, items: List<Item>) = Receipt(
        c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4),
        c.getString(5), c.getLong(6), c.getLong(7), items, c.getLong(8)
    )

    private val receiptCols = "id, no, date, buyer_name, buyer_address, buyer_phone, total, paid, discount"

    fun receipt(id: Long): Receipt? {
        val items = ArrayList<Item>()
        readableDatabase.rawQuery(
            "SELECT product_id, name, price, qty, disc FROM receipt_items WHERE receipt_id=? ORDER BY id",
            arrayOf(id.toString())
        ).use { c -> while (c.moveToNext()) items.add(Item(c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3), c.getLong(4))) }
        readableDatabase.rawQuery("SELECT $receiptCols FROM receipts WHERE id=?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) return readReceipt(c, items) }
        return null
    }

    /** Daftar nota tanpa rincian item (untuk daftar riwayat). */
    fun receipts(query: String = "", limit: Int = 300): List<Receipt> {
        val out = ArrayList<Receipt>()
        val q = "%" + query.trim() + "%"
        readableDatabase.rawQuery(
            "SELECT $receiptCols FROM receipts WHERE no LIKE ? OR buyer_name LIKE ? OR buyer_phone LIKE ? " +
                "ORDER BY date DESC LIMIT $limit",
            arrayOf(q, q, q)
        ).use { c -> while (c.moveToNext()) out.add(readReceipt(c, emptyList())) }
        return out
    }

    /** Daftar nota dalam rentang waktu, urut dari yang paling awal (untuk laporan). */
    fun receiptsBetween(from: Long, to: Long): List<Receipt> {
        val out = ArrayList<Receipt>()
        readableDatabase.rawQuery(
            "SELECT $receiptCols FROM receipts WHERE date>=? AND date<? ORDER BY date ASC",
            arrayOf(from.toString(), to.toString())
        ).use { c -> while (c.moveToNext()) out.add(readReceipt(c, emptyList())) }
        return out
    }

    private fun buyerValues(column: String): List<String> {
        val out = ArrayList<String>()
        readableDatabase.rawQuery(
            "SELECT $column FROM receipts WHERE TRIM($column) <> '' GROUP BY $column ORDER BY MAX(date) DESC LIMIT 200",
            null
        ).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
        return out
    }

    fun buyerNames(): List<String> = buyerValues("buyer_name")
    fun buyerAddresses(): List<String> = buyerValues("buyer_address")
    fun buyerPhones(): List<String> = buyerValues("buyer_phone")

    fun lastBuyer(name: String): Receipt? {
        readableDatabase.rawQuery(
            "SELECT $receiptCols FROM receipts WHERE buyer_name=? ORDER BY date DESC LIMIT 1",
            arrayOf(name)
        ).use { c -> if (c.moveToFirst()) return readReceipt(c, emptyList()) }
        return null
    }

    fun deleteReceipt(id: Long) {
        val r = receipt(id) ?: return
        val d = writableDatabase
        d.beginTransaction()
        try {
            for (i in r.items) {
                d.execSQL("UPDATE products SET stock=stock+? WHERE id=? AND track=1", arrayOf<Any>(i.qty, i.productId))
            }
            d.delete("receipt_items", "receipt_id=?", arrayOf(id.toString()))
            d.delete("receipts", "id=?", arrayOf(id.toString()))
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    /** Total penjualan dan jumlah nota antara dua waktu (ms). */
    fun sales(from: Long, to: Long): Pair<Long, Int> {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(total),0), COUNT(*) FROM receipts WHERE date>=? AND date<?",
            arrayOf(from.toString(), to.toString())
        ).use { c -> if (c.moveToFirst()) return Pair(c.getLong(0), c.getInt(1)) }
        return Pair(0L, 0)
    }

    // ---------- Barang masuk ----------

    fun addStockIn(productId: Long, qty: Long, note: String) {
        val p = product(productId) ?: return
        val d = writableDatabase
        d.beginTransaction()
        try {
            val cv = ContentValues()
            cv.put("date", System.currentTimeMillis())
            cv.put("product_id", productId)
            cv.put("name", p.name)
            cv.put("qty", qty)
            cv.put("note", note)
            d.insert("stock_in", null, cv)
            d.execSQL("UPDATE products SET stock=stock+? WHERE id=?", arrayOf<Any>(qty, productId))
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    fun stockIns(limit: Int = 50): List<StockIn> {
        val out = ArrayList<StockIn>()
        readableDatabase.rawQuery(
            "SELECT id, date, product_id, name, qty, note FROM stock_in ORDER BY date DESC LIMIT $limit", null
        ).use { c ->
            while (c.moveToNext()) out.add(StockIn(c.getLong(0), c.getLong(1), c.getLong(2), c.getString(3), c.getLong(4), c.getString(5)))
        }
        return out
    }

    fun undoStockIn(id: Long) {
        val d = writableDatabase
        d.beginTransaction()
        try {
            var pid = 0L
            var qty = 0L
            d.rawQuery("SELECT product_id, qty FROM stock_in WHERE id=?", arrayOf(id.toString())).use { c ->
                if (c.moveToFirst()) {
                    pid = c.getLong(0)
                    qty = c.getLong(1)
                }
            }
            if (pid != 0L) {
                d.execSQL("UPDATE products SET stock=stock-? WHERE id=?", arrayOf<Any>(qty, pid))
                d.delete("stock_in", "id=?", arrayOf(id.toString()))
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    companion object {
        const val NAME = "nota.db"

        @Volatile
        private var inst: Db? = null

        fun get(ctx: Context): Db =
            inst ?: synchronized(this) {
                inst ?: Db(ctx.applicationContext).also { inst = it }
            }

        fun reset() {
            synchronized(this) {
                inst?.close()
                inst = null
            }
        }
    }
}
