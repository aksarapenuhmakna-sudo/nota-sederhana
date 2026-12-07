package com.notasederhana.app

import android.content.Context
import java.io.File

class Prefs(private val ctx: Context) {
    private val sp = ctx.getSharedPreferences("nota", Context.MODE_PRIVATE)

    var shop: String
        get() = sp.getString("shop", "Toko Saya") ?: ""
        set(v) { sp.edit().putString("shop", v).apply() }
    var address: String
        get() = sp.getString("address", "") ?: ""
        set(v) { sp.edit().putString("address", v).apply() }
    var phone: String
        get() = sp.getString("phone", "") ?: ""
        set(v) { sp.edit().putString("phone", v).apply() }
    var footer: String
        get() = sp.getString("footer", "Terima kasih atas kunjungan Anda") ?: ""
        set(v) { sp.edit().putString("footer", v).apply() }
    var cols: Int
        get() = sp.getInt("cols", 32)
        set(v) { sp.edit().putInt("cols", v).apply() }
    var printerMac: String
        get() = sp.getString("printerMac", "") ?: ""
        set(v) { sp.edit().putString("printerMac", v).apply() }
    var printerName: String
        get() = sp.getString("printerName", "") ?: ""
        set(v) { sp.edit().putString("printerName", v).apply() }

    var lastUpdateCheck: Long
        get() = sp.getLong("lastUpdateCheck", 0L)
        set(v) { sp.edit().putLong("lastUpdateCheck", v).apply() }

    val logoFile: File get() = File(ctx.filesDir, "logo.png")
}
