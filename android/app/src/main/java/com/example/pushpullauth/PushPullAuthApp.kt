package com.example.pushpullauth

import android.app.Application
import com.example.pushpullauth.data.AppPreferences
import com.example.pushpullauth.notifications.Notifications
import com.example.pushpullauth.work.PollWorker

class PushPullAuthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(this)
        Notifications.ensureChannel(this)
        PollWorker.start(this)
    }
}
