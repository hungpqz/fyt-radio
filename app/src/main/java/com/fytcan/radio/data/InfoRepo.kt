package com.fytcan.radio.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.util.Log
import com.fytcan.radio.core.Market
import com.fytcan.radio.core.Weather
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Thời tiết, giá vàng SJC, tỷ giá USD cho màn tối. Cập nhật mỗi 20 phút khi app đang mở. */
object InfoRepo {
    private const val TAG = "RadioViet"
    private const val EVERY_MS = 20 * 60_000L

    data class Info(
        val weather: Weather.Now? = null,
        val place: String = "",
        val gold: Market.Gold? = null,
        val usd: Long? = null,
        val updated: Long = 0,
    )

    private val _info = MutableStateFlow(Info())
    val info: StateFlow<Info> = _info
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null

    /** Bắt đầu cập nhật định kỳ (gọi khi app hiện lên). */
    fun start(ctx: Context) {
        if (loop?.isActive == true) return
        val app = ctx.applicationContext
        loop = scope.launch {
            while (isActive) {
                refresh(app)
                delay(EVERY_MS)
            }
        }
    }

    fun stop() { loop?.cancel(); loop = null }

    /** Cập nhật ngay (vd. vừa đổi thành phố). */
    fun refreshNow(ctx: Context) { scope.launch { refresh(ctx.applicationContext) } }

    private suspend fun refresh(c: Context) = coroutineScope {
        val s = Store.settings.value
        val w = safe { if (s.showWeather) weather(c, s.cityId) else null }
        val g = safe { if (s.showGold) gold() else null }
        val u = safe { if (s.showUsd) usd() else null }
        val (wn, place) = w.await() ?: (null to "")
        val old = _info.value
        _info.value = Info(
            weather = wn ?: old.weather.takeIf { s.showWeather },
            place = place.ifEmpty { old.place },
            gold = g.await() ?: old.gold.takeIf { s.showGold },
            usd = u.await() ?: old.usd.takeIf { s.showUsd },
            updated = System.currentTimeMillis(),
        )
    }

    private fun <T> CoroutineScope.safe(block: suspend () -> T): Deferred<T?> = async(Dispatchers.IO) {
        runCatching { block() }.onFailure { Log.w(TAG, "Tải thông tin lỗi", it) }.getOrNull()
    }

    private fun weather(c: Context, cityId: String): Pair<Weather.Now?, String> {
        val loc = if (cityId == "gps") lastLocation(c) else null
        val city = Weather.CITIES.firstOrNull { it.id == cityId } ?: Weather.CITIES.first()
        val (lat, lon, name) = if (loc != null) Triple(loc.first, loc.second, "Vị trí hiện tại") else Triple(city.lat, city.lon, city.name)
        return Weather.parse(Net.text(Weather.url(lat, lon))) to name
    }

    @SuppressLint("MissingPermission")
    private fun lastLocation(c: Context): Pair<Double, Double>? {
        val ok = c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!ok) return null
        val lm = c.getSystemService(LocationManager::class.java) ?: return null
        val best = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        return best.latitude to best.longitude
    }

    /** Giá vàng: trang SJC trước (cần cookie của trang chủ), lỗi thì vnappmob. */
    private fun gold(): Market.Gold? {
        runCatching {
            val cookie = Net.cookies("https://sjc.com.vn/")
            val body = Net.post(Market.SJC_URL, Market.SJC_BODY, mapOf(
                "Referer" to "https://sjc.com.vn/", "Origin" to "https://sjc.com.vn",
                "X-Requested-With" to "XMLHttpRequest", "Accept" to "application/json",
            ) + (if (cookie.isNotEmpty()) mapOf("Cookie" to cookie) else emptyMap()))
            Market.parseSjc(body)?.let { return it }
        }.onFailure { Log.w(TAG, "SJC lỗi, thử vnappmob", it) }
        val key = Market.parseVnappmobKey(Net.text(Market.VNAPPMOB_KEY_URL)) ?: return null
        return Market.parseVnappmob(Net.text(Market.VNAPPMOB_SJC_URL, mapOf("Authorization" to "Bearer $key", "Accept" to "application/json")))
    }

    private fun usd(): Long? = Market.parseVcbUsd(Net.text(Market.VCB_URL))
}
