package com.fytcan.radio.data

import android.content.Context
import android.content.SharedPreferences
import com.fytcan.radio.core.Library
import com.fytcan.radio.core.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Lưu dữ liệu người dùng (yêu thích, gần đây, kênh tự thêm) và link đã tra được của từng kênh. */
object Store {
    private lateinit var sp: SharedPreferences
    private val _lib = MutableStateFlow(Library())
    val library: StateFlow<Library> = _lib

    fun init(c: Context) {
        if (::sp.isInitialized) return
        sp = c.applicationContext.getSharedPreferences("radio", Context.MODE_PRIVATE)
        _lib.value = Library.decode(sp.getString(K_LIB, null))
    }

    fun update(f: (Library) -> Library) {
        val n = f(_lib.value)
        if (n == _lib.value) return
        _lib.value = n
        sp.edit().putString(K_LIB, n.encode()).apply()
    }

    fun cachedUrl(s: Station): String? = sp.getString("url_" + s.id, null)
    fun cacheUrl(s: Station, url: String?) {
        sp.edit().apply { if (url == null) remove("url_" + s.id) else putString("url_" + s.id, url) }.apply()
    }

    fun clearUrlCache() {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith("url_") }.forEach { e.remove(it) }
        e.apply()
    }

    private const val K_LIB = "library"
}
