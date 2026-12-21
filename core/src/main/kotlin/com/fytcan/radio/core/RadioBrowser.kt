package com.fytcan.radio.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.URLEncoder

/**
 * Radio Browser (radio-browser.info): thư mục radio cộng đồng, miễn phí, không cần khóa.
 * Dùng để tìm kênh mới và tra link cho kênh chưa có link cố định.
 */
object RadioBrowser {
    const val BASE = "https://all.api.radio-browser.info/json/stations/search"

    @Serializable
    data class Item(
        val stationuuid: String = "",
        val name: String = "",
        val url: String = "",
        @SerialName("url_resolved") val urlResolved: String = "",
        val country: String = "",
        val countrycode: String = "",
        val state: String = "",
        val tags: String = "",
        val codec: String = "",
        val bitrate: Int = 0,
        val lastcheckok: Int = 1,
        val clickcount: Int = 0,
    ) {
        val playUrl: String get() = urlResolved.ifBlank { url }
    }

    private val JSON = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    /** Địa chỉ tìm kênh: [vnOnly] = chỉ kênh Việt Nam; chữ trống = kênh nhiều người nghe nhất. */
    fun searchUrl(query: String, vnOnly: Boolean, limit: Int = 60): String {
        val p = mutableListOf("hidebroken=true", "order=clickcount", "reverse=true", "limit=$limit")
        if (query.isNotBlank()) p += "name=" + URLEncoder.encode(query.trim(), "UTF-8")
        if (vnOnly) p += "countrycode=VN"
        return BASE + "?" + p.joinToString("&")
    }

    fun parse(json: String): List<Item> =
        runCatching { JSON.decodeFromString(ListSerializer(Item.serializer()), json) }.getOrDefault(emptyList())
            .filter { it.lastcheckok == 1 && it.playUrl.startsWith("http") && it.name.isNotBlank() }

    /** Link tốt nhất cho một kênh có sẵn: kết quả đầu (đã xếp theo lượt nghe) còn sống. */
    fun bestUrl(json: String): String? = parse(json).firstOrNull()?.playUrl

    /** Đổi kết quả tìm được thành kênh (có thể thêm vào Yêu thích). */
    fun toStation(it: Item): Station {
        val name = it.name.trim().replace(Regex("\\s+"), " ")
        val t = Vn.fold(it.tags + " " + name)
        val genre = when {
            Regex("\\b(traffic|giao thong)\\b").containsMatchIn(t) -> Genre.TRAFFIC
            Regex("\\b(news|talk|thoi su|tin tuc)\\b").containsMatchIn(t) -> Genre.NEWS
            Regex("\\b(music|pop|rock|jazz|hits|nhac|ballad|bolero|edm|lofi|classical)\\b").containsMatchIn(t) -> Genre.MUSIC
            Regex("\\b(culture|van hoa)\\b").containsMatchIn(t) -> Genre.CULTURE
            it.countrycode.isNotBlank() && !it.countrycode.equals("VN", true) -> Genre.WORLD
            else -> Genre.OTHER
        }
        val id = "rb:" + it.stationuuid.ifBlank { name }
        val detail = listOfNotNull(
            it.codec.takeIf { c -> c.isNotBlank() }?.uppercase(),
            it.bitrate.takeIf { b -> b > 0 }?.let { b -> "$b kbps" },
        ).joinToString(" · ")
        return Station(
            id = id, name = name, short = Monogram.of(name),
            city = it.state.ifBlank { it.country }, genre = genre, hue = Monogram.hue(id),
            urls = listOf(it.playUrl), search = name, custom = true,
            country = it.countrycode.ifBlank { "?" }, detail = detail,
        )
    }
}
