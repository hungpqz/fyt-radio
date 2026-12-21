package com.fytcan.radio.ui

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow

/** Trạng thái giao diện dùng chung: màn tối, lần chạm cuối (để tự vào màn tối). */
object UiBus {
    val ambient = MutableStateFlow(false)
    @Volatile var lastTouch: Long = SystemClock.uptimeMillis()
    fun touched() { lastTouch = SystemClock.uptimeMillis() }
}

enum class Mode(val label: String) { RADIO("Radio"), NEWS("Tin tức") }
