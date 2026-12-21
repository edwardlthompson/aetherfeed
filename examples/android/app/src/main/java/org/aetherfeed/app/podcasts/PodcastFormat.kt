package org.aetherfeed.app.podcasts

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** "m:ss" under one hour, "h:mm:ss" from one hour; blank for null/non-positive. */
fun formatDuration(ms: Long?): String {
    if (ms == null || ms <= 0L) return ""
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

private val UTC_DATE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC)

/** UTC calendar date "yyyy-MM-dd", or blank for null. */
fun formatEpisodeDate(ms: Long?): String =
    if (ms == null) "" else UTC_DATE.format(Instant.ofEpochMilli(ms))
