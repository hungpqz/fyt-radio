package com.fytcan.radio.core

import kotlinx.serialization.Serializable

/** Thể loại kênh: dùng cho bộ lọc và màu sắc. */
enum class Genre(val label: String) {
    NEWS("Thời sự"),
    TRAFFIC("Giao thông"),
    MUSIC("Âm nhạc"),
    CULTURE("Văn hóa"),
    LOCAL("Địa phương"),
    WORLD("Quốc tế"),
    OTHER("Khác"),
}

/**
 * Một kênh radio.
 * - [urls]: link phát, thử lần lượt (lỗi link này thì sang link sau).
 * - [search]: tên để tra Radio Browser khi hết link (hoặc kênh chưa có link cố định), kết quả được nhớ lại.
 * - [short]: chữ hiện trên ô kênh (VOV1, 99.9…), [hue]: màu chủ đạo 0–360.
 * - [custom]: kênh người dùng tự thêm từ mục Tìm kênh.
 */
@Serializable
data class Station(
    val id: String,
    val name: String,
    val short: String,
    val city: String,
    val genre: Genre,
    val hue: Float,
    val urls: List<String> = emptyList(),
    val search: String? = null,
    val custom: Boolean = false,
    val country: String = "VN",
    val detail: String = "",
) {
    val subtitle: String get() = listOf(genre.label, city).filter { it.isNotBlank() }.joinToString(" · ")
}

object Monogram {
    /** Chữ cho ô kênh: "VOV1 Thời sự" → "VOV1"; "Joy FM" → "JF"; tối đa 5 ký tự. */
    fun of(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "FM"
        val first = words.first()
        val code = first.length <= 5 && (first.any { it.isDigit() } || first.length >= 2 && first.all { !it.isLetter() || it.isUpperCase() })
        if (code) return first.uppercase()
        val freq = words.firstOrNull { w -> w.count { it.isDigit() } >= 2 && w.length <= 5 }
        if (freq != null) return freq
        return words.take(2).map { it.first().uppercaseChar() }.joinToString("")
    }

    /** Màu ổn định theo mã kênh. */
    fun hue(id: String): Float = ((id.hashCode().toLong() and 0x7fffffff) % 360).toFloat()
}
