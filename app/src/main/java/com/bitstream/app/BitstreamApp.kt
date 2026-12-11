package com.bitstream.app

import android.app.Application
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.CrashLog
import com.bitstream.app.engine.Engine
import com.lagradost.cloudstream3.CloudStreamApp

class BitstreamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        AppLog.i("App", "Bitstream ${BuildConfig.VERSION_NAME} started")
        CloudStreamApp.init(this)
        Engine.start(this)
    }
}
