package com.bitstream.app

import android.app.Application
import com.bitstream.app.engine.Engine

class BitstreamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Engine.start(this)
    }
}