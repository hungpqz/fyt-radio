package com.fytcan.radio.core

/**
 * Kênh có sẵn. VOV: link phát của VOV Media (stream.vovmedia.vn, luồng HTTP thường) trước,
 * rồi các luồng HLS của đài (str.vov.gov.vn, audio-lss.vov.vn) làm dự phòng.
 * VOH và Hà Nội FM chưa có link cố định đã kiểm: app tra qua Radio Browser lần đầu rồi nhớ lại.
 */
object Catalog {
    private fun vov(media: String, hls: String?, lss: String?): List<String> = listOfNotNull(
        "https://stream.vovmedia.vn/$media",
        hls?.let { "https://str.vov.gov.vn/vovlive/$it.sdp_aac/playlist.m3u8" },
        lss?.let { "https://audio-lss.vov.vn/live/$it.m3u8" },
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
            listOf("https://str.vov.gov.vn/vovlive/vov247vov5English.sdp_aac/playlist.m3u8"), search = "VOV English"),
        Station("vovgt_hn", "VOV Giao thông Hà Nội", "GT HN", "Hà Nội", Genre.TRAFFIC, 28f,
            vov("vovgt-hn", "vovGTHN", null), search = "VOV Giao thông Hà Nội"),
        Station("vovgt_hcm", "VOV Giao thông TP.HCM", "GT SG", "TP.HCM", Genre.TRAFFIC, 12f,
            vov("vovgt-hcm", "vovGTHCM", null), search = "VOVGT TP Hồ Chí Minh"),
        Station("vovmekong", "VOV Mekong FM", "MKG", "Cần Thơ", Genre.TRAFFIC, 142f,
            vov("vovmekong", null, null), search = "VOV Mekong"),
        Station("voh999", "VOH FM 99.9", "99.9", "TP.HCM", Genre.NEWS, 200f, search = "VOH FM 99.9"),
        Station("voh956", "VOH FM 95.6", "95.6", "TP.HCM", Genre.MUSIC, 300f, search = "VOH FM 95.6"),
        Station("voh877", "VOH FM 87.7", "87.7", "TP.HCM", Genre.CULTURE, 48f, search = "VOH FM 87.7"),
        Station("voh610", "VOH AM 610", "610", "TP.HCM", Genre.NEWS, 228f, search = "VOH AM 610"),
        Station("hanoi90", "Hà Nội FM 90", "FM90", "Hà Nội", Genre.CULTURE, 356f, search = "Hanoi FM 90"),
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
