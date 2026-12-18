package org.aetherfeed.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.aetherfeed.app.notify.NotificationChannelManager
import org.aetherfeed.app.notify.UnifiedPushConnector
import org.aetherfeed.app.remote.RemoteControlService

@HiltAndroidApp
class AetherFeedApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannelManager(this).ensureChannels(emptyList())
        UnifiedPushConnector.registerIfNeeded(this)
        // App-scoped remote control: loopback 127.0.0.1 only, debug builds by default.
        if (RemoteControlService.defaultEnabled()) {
            RemoteControlService.start(this)
        }
    }
}
