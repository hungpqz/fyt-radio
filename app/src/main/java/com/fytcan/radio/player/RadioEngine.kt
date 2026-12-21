package com.fytcan.radio.player

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.fytcan.radio.core.Queue
import com.fytcan.radio.core.RadioBrowser
import com.fytcan.radio.core.Station
import com.fytcan.radio.data.Net
import com.fytcan.radio.data.Store
import com.fytcan.radio.news.NewsReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bộ phát radio (một bản cho cả app): ExoPlayer phát một kênh tại một thời điểm.
 * - Mỗi kênh có nhiều link: lỗi hoặc treo quá [STALL_MS] thì tự thử link sau; hết link thì tra Radio Browser.
 * - Tạm dừng = ngắt luồng; phát lại = nối lại đúng thời điểm trực tiếp (không phát tiếp phần đệm cũ).
 * - ⏮ ⏭ (trên màn, thông báo, phím vô lăng) = kênh trước / sau trong danh sách đang xem.
 * Mọi hàm gọi trên luồng chính.
 */
object RadioEngine {
    private const val TAG = "RadioViet"
    private const val STALL_MS = 15_000L

    enum class Phase { IDLE, CONNECTING, PLAYING, PAUSED, ERROR }

    data class Ui(
        val station: Station? = null,
        val phase: Phase = Phase.IDLE,
        val song: String? = null,
        val message: String? = null,
    ) {
        val active: Boolean get() = phase == Phase.CONNECTING || phase == Phase.PLAYING
    }

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var exo: ExoPlayer? = null
    private var forwarding: Player? = null
    private var queue: List<Station> = emptyList()

    // Lượt phát hiện tại: danh sách link, link đang thử, đã tra Radio Browser chưa.
    private var token = 0
    private var links: MutableList<String> = mutableListOf()
    private var linkIndex = 0
    private var looked = false
    private var lookedUrl: String? = null
    private var watchdog: Job? = null
    private var counted = false

    /** Player cho phiên phát nhạc (MediaSession): ⏮ ⏭ đổi kênh, tạm dừng ngắt luồng. */
    val sessionPlayer: Player get() = forwarding ?: error("Chưa khởi tạo RadioEngine")

    @OptIn(UnstableApi::class)
    fun init(ctx: Context) {
        if (exo != null) return
        val app = ctx.applicationContext
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent("RadioViet/1.0 (Android)")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(20_000)
        val p = ExoPlayer.Builder(app)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(app, http)))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        p.addListener(listener)
        exo = p
        forwarding = SessionPlayer(p)
        // Mở app lần đầu: hiện sẵn kênh cuối (chưa phát).
        Store.library.value.byId(Store.library.value.lastId)?.let { _ui.value = Ui(it, Phase.IDLE) }
    }

    /** Phát [s]; [list] = danh sách dùng cho ⏮ ⏭ (mặc định: Yêu thích, không có thì mọi kênh). */
    fun play(s: Station, list: List<Station>? = null) {
        val p = exo ?: return
        val lib = Store.library.value
        queue = list?.takeIf { it.isNotEmpty() } ?: lib.favoriteStations().takeIf { it.any { f -> f.id == s.id } } ?: lib.all()
        token++
        counted = false
        looked = false
        lookedUrl = null
        links = (s.urls + listOfNotNull(Store.cachedUrl(s))).distinct().toMutableList()
        linkIndex = 0
        _ui.value = Ui(s, Phase.CONNECTING)
        p.stop()
        p.clearMediaItems()
        tryLink(token)
    }

    fun toggle() {
        val u = _ui.value
        when {
            u.active -> pause()
            u.station != null -> resume()
        }
    }

    fun pause() {
        val p = exo ?: return
        token++
        watchdog?.cancel()
        p.playWhenReady = false
        p.stop()
        if (_ui.value.station != null) _ui.value = _ui.value.copy(phase = Phase.PAUSED, song = null, message = null)
    }

    /** Phát lại kênh đang chọn (nối lại từ đầu danh sách link). */
    fun resume() {
        _ui.value.station?.let { play(it, queue.ifEmpty { null }) }
    }

    fun next() = step(1)
    fun previous() = step(-1)

    private fun step(d: Int) {
        val cur = _ui.value.station
        val list = queue.ifEmpty { Store.library.value.all() }
        Queue.step(list, cur?.id, d)?.let { play(it, list) }
    }

    /** Khởi động máy: phát kênh cuối nếu đã có link (không phải chờ tra cứu, để kịp chạy nền). */
    fun playLastIfReady(): Boolean {
        val lib = Store.library.value
        val s = lib.byId(lib.lastId) ?: return false
        if (s.urls.isEmpty() && Store.cachedUrl(s) == null) return false
        play(s)
        return true
    }

    // ---------- thử link ----------

    private fun tryLink(my: Int) {
        if (my != token) return
        val s = _ui.value.station ?: return
        if (linkIndex < links.size) {
            load(s, links[linkIndex], my)
            return
        }
        if (!looked) {
            looked = true
            _ui.value = _ui.value.copy(message = "Đang tìm luồng phát khác…")
            scope.launch {
                val url = withContext(Dispatchers.IO) {
                    runCatching { RadioBrowser.bestUrl(Net.text(RadioBrowser.searchUrl(s.search ?: s.name, s.country == "VN", 5))) }
                        .onFailure { Log.w(TAG, "Tra Radio Browser lỗi", it) }.getOrNull()
                }
                if (my != token) return@launch
                if (url != null && url !in links) {
                    lookedUrl = url
                    links.add(url)
                    tryLink(my)
                } else fail("Không phát được ${s.name}. Kiểm tra mạng rồi thử lại.")
            }
            return
        }
        fail("Không phát được ${s.name}. Kiểm tra mạng rồi thử lại.")
    }

    private fun load(s: Station, url: String, my: Int) {
        val p = exo ?: return
        Log.i(TAG, "${s.name}: thử $url")
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaId(s.id)
            .setMediaMetadata(metadata(s))
            .build()
        p.setMediaItem(item)
        p.prepare()
        p.playWhenReady = true
        watchdog?.cancel()
        watchdog = scope.launch {
            delay(STALL_MS)
            if (my == token && _ui.value.phase == Phase.CONNECTING) {
                Log.w(TAG, "${s.name}: quá lâu không có tiếng, đổi link")
                nextLink(my, url)
            }
        }
    }

    private fun nextLink(my: Int, failedUrl: String?) {
        if (my != token) return
        val s = _ui.value.station ?: return
        // Link tra được hoặc nhớ lại mà hỏng: quên đi để lần sau tra lại.
        if (failedUrl != null && failedUrl == Store.cachedUrl(s)) Store.cacheUrl(s, null)
        linkIndex++
        tryLink(my)
    }

    private fun fail(msg: String) {
        watchdog?.cancel()
        exo?.stop()
        _ui.value = _ui.value.copy(phase = Phase.ERROR, song = null, message = msg)
    }

    private fun metadata(s: Station): MediaMetadata = MediaMetadata.Builder()
        .setTitle(s.name)
        .setArtist(s.subtitle)
        .setStation(s.name)
        .setArtworkData(Artwork.png(s), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .build()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = sync()
        override fun onPlaybackStateChanged(playbackState: Int) = sync()
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = sync()
        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) = sync()

        override fun onPlayerError(error: PlaybackException) {
            Log.w(TAG, "Lỗi phát: ${error.errorCodeName}", error)
            nextLink(token, links.getOrNull(linkIndex))
        }

        override fun onMediaMetadataChanged(md: MediaMetadata) {
            // Luồng có gửi tên bài (ICY / ID3): hiện "Đang phát: …".
            val s = _ui.value.station ?: return
            val t = md.title?.toString()?.trim()
            val song = t?.takeIf { it.isNotEmpty() && it != s.name && it.length > 2 }
            if (song != _ui.value.song) _ui.value = _ui.value.copy(song = song)
        }
    }

    private fun sync() {
        val p = exo ?: return
        val cur = _ui.value
        val s = cur.station ?: return
        val phase = when {
            p.isPlaying -> Phase.PLAYING
            // App khác giành loa tạm thời (Xiaozhi, chỉ đường): ExoPlayer tự phát lại khi được trả loa.
            p.playWhenReady && p.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE -> Phase.PAUSED
            p.playWhenReady && (p.playbackState == Player.STATE_BUFFERING || p.playbackState == Player.STATE_IDLE) -> Phase.CONNECTING
            !p.playWhenReady && p.playbackState == Player.STATE_READY -> Phase.PAUSED   // vd. Xiaozhi / chỉ đường giành loa
            else -> cur.phase
        }
        if (phase == Phase.PLAYING) {
            watchdog?.cancel()
            if (!counted) {
                counted = true
                Store.update { it.played(s.id) }
                // Link tra được hoạt động: nhớ lại cho lần sau.
                lookedUrl?.let { Store.cacheUrl(s, it) }
            }
        }
        if (phase != cur.phase) _ui.value = cur.copy(phase = phase, message = if (phase == Phase.PLAYING) null else cur.message)
    }

    /**
     * Bọc ExoPlayer cho MediaSession: ⏮ ⏭ là đổi kênh, luôn có kênh trước/sau;
     * tạm dừng ngắt luồng, phát lại nối lại luồng trực tiếp.
     */
    private class SessionPlayer(p: Player) : ForwardingPlayer(p) {
        private val extra = intArrayOf(
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_PLAY_PAUSE,
        )

        override fun getAvailableCommands(): Player.Commands =
            super.getAvailableCommands().buildUpon().addAll(*extra).build()

        override fun isCommandAvailable(command: Int): Boolean = command in extra || super.isCommandAvailable(command)
        override fun hasNextMediaItem(): Boolean = true
        override fun hasPreviousMediaItem(): Boolean = true
        // Đang đọc bản tin: các phím điều khiển bản tin.
        private val news: Boolean get() = NewsReader.state.value.active

        override fun seekToNext() = if (news) NewsReader.next() else RadioEngine.next()
        override fun seekToNextMediaItem() = seekToNext()
        override fun seekToPrevious() = if (news) NewsReader.previous() else RadioEngine.previous()
        override fun seekToPreviousMediaItem() = seekToPrevious()

        override fun play() {
            if (news) { NewsReader.toggle(); return }
            val st = playbackState
            if (st == Player.STATE_IDLE || st == Player.STATE_ENDED) RadioEngine.resume() else super.play()
        }

        override fun pause() = if (news) NewsReader.toggle() else RadioEngine.pause()
        override fun stop() = if (news) NewsReader.stop() else RadioEngine.pause()
    }
}
