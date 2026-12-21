package com.fytcan.radio.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Dữ liệu người dùng: kênh yêu thích, nghe gần đây, kênh tự thêm, kênh cuối, tự phát khi mở máy. */
@Serializable
data class Library(
    val favorites: List<String> = emptyList(),
    val recents: List<String> = emptyList(),
    val custom: List<Station> = emptyList(),
    val lastId: String? = null,
    val autoplay: Boolean = false,
) {
    /** Mọi kênh: có sẵn trước, kênh tự thêm sau. */
    fun all(): List<Station> = Catalog.BUILT_IN + custom

    fun byId(id: String?): Station? = id?.let { i -> all().firstOrNull { it.id == i } }

    fun isFavorite(id: String) = id in favorites

    fun toggleFavorite(id: String): Library =
        if (id in favorites) copy(favorites = favorites - id) else copy(favorites = favorites + id)

    /** Vừa nghe kênh [id]: lên đầu danh sách gần đây (tối đa [MAX_RECENTS]), thành kênh cuối. */
    fun played(id: String): Library =
        copy(recents = (listOf(id) + recents.filter { it != id }).take(MAX_RECENTS), lastId = id)

    /** Thêm kênh tìm được (đã có thì thay bản mới), đồng thời đánh dấu yêu thích. */
    fun addCustom(s: Station): Library {
        val st = s.copy(custom = true)
        return copy(custom = custom.filter { it.id != st.id } + st,
            favorites = if (st.id in favorites) favorites else favorites + st.id)
    }

    fun removeCustom(id: String): Library = copy(
        custom = custom.filter { it.id != id },
        favorites = favorites - id,
        recents = recents - id,
        lastId = lastId.takeIf { it != id },
    )

    fun favoriteStations(): List<Station> = favorites.mapNotNull { byId(it) }
    fun recentStations(): List<Station> = recents.mapNotNull { byId(it) }

    fun encode(): String = JSON.encodeToString(serializer(), this)

    companion object {
        const val MAX_RECENTS = 12
        private val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        fun decode(s: String?): Library =
            if (s.isNullOrBlank()) Library() else runCatching { JSON.decodeFromString(serializer(), s) }.getOrDefault(Library())
    }
}

/** Kênh liền trước / liền sau trong [queue] (vòng tròn), dùng cho phím ⏮ ⏭ và phím vô lăng. */
object Queue {
    fun step(queue: List<Station>, currentId: String?, delta: Int): Station? {
        if (queue.isEmpty()) return null
        val i = queue.indexOfFirst { it.id == currentId }
        if (i < 0) return queue.first()
        return queue[((i + delta) % queue.size + queue.size) % queue.size]
    }
}
