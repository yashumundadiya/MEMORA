package com.example

import android.app.Application
import com.example.data.AppContainer
import com.example.util.ThrowbackNotificationHelper

class MemoraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ThrowbackNotificationHelper.ensureChannel(this)
    }
}
