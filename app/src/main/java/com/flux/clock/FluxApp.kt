package com.flux.clock

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import com.flux.clock.data.Repo

class FluxApp : Application() {
    companion object {
        const val CHANNEL = "alarms"
    }

    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        val ch =
            NotificationChannel(CHANNEL, "Alarms & timers", NotificationManager.IMPORTANCE_HIGH)
                .apply {
                    description = "Ringing alarms and finished timers"
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
        requireNotNull(getSystemService(NotificationManager::class.java))
            .createNotificationChannel(ch)
    }
}
