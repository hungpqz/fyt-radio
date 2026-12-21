package com.fytcan.radio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraTest {
    @Test
    fun lunarNewYears() {
        // Mùng 1 Tết các năm gần đây.
        assertEquals(Lunar.Date(1, 1, 2024, false), Lunar.of(10, 2, 2024))
        assertEquals(Lunar.Date(1, 1, 2025, false), Lunar.of(29, 1, 2025))
        assertEquals(Lunar.Date(1, 1, 2026, false), Lunar.of(17, 2, 2026))
        // Ngày cuối năm Ất Tỵ.
        assertEquals(2025, Lunar.of(16, 2, 2026).year)
        assertEquals(12, Lunar.of(16, 2, 2026).month)
        // Năm 2025 có tháng 6 nhuận (25/7/2025 = 1/6 nhuận).
        assertEquals(Lunar.Date(1, 6, 2025, true), Lunar.of(25, 7, 2025))
        assertEquals("Bính Ngọ", Lunar.yearName(2026))
        assertEquals("Ất Tỵ", Lunar.yearName(2025))
    }

    @Test
    fun weatherParse() {
        val body = """{"current":{"temperature_2m":31.6,"weather_code":80,"is_day":1},
            "daily":{"temperature_2m_max":[33.2],"temperature_2m_min":[25.1],"precipitation_probability_max":[70]}}"""
        val w = Weather.parse(body)!!
        assertEquals(32, w.tempC)
        assertEquals("🌧️", w.icon)
        assertEquals("Mưa nhẹ", w.label)
        assertEquals(33, w.maxC)
        assertEquals(70, w.rainPct)
        assertNull(Weather.parse("lỗi"))
        assertTrue(Weather.url(10.0, 106.0).contains("latitude=10.0"))
    }

    @Test
    fun goldAndUsd() {
        val sjc = """{"success":true,"data":[
            {"TypeName":"Vàng SJC 1L, 10L, 1KG","BranchName":"Hà Nội","BuyValue":134000000.0,"SellValue":136000000.0},
            {"TypeName":"Vàng SJC 1L, 10L, 1KG","BranchName":"Hồ Chí Minh","BuyValue":134300000.0,"SellValue":135300000.0}]}"""
        assertEquals(Market.Gold(134300000, 135300000, "SJC"), Market.parseSjc(sjc))
        val thousand = """{"data":[{"TypeName":"SJC 1L","Buy":"134,300","Sell":"135,300"}]}"""
        assertEquals(135300000L, Market.parseSjc(thousand)!!.sell)
        assertEquals("abc", Market.parseVnappmobKey("""{"results":"abc"}"""))
        assertEquals(135300000L, Market.parseVnappmob("""{"results":[{"buy_1l":134300000.0,"sell_1l":135300000.0}]}""")!!.sell)
        val vcb = """<ExrateList><Exrate CurrencyCode="EUR" Sell="28,000.00"/><Exrate CurrencyCode="USD" CurrencyName="US DOLLAR" Buy="25,950.00" Transfer="25,980.00" Sell="26,340.00" /></ExrateList>"""
        assertEquals(26340L, Market.parseVcbUsd(vcb))
        assertEquals("135,3 tr", Market.millions(135_300_000))
        assertEquals("135 tr", Market.millions(135_000_000))
        assertEquals("26.340", Market.grouped(26340))
        assertEquals(135300L, Market.number("135.300"))
        assertEquals(26340L, Market.number("26,340.00"))
    }

    private val rss = """<?xml version="1.0"?><rss><channel><title>VnExpress</title>
        <item><title><![CDATA[Mưa lớn ở TP HCM, nhiều tuyến đường ngập]]></title>
        <description><![CDATA[<a href="x"><img src="y"></a></br>Cơn mưa kéo dài hai giờ chiều nay khiến nhiều tuyến đường ngập sâu. Giao thông ùn tắc. Câu thứ ba rất dài &amp; thêm chi tiết.]]></description>
        <pubDate>Mon, 21 Dec 2026 15:30:00 +0700</pubDate><link>https://vnexpress.net/a.html</link></item>
        <item><title>Giá vàng tăng mạnh</title><description>Giá vàng miếng SJC tăng 1 triệu đồng.</description>
        <pubDate>Mon, 21 Dec 2026 14:00:00 +0700</pubDate><link>https://vnexpress.net/b.html</link></item>
        </channel></rss>"""

    @Test
    fun newsParse() {
        val items = News.parse(News.Source.VNEXPRESS, rss)
        assertEquals(2, items.size)
        assertEquals("Mưa lớn ở TP HCM, nhiều tuyến đường ngập", items[0].title)
        assertTrue(items[0].summary.startsWith("Cơn mưa kéo dài"))
        assertFalse(items[0].summary.contains("<"))
        assertTrue(items[0].summary.contains("&"))
        assertNotNull(items[0].time)
        assertTrue(items[0].time!! > items[1].time!!)
        assertEquals("https://vnexpress.net/rss/thoi-su.rss", News.Source.VNEXPRESS.url(News.Topic.NEWS))
        assertEquals("https://tuoitre.vn/home.rss", News.Source.TUOITRE.url(News.Topic.LATEST))
    }

    @Test
    fun newsMergeAndSpeech() {
        val a = News.parse(News.Source.VNEXPRESS, rss)
        val b = listOf(
            News.Item(News.Source.TUOITRE, "TP HCM mưa lớn, nhiều tuyến đường ngập sâu", "", "", a[0].time!! + 60_000),
            News.Item(News.Source.TUOITRE, "Khai mạc hội chợ Tết", "Hội chợ mở cửa đến 30 Tết.", "", null),
        )
        val merged = News.merge(listOf(a, b), 10)
        assertEquals(3, merged.size)   // tin mưa ở hai báo chỉ giữ một
        assertEquals(News.Source.TUOITRE, merged[0].source)
        assertEquals("Khai mạc hội chợ Tết", merged.last().title)
        assertEquals(2, News.merge(listOf(a, b), 2).size)
        val s = News.speech(0, a[0])
        assertTrue(s.startsWith("Tin thứ nhất, theo VnExpress. Mưa lớn ở TP HCM"))
        assertTrue(s.contains("Cơn mưa kéo dài hai giờ"))
        assertEquals("Bản tin Thời sự lúc 16 giờ 20. Có 8 tin.", News.intro(News.Topic.NEWS, 8, 16, 20))
        assertEquals("Bản tin mới nhất lúc 7 giờ. Có 5 tin.", News.intro(News.Topic.LATEST, 5, 7, 0))
        assertEquals("Tin thứ 12", News.speech(11, a[1]).substringBefore(","))
    }

    @Test
    fun settingsRoundTrip() {
        val s = AppSettings(ambientMinutes = 3, cityId = "hn", newsSources = listOf(News.Source.DANTRI), speechRate = 1.2f)
        assertEquals(s, AppSettings.decode(s.encode()))
        assertEquals(AppSettings(), AppSettings.decode("{bad"))
    }

    @Test
    fun catalogBackups() {
        val voh = Catalog.BUILT_IN.first { it.id == "voh999" }
        assertEquals("https://strm.voh.com.vn/radio/channel3/playlist.m3u8", voh.urls[0])
        assertTrue(voh.urls[1].startsWith("https://strmx.voh.com.vn"))
        val gt = Catalog.BUILT_IN.first { it.id == "vovgt_hcm" }
        assertTrue(gt.urls.last().startsWith("http://media.kythuatvov.vn"))
        assertTrue(Catalog.BUILT_IN.count { it.genre == Genre.LOCAL } >= 4)
    }
}
