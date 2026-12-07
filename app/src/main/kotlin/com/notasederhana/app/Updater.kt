package com.notasederhana.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pembaruan lewat GitHub Releases.
 * Alur: workflow GitHub membuat rilis (tag vX.Y) berisi NotaSederhana.apk setiap ada push ke main.
 * Aplikasi membaca tag rilis terbaru, membandingkannya dengan versi terpasang, lalu membuka tautan unduhan.
 * Repository harus public agar bisa dibaca tanpa token.
 */
object Updater {
    const val OWNER = "aksarapenuhmakna-sudo"
    const val REPO = "nota-sederhana"
    const val APK_URL = "https://github.com/$OWNER/$REPO/releases/latest/download/NotaSederhana.apk"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"

    fun installedVersion(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    /** Hasil dikirim di thread utama: (tagTerbaru, pesanError). Salah satunya null. */
    fun check(onResult: (String?, String?) -> Unit) {
        Thread {
            var latest: String? = null
            var err: String? = null
            try {
                val c = URL(API).openConnection() as HttpURLConnection
                c.connectTimeout = 8000
                c.readTimeout = 8000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "NotaSederhana")
                val code = c.responseCode
                if (code == 200) {
                    val body = c.inputStream.bufferedReader().use { it.readText() }
                    latest = JSONObject(body).getString("tag_name")
                } else if (code == 404) {
                    err = "Belum ada rilis di GitHub"
                } else {
                    err = "GitHub menjawab kode $code"
                }
                c.disconnect()
            } catch (e: Exception) {
                err = "Tidak bisa terhubung ke internet"
            }
            Handler(Looper.getMainLooper()).post { onResult(latest, err) }
        }.start()
    }

    private fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V").split(".")
            .map { p -> p.filter { it.isDigit() }.toIntOrNull() ?: 0 }

    fun isNewer(latest: String, current: String): Boolean {
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
