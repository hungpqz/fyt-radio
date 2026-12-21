package com.fytcan.radio.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

/** Thời tiết từ Open-Meteo (miễn phí, không cần khóa). */
object Weather {
    @Serializable
    data class City(val id: String, val name: String, val lat: Double, val lon: Double)

    /** Thành phố chọn sẵn (Cài đặt → Thời tiết). "gps" = vị trí máy. */
    val CITIES = listOf(
        City("hcm", "TP.HCM", 10.776, 106.701),
        City("hn", "Hà Nội", 21.028, 105.854),
        City("dn", "Đà Nẵng", 16.054, 108.202),
        City("hp", "Hải Phòng", 20.845, 106.688),
        City("ct", "Cần Thơ", 10.045, 105.747),
        City("hue", "Huế", 16.463, 107.590),
        City("nt", "Nha Trang", 12.238, 109.197),
        City("dl", "Đà Lạt", 11.940, 108.458),
        City("vt", "Vũng Tàu", 10.346, 107.084),
        City("bh", "Biên Hòa", 10.957, 106.843),
        City("qn", "Hạ Long", 20.951, 107.080),
        City("vinh", "Vinh", 18.679, 105.682),
    )

    data class Now(
        val tempC: Int,
        val code: Int,
        val isDay: Boolean,
        val maxC: Int?,
        val minC: Int?,
        val rainPct: Int?,
    ) {
        val icon: String get() = icon(code, isDay)
        val label: String get() = label(code)
    }

    fun url(lat: Double, lon: Double): String =
        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,is_day" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&forecast_days=1&timezone=auto"

    private val JSON = Json { ignoreUnknownKeys = true }

    fun parse(body: String): Now? = runCatching {
        val o = JSON.parseToJsonElement(body).jsonObject
        val cur = o["current"]!!.jsonObject
        val daily = o["daily"] as? JsonObject
        fun first(key: String): Double? = daily?.get(key)?.jsonArray?.firstOrNull()?.jsonPrimitive?.doubleOrNull
        Now(
            tempC = cur["temperature_2m"]!!.jsonPrimitive.doubleOrNull!!.roundToInt(),
            code = cur["weather_code"]!!.jsonPrimitive.intOrNull ?: 0,
            isDay = (cur["is_day"]?.jsonPrimitive?.intOrNull ?: 1) == 1,
            maxC = first("temperature_2m_max")?.roundToInt(),
            minC = first("temperature_2m_min")?.roundToInt(),
            rainPct = first("precipitation_probability_max")?.roundToInt(),
        )
    }.getOrNull()

    /** Mã thời tiết WMO → biểu tượng. */
    fun icon(code: Int, day: Boolean = true): String = when (code) {
        0 -> if (day) "☀️" else "🌙"
        1, 2 -> if (day) "🌤️" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57 -> "🌦️"
        61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    fun label(code: Int): String = when (code) {
        0 -> "Trời quang"
        1 -> "Ít mây"
        2 -> "Có mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 56, 57 -> "Mưa phùn"
        61, 80 -> "Mưa nhẹ"
        63, 81 -> "Mưa vừa"
        65, 82 -> "Mưa to"
        66, 67 -> "Mưa lạnh"
        71, 73, 75, 77, 85, 86 -> "Tuyết"
        95 -> "Dông"
        96, 99 -> "Dông, mưa đá"
        else -> "—"
    }
}
