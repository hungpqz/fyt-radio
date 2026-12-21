package com.fytcan.radio.core

/**
 * Kênh có sẵn, mỗi kênh nhiều link thử lần lượt (lỗi / treo thì sang link sau):
 * - VOV: VOV Media (stream.vovmedia.vn, luồng HTTP) → HLS str.vov.gov.vn → HLS audio-lss.vov.vn
 *   → máy chủ kỹ thuật VOV (media.kythuatvov.vn).
 * - VOH: máy chủ của đài strm.voh.com.vn (channel3 = 99.9, channel1 = 95.6, channel5 = 87.7, channel2 = AM 610),
 *   dự phòng strmx.voh.com.vn.
 * - Đài tỉnh: máy chủ phát của đài.
 * Hết link (hoặc kênh chưa có link) thì tra Radio Browser theo [Station.search] rồi nhớ lại.
 */
object Catalog {
    private fun vov(media: String?, hls: String?, lss: String?, tech: String? = null): List<String> = listOfNotNull(
        media?.let { "https://stream.vovmedia.vn/$it" },
        hls?.let { "https://str.vov.gov.vn/vovlive/$it.sdp_aac/playlist.m3u8" },
        lss?.let { "https://audio-lss.vov.vn/live/$it.m3u8" },
        tech?.let { "http://media.kythuatvov.vn:1936/live/$it.sdp/playlist.m3u8" },
    )

    private fun voh(channel: Int): List<String> = listOf(
        "https://strm.voh.com.vn/radio/channel$channel/playlist.m3u8",
        "https://strmx.voh.com.vn/radio/channel$channel/playlist.m3u8",
    )

    val BUILT_IN: List<Station> = listOf(
        Station("vov1", "VOV1 Thời sự", "VOV1", "Hà Nội", Genre.NEWS, 212f,
            vov("vov-1", "vov1vov5Vietnamese", "vov1"), search = "VOV1"),
        Station("vov2", "VOV2 Văn hóa – Đời sống", "VOV2", "Hà Nội", Genre.CULTURE, 275f,
            vov("vov-2", "vov2", "vov2"), search = "VOV2"),
        Station("vov3", "VOV3 Âm nhạc", "VOV3", "Hà Nội", Genre.MUSIC, 325f,
            vov("vov-3", "vov3", "vov3"), search = "VOV3"),
        Station("vov5", "VOV5 Đối ngoại", "VOV5", "Hà Nội", Genre.WORLD, 188f,
            vov("vov5", null, "vov5"), search = "VOV5"),
        Station("vov_en", "VOV English 24/7", "EN", "Hà Nội", Genre.WORLD, 168f,
            vov(null, "vov247vov5English", null), search = "VOV English"),
        Station("vovfm89", "VOV FM89", "FM89", "Hà Nội", Genre.MUSIC, 250f,
            vov(null, null, null, "VOV89"), search = "VOV FM89"),
        Station("vovgt_hn", "VOV Giao thông Hà Nội", "GT HN", "Hà Nội", Genre.TRAFFIC, 28f,
            vov("vovgt-hn", "vovGTHN", "giao_thong_ha_noi"), search = "VOV Giao thông Hà Nội"),
        Station("vovgt_hcm", "VOV Giao thông TP.HCM", "GT SG", "TP.HCM", Genre.TRAFFIC, 12f,
            vov("vovgt-hcm", "vovGTHCM", null, "VOVGTHCM"), search = "VOVGT TP Hồ Chí Minh"),
        Station("vovmekong", "VOV Mekong FM", "MKG", "Cần Thơ", Genre.TRAFFIC, 142f,
            vov("vovmekong", null, null, "MEKONG"), search = "VOV Mekong"),
        Station("vov4_tn", "VOV4 Tây Nguyên", "VOV4", "Tây Nguyên", Genre.LOCAL, 95f,
            vov(null, "vov4.TayNguyen", null), search = "VOV4 Tây Nguyên"),
        Station("vov4_mt", "VOV4 Miền Trung", "VOV4", "Miền Trung", Genre.LOCAL, 110f,
            vov(null, null, null, "VOV4_MT"), search = "VOV4 Miền Trung"),
        Station("vov4_ct", "VOV4 Đồng bằng sông Cửu Long", "VOV4", "Cần Thơ", Genre.LOCAL, 125f,
            vov(null, null, null, "VOV4_CT"), search = "VOV4 DBSCL"),
        Station("voh999", "VOH FM 99.9", "99.9", "TP.HCM", Genre.NEWS, 200f, voh(3), search = "VOH FM 99.9"),
        Station("voh956", "VOH FM 95.6", "95.6", "TP.HCM", Genre.MUSIC, 300f, voh(1), search = "VOH FM 95.6"),
        Station("voh877", "VOH FM 87.7", "87.7", "TP.HCM", Genre.CULTURE, 48f, voh(5), search = "VOH FM 87.7"),
        Station("voh610", "VOH AM 610", "610", "TP.HCM", Genre.NEWS, 228f, voh(2), search = "VOH AM 610"),
        Station("hanoi90", "Hà Nội FM 90", "FM90", "Hà Nội", Genre.CULTURE, 356f, search = "Hanoi FM 90"),
        Station("hanoi96", "Hà Nội FM 96", "FM96", "Hà Nội", Genre.NEWS, 4f, search = "HANOI96"),
        Station("cantho973", "Cần Thơ FM 97.3", "97.3", "Cần Thơ", Genre.LOCAL, 160f,
            listOf("https://live.canthotv.vn/live/radio/playlist.m3u8"), search = "Cần Thơ FM 97.3"),
        Station("hue93", "Huế FM 93", "FM93", "Huế", Genre.LOCAL, 265f,
            listOf("https://live.huetv.com.vn/Radio-online/playlist.m3u8"), search = "Huế FM 93"),
        Station("danang", "Đà Nẵng FM 98.5", "98.5", "Đà Nẵng", Genre.LOCAL, 190f,
            listOf("https://live.mediatech.vn/live/2858a998b1c7fbf4522accd5554588ceae3/playlist.m3u8"), search = "Đà Nẵng 98.5"),
        Station("dongthap", "Đồng Tháp FM 98.4", "98.4", "Đồng Tháp", Genre.LOCAL, 70f,
            listOf("https://618b88f69e53b.streamlock.net/THDTR/thdtradio/playlist.m3u8"), search = "Đồng Tháp 98.4"),
    )

    /** Lọc theo chữ gõ (không dấu): tên, chữ ô, thành phố, thể loại. */
    fun filter(list: List<Station>, query: String): List<Station> {
        val q = Vn.fold(query)
        if (q.isEmpty()) return list
        val words = q.split(' ')
        return list.filter { s ->
            val hay = Vn.fold("${s.name} ${s.short} ${s.city} ${s.genre.label}")
            words.all { hay.contains(it) }
        }
    }
}
