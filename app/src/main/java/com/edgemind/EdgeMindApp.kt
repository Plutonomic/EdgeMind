package com.edgemind

import android.app.Application
import com.edgemind.assist.Alerts
import com.edgemind.assist.DigestWorker

class EdgeMindApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        Alerts.createChannels(this)
        DigestWorker.schedule(this, AppGraph.store(this).digestHour)
    }
}
