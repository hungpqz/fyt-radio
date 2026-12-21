package com.fytcan.radio.player

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.fytcan.radio.ui.MainActivity

/**
 * Dịch vụ phát nền + phiên phát nhạc: thông báo có ⏮ ⏯ ⏭, phím media / phím vô lăng,
 * launcher (kể cả khung "Đang phát" của FYT) thấy kênh đang nghe và ảnh bìa.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        RadioEngine.init(this)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, RadioEngine.sessionPlayer).setSessionActivity(open).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_AUTOPLAY && !RadioEngine.ui.value.active) {
            if (!RadioEngine.playLastIfReady()) stopSelf()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Vuốt tắt app khi không phát: dừng hẳn dịch vụ.
        if (!RadioEngine.ui.value.active) stopSelf()
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_AUTOPLAY = "com.fytcan.radio.AUTOPLAY"
    }
}
