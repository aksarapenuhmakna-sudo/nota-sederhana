package com.notasederhana.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pembaruan lewat GitHub Releases.
 * Alur: workflow GitHub membuat rilis (tag vX.Y) berisi nota-vX.Y.apk setiap ada push ke main.
 * Aplikasi membaca tag rilis terbaru, membandingkannya dengan versi terpasang, lalu membuka tautan unduhan.
 * Repository harus public agar bisa dibaca tanpa token.
 */
object Updater {
    const val OWNER = "aksarapenuhmakna-sudo"
    const val REPO = "nota-sederhana"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"

    fun installedVersion(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    /** Hasil dikirim di thread utama: (tagTerbaru, apkUrl, pesanError). Salah satunya null. */
    fun check(onResult: (String?, String?, String?) -> Unit) {
        Thread {
            var latest: String? = null
            var apkUrl: String? = null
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
                    val json = JSONObject(body)
                    latest = json.getString("tag_name")
                    // Cari asset APK dengan pattern nota-v*.apk
                    val assets = json.getJSONArray("assets")
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.getString("name")
                        if (name.startsWith("nota-v") && name.endsWith(".apk")) {
                            apkUrl = asset.getString("browser_download_url")
                            break
                        }
                    }
                    if (apkUrl == null) err = "File APK tidak ditemukan di rilis"
                } else if (code == 404) {
                    err = "Belum ada rilis di GitHub"
                } else {
                    err = "GitHub menjawab kode $code"
                }
                c.disconnect()
            } catch (e: Exception) {
                err = "Tidak bisa terhubung ke internet"
            }
            Handler(Looper.getMainLooper()).post { onResult(latest, apkUrl, err) }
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
