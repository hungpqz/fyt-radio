package com.fytcan.radio.core

import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tin tức từ RSS của các báo lớn → bản tin đọc thành tiếng.
 * Không dùng AI: mỗi tin đọc tiêu đề + 1–2 câu tóm tắt có sẵn trong RSS, gộp nhiều báo, bỏ tin trùng.
 */
object News {
    enum class Topic(val label: String) {
        LATEST("Mới nhất"), NEWS("Thời sự"), WORLD("Thế giới"), BUSINESS("Kinh doanh"),
        SPORT("Thể thao"), ENTERTAINMENT("Giải trí"), TECH("Công nghệ"), CARS("Xe"),
    }

    /** Báo và địa chỉ RSS theo chủ đề. */
    enum class Source(val label: String, private val pattern: String, private val slugs: Map<Topic, String>) {
        VNEXPRESS("VnExpress", "https://vnexpress.net/rss/%s.rss", mapOf(
            Topic.LATEST to "tin-moi-nhat", Topic.NEWS to "thoi-su", Topic.WORLD to "the-gioi",
            Topic.BUSINESS to "kinh-doanh", Topic.SPORT to "the-thao", Topic.ENTERTAINMENT to "giai-tri",
            Topic.TECH to "so-hoa", Topic.CARS to "oto-xe-may",
        )),
        TUOITRE("Tuổi Trẻ", "https://tuoitre.vn/%s.rss", mapOf(
            Topic.LATEST to "home", Topic.NEWS to "thoi-su", Topic.WORLD to "the-gioi",
            Topic.BUSINESS to "kinh-doanh", Topic.SPORT to "the-thao", Topic.ENTERTAINMENT to "giai-tri",
            Topic.TECH to "nhip-song-so", Topic.CARS to "xe",
        )),
        THANHNIEN("Thanh Niên", "https://thanhnien.vn/rss/%s.rss", mapOf(
            Topic.LATEST to "home", Topic.NEWS to "thoi-su", Topic.WORLD to "the-gioi",
            Topic.BUSINESS to "kinh-te", Topic.SPORT to "the-thao", Topic.ENTERTAINMENT to "giai-tri",
            Topic.TECH to "cong-nghe", Topic.CARS to "xe",
        )),
        DANTRI("Dân trí", "https://dantri.com.vn/rss/%s.rss", mapOf(
            Topic.LATEST to "home", Topic.NEWS to "xa-hoi", Topic.WORLD to "the-gioi",
            Topic.BUSINESS to "kinh-doanh", Topic.SPORT to "the-thao", Topic.ENTERTAINMENT to "giai-tri",
            Topic.TECH to "cong-nghe", Topic.CARS to "o-to-xe-may",
        ));

        fun url(t: Topic): String = pattern.format(slugs.getValue(t))
    }

    data class Item(val source: Source, val title: String, val summary: String, val link: String, val time: Long?)

    private val ITEM = Regex("<item\\b[^>]*>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private fun tag(name: String) = Regex("<$name\\b[^>]*>(.*?)</$name>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val TITLE = tag("title")
    private val DESC = tag("description")
    private val LINK = tag("link")
    private val DATE = tag("pubDate")

    /** Đọc RSS: tiêu đề, tóm tắt sạch (bỏ HTML, ảnh, ký tự mã hóa), link, thời gian. */
    fun parse(source: Source, xml: String, max: Int = 30): List<Item> =
        ITEM.findAll(xml).take(max).mapNotNull { m ->
            val body = m.groupValues[1]
            val title = clean(TITLE.find(body)?.groupValues?.get(1).orEmpty())
            if (title.isBlank()) return@mapNotNull null
            Item(
                source = source,
                title = title,
                summary = clean(DESC.find(body)?.groupValues?.get(1).orEmpty()),
                link = clean(LINK.find(body)?.groupValues?.get(1).orEmpty()),
                time = DATE.find(body)?.groupValues?.get(1)?.let { time(clean(it)) },
            )
        }.toList()

    fun clean(s: String): String = s
        .replace(Regex("<!\\[CDATA\\[(.*?)]]>", RegexOption.DOT_MATCHES_ALL), "$1")
        .replace(Regex("<[^>]*>"), " ")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
        .replace("&nbsp;", " ").replace("&amp;", "&")
        .replace(Regex("<[^>]*>"), " ")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toIntOrNull()?.let { c -> String(Character.toChars(c)) } ?: "" }
        .replace(Regex("\\s+"), " ")
        .trim()

    private val RFC = DateTimeFormatter.RFC_1123_DATE_TIME
    private val ALT = listOf(
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss 'GMT'X", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss z", Locale.ENGLISH),
    )

    fun time(s: String): Long? {
        val t = s.trim()
        runCatching { return OffsetDateTime.parse(t, RFC).toInstant().toEpochMilli() }
        for (f in ALT) runCatching { return java.time.ZonedDateTime.parse(t, f).toInstant().toEpochMilli() }
        // "2026/12/21 15:30:00" hoặc ISO: coi là giờ Việt Nam.
        runCatching { return OffsetDateTime.parse(t).toInstant().toEpochMilli() }
        runCatching {
            return java.time.LocalDateTime.parse(t.replace('/', '-').replace(' ', 'T')).toInstant(ZoneOffset.ofHours(7)).toEpochMilli()
        }
        return null
    }

    /** Hai tin trùng nhau (cùng sự kiện ở hai báo): tỷ lệ chữ chung của tiêu đề ≥ 60 %. */
    fun similar(a: String, b: String): Boolean {
        val wa = Vn.words(a).filter { it.length > 1 }.toSet()
        val wb = Vn.words(b).filter { it.length > 1 }.toSet()
        if (wa.isEmpty() || wb.isEmpty()) return false
        val common = wa.intersect(wb).size
        return common.toDouble() / minOf(wa.size, wb.size) >= 0.6
    }

    /**
     * Gộp tin nhiều báo: mới nhất trước (tin không rõ giờ xếp theo thứ tự trong RSS, xen kẽ các báo),
     * bỏ tin trùng, lấy tối đa [count] tin.
     */
    fun merge(lists: List<List<Item>>, count: Int): List<Item> {
        val interleaved = buildList {
            val its = lists.map { it.iterator() }
            while (its.any { it.hasNext() }) its.forEach { if (it.hasNext()) add(it.next()) }
        }
        val ordered = interleaved.withIndex()
            .sortedWith(compareByDescending<IndexedValue<Item>> { it.value.time ?: Long.MIN_VALUE }.thenBy { it.index })
            .map { it.value }
        val out = mutableListOf<Item>()
        for (it in ordered) {
            if (out.size >= count) break
            if (out.none { o -> similar(o.title, it.title) }) out += it
        }
        return out
    }

    /** Tóm tắt một tin: 1–2 câu đầu, tối đa [maxChars] ký tự, bỏ phần trùng tiêu đề. */
    fun shortSummary(it: Item, maxChars: Int = 260): String {
        var s = it.summary
        if (s.startsWith(it.title)) s = s.removePrefix(it.title).trim(' ', '.', '-', ':')
        if (s.isBlank()) return ""
        val sentences = Regex("(?<=[.!?…])\\s+").split(s)
        val sb = StringBuilder()
        for (x in sentences) {
            if (sb.isNotEmpty() && sb.length + x.length > maxChars) break
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(x)
            if (sb.length > maxChars * 0.6) break
        }
        return sb.toString().take(maxChars + 60)
    }

    private val ORDINAL = listOf("Tin thứ nhất", "Tin thứ hai", "Tin thứ ba", "Tin thứ tư", "Tin thứ năm",
        "Tin thứ sáu", "Tin thứ bảy", "Tin thứ tám", "Tin thứ chín", "Tin thứ mười")

    /** Lời mở đầu bản tin, vd. "Bản tin Thời sự lúc 16 giờ 20. Có 8 tin." */
    fun intro(topic: Topic, count: Int, hour: Int, minute: Int): String {
        val what = if (topic == Topic.LATEST) "Bản tin mới nhất" else "Bản tin ${topic.label}"
        val time = if (minute == 0) "$hour giờ" else "$hour giờ $minute"
        return "$what lúc $time. Có $count tin."
    }

    /** Câu đọc cho tin thứ [index] (0-based). */
    fun speech(index: Int, it: Item): String {
        val head = ORDINAL.getOrElse(index) { "Tin thứ ${index + 1}" }
        val sum = shortSummary(it)
        return buildString {
            append(head).append(", theo ").append(it.source.label).append(". ")
            append(it.title.trimEnd('.')).append(". ")
            if (sum.isNotBlank()) append(sum)
        }.trim()
    }

    const val OUTRO = "Hết bản tin. Chúc bạn lái xe an toàn."
}
