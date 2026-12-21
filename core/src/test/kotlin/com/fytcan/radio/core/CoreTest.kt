package com.fytcan.radio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test
    fun catalogIdsUniqueAndVovHasOfficialLinks() {
        val ids = Catalog.BUILT_IN.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val vov1 = Catalog.BUILT_IN.first { it.id == "vov1" }
        assertEquals("https://stream.vovmedia.vn/vov-1", vov1.urls.first())
        assertEquals(3, vov1.urls.size)
        assertTrue(Catalog.BUILT_IN.all { it.urls.isNotEmpty() || it.search != null })
    }

    @Test
    fun filterIgnoresDiacritics() {
        val r = Catalog.filter(Catalog.BUILT_IN, "giao thông")
        assertEquals(setOf("vovgt_hn", "vovgt_hcm", "vovmekong"), r.map { it.id }.toSet())
        assertEquals(listOf("voh999"), Catalog.filter(Catalog.BUILT_IN, "99.9").map { it.id })
        assertEquals(Catalog.BUILT_IN.size, Catalog.filter(Catalog.BUILT_IN, "  ").size)
    }

    @Test
    fun monogram() {
        assertEquals("VOV1", Monogram.of("VOV1 Thời sự"))
        assertEquals("JF", Monogram.of("Joy FM"))
        assertEquals("99.9", Monogram.of("Radio 99.9 Sài Gòn"))
        assertEquals("BBC", Monogram.of("BBC World Service"))
        assertEquals(Monogram.hue("abc"), Monogram.hue("abc"), 0f)
    }

    @Test
    fun libraryFavoritesRecents() {
        var lib = Library()
        lib = lib.toggleFavorite("vov1").toggleFavorite("vov3")
        assertEquals(listOf("vov1", "vov3"), lib.favorites)
        lib = lib.toggleFavorite("vov1")
        assertEquals(listOf("vov3"), lib.favorites)
        repeat(15) { lib = lib.played("x$it") }
        lib = lib.played("vov1").played("x14")
        assertEquals(Library.MAX_RECENTS, lib.recents.size)
        assertEquals(listOf("x14", "vov1"), lib.recents.take(2))
        assertEquals("x14", lib.lastId)
        val back = Library.decode(lib.copy(autoplay = true).encode())
        assertEquals(lib.copy(autoplay = true), back)
        assertEquals(Library(), Library.decode("rác"))
    }

    @Test
    fun customStations() {
        val s = Station("rb:1", "Joy FM", "JF", "Hà Nội", Genre.MUSIC, 10f, listOf("http://a"))
        var lib = Library().addCustom(s)
        assertTrue(lib.byId("rb:1")!!.custom)
        assertTrue(lib.isFavorite("rb:1"))
        lib = lib.played("rb:1").removeCustom("rb:1")
        assertNull(lib.byId("rb:1"))
        assertFalse(lib.isFavorite("rb:1"))
        assertNull(lib.lastId)
    }

    @Test
    fun queueWraps() {
        val q = Catalog.BUILT_IN.take(3)
        assertEquals(q[1], Queue.step(q, q[0].id, 1))
        assertEquals(q[2], Queue.step(q, q[0].id, -1))
        assertEquals(q[0], Queue.step(q, "lạ", 1))
        assertNull(Queue.step(emptyList(), null, 1))
    }

    @Test
    fun radioBrowserParse() {
        val json = """[
          {"stationuuid":"u1","name":"Joy FM  Hà Nội","url":"http://x","url_resolved":"https://y/stream","countrycode":"VN",
           "state":"Hà Nội","tags":"music,pop","codec":"MP3","bitrate":128,"lastcheckok":1,"extra":5},
          {"stationuuid":"u2","name":"Hỏng","url":"http://z","lastcheckok":0},
          {"stationuuid":"u3","name":"BBC World","url":"https://bbc","countrycode":"GB","tags":"news","bitrate":0,"lastcheckok":1}
        ]"""
        val items = RadioBrowser.parse(json)
        assertEquals(listOf("u1", "u3"), items.map { it.stationuuid })
        assertEquals("https://y/stream", RadioBrowser.bestUrl(json))
        val joy = RadioBrowser.toStation(items[0])
        assertEquals("Joy FM Hà Nội", joy.name)
        assertEquals(Genre.MUSIC, joy.genre)
        assertEquals("MP3 · 128 kbps", joy.detail)
        assertEquals(Genre.NEWS, RadioBrowser.toStation(items[1]).genre)
        assertTrue(RadioBrowser.searchUrl("vov giao", true).contains("name=vov+giao"))
        assertTrue(RadioBrowser.searchUrl("", true).endsWith("countrycode=VN"))
        assertEquals(emptyList<RadioBrowser.Item>(), RadioBrowser.parse("<html>"))
    }
}
