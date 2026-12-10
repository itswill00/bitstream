package com.bitstream.app

import android.app.Application
import com.bitstream.app.engine.Engine
import com.lagradost.cloudstream3.CloudStreamApp

class BitstreamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CloudStreamApp.init(this)
        Engine.start(this)
    }
}