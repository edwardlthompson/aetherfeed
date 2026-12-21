package org.aetherfeed.app.remote

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.os.Build

/** Foreground-service notification for the remote control. Creates the channel on API 26+. */
internal fun buildRemoteNotification(service: Service, channelId: String): Notification {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = service.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                channelId,
                RemoteControlStrings.channelName,
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = RemoteControlStrings.channelDesc
                setShowBadge(false)
            },
        )
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(service, channelId)
            .setContentTitle(RemoteControlStrings.notifTitle)
            .setContentText(RemoteControlStrings.notifText)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(service)
            .setContentTitle(RemoteControlStrings.notifTitle)
            .setContentText(RemoteControlStrings.notifText)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()
    }
}
