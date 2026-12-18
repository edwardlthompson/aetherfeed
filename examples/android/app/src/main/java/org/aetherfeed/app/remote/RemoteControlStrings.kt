package org.aetherfeed.app.remote

/**
 * Hard-coded strings for the remote control notification so no resource/strings.xml
 * changes are required (plain ASCII, no localization churn).
 */
internal object RemoteControlStrings {
    const val channelName = "Remote control"
    const val channelDesc = "Loopback remote control server (127.0.0.1:8756)"
    const val notifTitle = "Remote control active"
    const val notifText = "Listening on 127.0.0.1:8756 (loopback only)"
}