package com.fytcan.radio.news

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.fytcan.radio.core.News
import com.fytcan.radio.data.Net
import com.fytcan.radio.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * Bản tin đọc thành tiếng: lấy RSS các báo đã chọn, gộp, bỏ trùng, rồi đọc bằng giọng tiếng Việt của máy.
 * Trong lúc đọc, radio tạm im (giành loa tạm thời) và tự phát lại khi đọc xong.
 * Phím ⏮ ⏯ ⏭ (màn hình, thông báo, vô lăng) điều khiển bản tin khi đang đọc.
 */
object NewsReader {
    private const val TAG = "RadioViet"

    enum class Phase { IDLE, LOADING, READING, PAUSED, ERROR }

    data class State(
        val phase: Phase = Phase.IDLE,
        val topic: News.Topic = News.Topic.LATEST,
        val items: List<News.Item> = emptyList(),
        /** Tin đang đọc; -1 = lời mở đầu. */
        val index: Int = -1,
        val message: String? = null,
        /** Số tin lấy được của từng báo (null = lỗi). */
        val sources: Map<News.Source, Int?> = emptyMap(),
        val needVoice: Boolean = false,
    ) {
        val active: Boolean get() = phase == Phase.LOADING || phase == Phase.READING || phase == Phase.PAUSED
        val current: News.Item? get() = items.getOrNull(index)
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: (() -> Unit)? = null
    private var loadJob: Job? = null
    private var focus: AudioFocusRequest? = null
    private var hourMin = 0 to 0

    private fun ensureTts(ctx: Context) {
        app = ctx.applicationContext
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            main.post {
                val t = tts ?: return@post
                if (status != TextToSpeech.SUCCESS) {
                    fail("Máy chưa có bộ đọc chữ thành tiếng.", needVoice = true)
                    return@post
                }
                val r = t.setLanguage(Locale("vi", "VN"))
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    fail("Máy chưa có giọng đọc tiếng Việt. Cài giọng Việt cho bộ đọc rồi thử lại.", needVoice = true)
                    return@post
                }
                t.setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                )
                t.setOnUtteranceProgressListener(progress)
                ttsReady = true
                pendingSpeak?.invoke()
                pendingSpeak = null
            }
        }
    }

    /** Bấm "Đọc bản tin": tải tin chủ đề [topic] rồi đọc từ đầu. */
    fun start(ctx: Context, topic: News.Topic = Store.settings.value.newsTopic) {
        ensureTts(ctx)
        stopSpeaking()
        val set = Store.settings.value
        _state.value = State(Phase.LOADING, topic, message = "Đang tải tin…")
        loadJob?.cancel()
        loadJob = scope.launch {
            val results = withContext(Dispatchers.IO) {
                set.newsSources.map { src ->
                    async {
                        src to runCatching { News.parse(src, Net.text(src.url(topic))) }
                            .onFailure { Log.w(TAG, "RSS ${src.label} lỗi", it) }.getOrNull()
                    }
                }.awaitAll()
            }
            val items = News.merge(results.mapNotNull { it.second }, set.newsCount)
            val status = results.associate { it.first to it.second?.size }
            if (items.isEmpty()) {
                _state.value = State(Phase.ERROR, topic, sources = status, message = "Không tải được tin. Kiểm tra mạng rồi thử lại.")
                return@launch
            }
            val cal = Calendar.getInstance()
            hourMin = cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            _state.value = State(Phase.READING, topic, items, index = -1, sources = status)
            speakCurrent()
        }
    }

    /** Đọc từ tin thứ [i] (chạm vào một tin trong danh sách). */
    fun readFrom(ctx: Context, i: Int) {
        ensureTts(ctx)
        val s = _state.value
        if (s.items.isEmpty()) return
        _state.value = s.copy(phase = Phase.READING, index = i.coerceIn(0, s.items.lastIndex), message = null)
        speakCurrent()
    }

    fun toggle() {
        val s = _state.value
        when (s.phase) {
            // Tạm dừng: giữ loa (radio vẫn im) cho tới khi đọc tiếp hoặc tắt bản tin.
            Phase.READING -> { stopSpeaking(keepFocus = true); _state.value = s.copy(phase = Phase.PAUSED) }
            Phase.PAUSED -> { _state.value = s.copy(phase = Phase.READING); speakCurrent() }
            else -> app?.let { start(it, s.topic) }
        }
    }

    fun next() = jump(1)
    fun previous() = jump(-1)

    private fun jump(d: Int) {
        val s = _state.value
        if (s.items.isEmpty()) return
        val i = (s.index + d).coerceIn(0, s.items.lastIndex)
        _state.value = s.copy(phase = Phase.READING, index = i)
        speakCurrent()
    }

    fun stop() {
        loadJob?.cancel()
        stopSpeaking()
        val s = _state.value
        _state.value = s.copy(phase = Phase.IDLE, index = -1, message = null)
    }

    /** Mở trang cài giọng đọc của Android (khi máy thiếu giọng tiếng Việt). */
    fun installVoice(ctx: Context) {
        runCatching {
            ctx.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching { ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    // ---------- đọc ----------

    private fun speakCurrent() {
        if (!ttsReady) { pendingSpeak = { speakCurrent() }; return }
        val t = tts ?: return
        val s = _state.value
        val (text, id) = when {
            s.index < 0 -> News.intro(s.topic, s.items.size, hourMin.first, hourMin.second) to "intro"
            s.index < s.items.size -> News.speech(s.index, s.items[s.index]) to "n${s.index}"
            else -> News.OUTRO to "outro"
        }
        requestFocus()
        t.setSpeechRate(Store.settings.value.speechRate)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
    }

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {}
        override fun onError(utteranceId: String?) { main.post { advance(utteranceId) } }
        override fun onDone(utteranceId: String?) { main.post { advance(utteranceId) } }
    }

    private fun advance(id: String?) {
        val s = _state.value
        if (s.phase != Phase.READING) return
        val expected = when {
            s.index < 0 -> "intro"
            s.index < s.items.size -> "n${s.index}"
            else -> "outro"
        }
        if (id != expected) return
        if (id == "outro") {
            abandonFocus()
            _state.value = s.copy(phase = Phase.IDLE, index = -1)
            return
        }
        _state.value = s.copy(index = s.index + 1)
        speakCurrent()
    }

    private fun stopSpeaking(keepFocus: Boolean = false) {
        tts?.stop()
        if (!keepFocus) abandonFocus()
    }

    private fun fail(msg: String, needVoice: Boolean = false) {
        abandonFocus()
        _state.value = _state.value.copy(phase = Phase.ERROR, message = msg, needVoice = needVoice)
    }

    // Giành loa tạm thời: radio tự im, đọc xong trả loa thì radio phát tiếp.
    private fun requestFocus() {
        val c = app ?: return
        if (focus != null) return
        val am = c.getSystemService(AudioManager::class.java)
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener { change ->
                // App khác giành hẳn loa (vd. nhạc khác): dừng đọc.
                if (change == AudioManager.AUDIOFOCUS_LOSS) main.post { toggleIfReading() }
            }
            .build()
        am.requestAudioFocus(req)
        focus = req
    }

    private fun toggleIfReading() { if (_state.value.phase == Phase.READING) toggle() }

    private fun abandonFocus() {
        val c = app ?: return
        focus?.let { c.getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        focus = null
    }
}
