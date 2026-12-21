package com.fytcan.radio.data

import java.net.HttpURLConnection
import java.net.URL

/** HTTP đơn giản (gọi trên luồng nền). Tự theo chuyển hướng, tối đa 5 lần. */
object Net {
    const val UA = "Mozilla/5.0 (Linux; Android 10; Car) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36 RadioViet/1.0"

    fun open(
        url: String,
        readTimeout: Int = 15_000,
        method: String = "GET",
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): HttpURLConnection {
        var u = url
        repeat(5) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                this.readTimeout = readTimeout
                instanceFollowRedirects = false
                requestMethod = method
                setRequestProperty("User-Agent", UA)
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    outputStream.use { it.write(body.toByteArray()) }
                }
            }
            val code = c.responseCode
            if (code in 300..399 && body == null) {
                u = c.getHeaderField("Location")?.let { URL(URL(u), it).toString() } ?: error("Chuyển hướng không có địa chỉ")
                c.disconnect()
            } else {
                check(code == 200) { "HTTP $code" }
                return c
            }
        }
        error("Chuyển hướng quá nhiều")
    }

    fun text(url: String, headers: Map<String, String> = emptyMap()): String =
        open(url, headers = headers).inputStream.bufferedReader().use { it.readText() }

    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String =
        open(url, method = "POST", body = body, headers = headers).inputStream.bufferedReader().use { it.readText() }

    /** Cookie trả về của một trang (để gọi dịch vụ cần phiên, vd. SJC). */
    fun cookies(url: String): String = runCatching {
        val c = open(url, headers = mapOf("Accept" to "text/html"))
        val list = c.headerFields.entries.filter { it.key.equals("Set-Cookie", true) }.flatMap { it.value }
        c.inputStream.close()
        list.joinToString("; ") { it.substringBefore(';') }
    }.getOrDefault("")
}
