package org.aetherfeed.desktop.podcast

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import org.aetherfeed.desktop.audio.PlayerState
import org.aetherfeed.desktop.audio.PlayerStatus

/**
 * Formats a duration in milliseconds into a human-readable string.
 * - Under one hour: "m:ss"
 * - One hour and above: "h:mm:ss"
 * - Null or non-positive values: ""
 */
fun formatDuration(ms: Long?): String {
    if (ms == null || ms <= 0) return ""
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = ms / (1000 * 60 * 60)
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

/**
 * Formats a position in milliseconds into a clock-like string.
 * - Zero or negative values: "0:00"
 * - Otherwise: "m:ss" or "h:mm:ss"
 */
fun formatClock(ms: Long): String {
    if (ms <= 0) return "0:00"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = ms / (1000 * 60 * 60)
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

/**
 * Formats a timestamp in milliseconds into a UTC date string "yyyy-MM-dd".
 * - Null values: ""
 */
fun formatEpisodeDate(ms: Long?): String {
    if (ms == null) return ""
    return DateTimeFormatter
        .ofPattern("yyyy-MM-dd")
        .withZone(ZoneOffset.UTC)
        .format(Instant.ofEpochMilli(ms))
}

/** Short status line for the now-playing bar; empty for steady/playing states. */
fun playerStatusText(state: PlayerState): String = when (state.status) {
    PlayerStatus.Downloading -> "Downloading ${state.downloadPercent}%"
    PlayerStatus.Loading -> "Loading..."
    PlayerStatus.Failed -> if (state.error.isBlank()) "Failed" else "Failed: ${state.error}"
    PlayerStatus.Ended -> "Ended"
    else -> ""
}