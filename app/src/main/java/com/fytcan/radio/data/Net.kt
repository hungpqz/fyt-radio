package com.fytcan.radio.data

import java.net.HttpURLConnection
import java.net.URL

/** HTTP GET đơn giản (gọi trên luồng nền). Tự theo chuyển hướng, tối đa 5 lần. */
object Net {
    fun open(url: String, readTimeout: Int = 15_000): HttpURLConnection {
        var u = url
        repeat(5) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                this.readTimeout = readTimeout
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "RadioViet/1.0 (Android)")
            }
            val code = c.responseCode
            if (code in 300..399) {
                u = c.getHeaderField("Location")?.let { URL(URL(u), it).toString() } ?: error("Chuyển hướng không có địa chỉ")
                c.disconnect()
            } else {
                check(code == 200) { "HTTP $code" }
                return c
            }
        }
        error("Chuyển hướng quá nhiều")
    }

    fun text(url: String): String = open(url).inputStream.bufferedReader().use { it.readText() }
}
