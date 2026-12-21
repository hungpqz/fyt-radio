package com.fytcan.radio.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Cài đặt của app (màn tối, thời tiết, tin tức). Lưu dạng JSON. */
@Serializable
data class AppSettings(
    /** Tự vào màn tối sau ngần này phút không chạm (0 = tắt). */
    val ambientMinutes: Int = 0,
    val showWeather: Boolean = true,
    val showGold: Boolean = true,
    val showUsd: Boolean = true,
    val showLunar: Boolean = true,
    /** Thành phố thời tiết: mã trong [Weather.CITIES], "gps" = vị trí máy. */
    val cityId: String = "hcm",
    val newsSources: List<News.Source> = listOf(News.Source.VNEXPRESS, News.Source.TUOITRE, News.Source.THANHNIEN),
    val newsTopic: News.Topic = News.Topic.LATEST,
    val newsCount: Int = 8,
    /** Tốc độ đọc (1.0 = bình thường). */
    val speechRate: Float = 1.0f,
) {
    fun encode(): String = JSON.encodeToString(serializer(), this)

    companion object {
        val AMBIENT_CHOICES = listOf(0, 1, 3, 5, 10)
        val COUNT_CHOICES = listOf(5, 8, 12, 15)
        private val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }
        fun decode(s: String?): AppSettings =
            if (s.isNullOrBlank()) AppSettings() else runCatching { JSON.decodeFromString(serializer(), s) }.getOrDefault(AppSettings())
    }
}
