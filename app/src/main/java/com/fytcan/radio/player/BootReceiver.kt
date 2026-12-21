package com.fytcan.radio.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.fytcan.radio.data.Store

/** Bật máy: nếu bật "Tự phát kênh cuối" thì phát lại kênh nghe gần nhất. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        val lib = Store.library.value
        if (!lib.autoplay || lib.lastId == null) return
        val s = lib.byId(lib.lastId) ?: return
        if (s.urls.isEmpty() && Store.cachedUrl(s) == null) return
        ContextCompat.startForegroundService(
            context, Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_AUTOPLAY),
        )
    }
}
