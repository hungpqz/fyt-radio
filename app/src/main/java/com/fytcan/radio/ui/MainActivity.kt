package com.fytcan.radio.ui

import android.Manifest
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.fytcan.radio.data.InfoRepo
import com.fytcan.radio.player.PlaybackService
import com.fytcan.radio.player.RadioEngine
import com.fytcan.radio.update.Updater
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {
    private var controller: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RadioEngine.init(this)
        setContent { RadioTheme { RadioScreen() } }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onStart() {
        super.onStart()
        // Nối với dịch vụ phát: tạo phiên phát nhạc (thông báo, phím vô lăng, khung Đang phát của launcher).
        controller = MediaController.Builder(this, SessionToken(this, ComponentName(this, PlaybackService::class.java))).buildAsync()
        Updater.checkOccasionally(this)
        InfoRepo.start(this)
        UiBus.touched()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        UiBus.touched()
    }

    override fun onStop() {
        InfoRepo.stop()
        controller?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onStop()
    }
}
