package org.aetherfeed.desktop.remote

import org.aetherfeed.desktop.audio.PlayerState
import org.aetherfeed.shared.domain.media.ImageStatsSnapshot

data class BooruView(
    val posts: Int = 0,
    val loading: Boolean = false,
    val detail: String = "",
    val saved: String = "",
    val failure: String = "",
)

data class PlayerView(
    val status: String = "Idle",
    val title: String = "",
    val show: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val downloadPercent: Int = 0,
    val error: String = "",
    val queueIndex: Int = -1,
    val queueSize: Int = 0,
)

data class PodcastView(
    val shows: Int = 0,
    val openShow: String = "",
    val status: String = "idle",
    val episodes: Int = 0,
)

fun PlayerState.toView(): PlayerView = PlayerView(
    status = status.name,
    title = episode?.title.orEmpty(),
    show = episode?.showTitle.orEmpty(),
    positionMs = positionMs,
    durationMs = durationMs,
    downloadPercent = downloadPercent,
    error = error,
    queueIndex = queueIndex,
    queueSize = queueSize,
)

/**
 * JSON helpers for the loopback remote control.
 *
 * [jsonQuote] produces a JSON string literal (including the surrounding quotes) with
 * all characters that must be escaped handled explicitly, so state snapshots and
 * responses stay valid JSON even when a feed title contains quotes or control chars.
 */
fun jsonQuote(s: String): String = buildString {
    append('"')
    for (ch in s) {
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else ->
                if (ch < ' ') {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
        }
    }
    append('"')
}

/**
 * Builds the /state JSON snapshot. Keeps every legacy key (ok, overlay, destination,
 * unread, articles, feeds, remoteUrl) and adds reader, readerChars and read.
 */
fun buildStateJson(
    overlay: String,
    destination: String,
    unread: Int,
    articles: Int,
    feeds: Int,
    remoteUrl: String,
    readerTitle: String?,
    readerChars: Int,
    read: Int,
    readerBlocks: Int = 0,
    readerPhotos: Int = 0,
    images: ImageStatsSnapshot = ImageStatsSnapshot(0, 0, 0),
    booru: BooruView = BooruView(),
    player: PlayerView = PlayerView(),
    podcasts: PodcastView = PodcastView(),
    addFeedOpen: Boolean = false,
): String {
    val reader = if (readerTitle == null) "null" else jsonQuote(readerTitle)
    return buildString {
        append("{\"ok\":true")
        append(",\"overlay\":").append(jsonQuote(overlay))
        append(",\"destination\":").append(jsonQuote(destination))
        append(",\"unread\":").append(unread)
        append(",\"articles\":").append(articles)
        append(",\"feeds\":").append(feeds)
        append(",\"remoteUrl\":").append(jsonQuote(remoteUrl))
        append(",\"reader\":").append(reader)
        append(",\"readerChars\":").append(readerChars)
        append(",\"read\":").append(read)
        append(",\"readerBlocks\":").append(readerBlocks)
        append(",\"readerPhotos\":").append(readerPhotos)
        append(",\"images\":{")
        append("\"loaded\":").append(images.loaded)
        append(",\"failed\":").append(images.failed)
        append(",\"inFlight\":").append(images.inFlight)
        append(",\"lastFailure\":").append(jsonQuote(images.lastFailure))
        append("}")
        append(",\"booru\":{")
        append("\"posts\":").append(booru.posts)
        append(",\"loading\":").append(booru.loading)
        append(",\"detail\":").append(jsonQuote(booru.detail))
        append(",\"saved\":").append(jsonQuote(booru.saved))
        append(",\"failure\":").append(jsonQuote(booru.failure))
        append("}")
        append(",\"player\":{")
        append("\"status\":").append(jsonQuote(player.status))
        append(",\"title\":").append(jsonQuote(player.title))
        append(",\"show\":").append(jsonQuote(player.show))
        append(",\"positionMs\":").append(player.positionMs)
        append(",\"durationMs\":").append(player.durationMs)
        append(",\"downloadPercent\":").append(player.downloadPercent)
        append(",\"error\":").append(jsonQuote(player.error))
        append(",\"queueIndex\":").append(player.queueIndex)
        append(",\"queueSize\":").append(player.queueSize)
        append("}")
        append(",\"podcasts\":{")
        append("\"shows\":").append(podcasts.shows)
        append(",\"openShow\":").append(jsonQuote(podcasts.openShow))
        append(",\"status\":").append(jsonQuote(podcasts.status))
        append(",\"episodes\":").append(podcasts.episodes)
        append("}")
        append(",\"addFeedOpen\":").append(addFeedOpen)
        append("}")
    }
}
