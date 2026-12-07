package com.notasederhana.app

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File

/** Penyedia berkas gambar nota (folder cache/nota) agar bisa dibagikan ke WhatsApp. */
class NotaProvider : ContentProvider() {
    companion object {
        fun authority(pkg: String) = "$pkg.notaimage"
        fun uriFor(pkg: String, f: File): Uri = Uri.parse("content://${authority(pkg)}/${f.name}")
    }

    override fun onCreate() = true

    private fun fileOf(uri: Uri): File {
        val name = File(uri.lastPathSegment ?: "").name
        return File(File(context!!.cacheDir, "nota"), name)
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(fileOf(uri), ParcelFileDescriptor.MODE_READ_ONLY)

    override fun getType(uri: Uri) = "image/png"

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor {
        val f = fileOf(uri)
        val c = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
        c.addRow(arrayOf(f.name, f.length()))
        return c
    }

    override fun insert(uri: Uri, v: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
