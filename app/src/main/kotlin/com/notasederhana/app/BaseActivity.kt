package com.notasederhana.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

open class BaseActivity : Activity() {

    val prefs: Prefs by lazy { Prefs(this) }
    val db: Db get() = Db.get(this)
    protected open val resizeForIme: Boolean get() = false

    override fun setContentView(view: View?) {
        super.setContentView(view)
        if (view != null && Build.VERSION.SDK_INT >= 35) {
            window.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
            val insetTypes = WindowInsets.Type.systemBars() or
                WindowInsets.Type.displayCutout() or
                if (resizeForIme) WindowInsets.Type.ime() else 0
            view.setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(insetTypes)
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
            view.requestApplyInsets()
        }
    }

    private var pendingBt: (() -> Unit)? = null

    fun needBt(block: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingBt = block
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 77)
        } else {
            block()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 77) {
            val b = pendingBt
            pendingBt = null
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) b?.invoke()
            else toast("Izin Bluetooth diperlukan untuk mencetak")
        }
    }

    fun choosePrinter(onChosen: () -> Unit = {}) {
        needBt {
            val list = BtPrinter.bonded(this)
            if (list.isEmpty()) {
                AlertDialog.Builder(this)
                    .setMessage("Belum ada printer yang dipasangkan. Nyalakan printer, lalu pasangkan (pairing) dulu lewat Pengaturan Bluetooth HP.")
                    .setPositiveButton("Mengerti", null)
                    .showStyled()
            } else {
                val names = list.map { (it.name ?: "Tanpa nama") + "\n" + it.address }
                AlertDialog.Builder(this)
                    .setTitle("Pilih printer")
                    .setAdapter(StyledAdapter(this, names)) { _, i ->
                        prefs.printerMac = list[i].address
                        prefs.printerName = list[i].name ?: list[i].address
                        toast("Printer: " + prefs.printerName)
                        onChosen()
                    }
                    .setNegativeButton("Batal", null)
                    .showStyled()
            }
        }
    }

    fun printBytes(data: ByteArray) {
        if (prefs.printerMac.isBlank()) {
            choosePrinter { printBytes(data) }
            return
        }
        needBt {
            toast("Mencetak...")
            BtPrinter.send(this, prefs.printerMac, data) { err ->
                if (err == null) toast("Selesai dicetak") else {
                    AlertDialog.Builder(this)
                        .setTitle("Gagal mencetak")
                        .setMessage(err)
                        .setPositiveButton("Tutup", null)
                        .setNeutralButton("Ganti printer") { _, _ -> choosePrinter { printBytes(data) } }
                        .showStyled()
                }
            }
        }
    }

    fun printReceipt(r: Receipt) = printBytes(ReceiptFormat.escpos(r, prefs))
}
