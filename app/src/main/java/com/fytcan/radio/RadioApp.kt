package com.fytcan.radio

import android.app.Application
import com.fytcan.radio.data.Store

class RadioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
