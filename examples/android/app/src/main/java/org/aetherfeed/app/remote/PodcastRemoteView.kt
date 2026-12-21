package org.aetherfeed.app.remote

import org.aetherfeed.app.podcasts.PlaybackSnapshot
import org.aetherfeed.shared.domain.media.ImageStatsSnapshot

data class PodcastRemoteView(
    val shows: Int = 0,
    val openShow: String = "",
    val status: String = "idle",
    val episodes: Int = 0,
    val lastPicked: String = "",
)

/** Builds the /state JSON. Escapes every JSON-special and control character. */
object RemoteStateJson {
    fun build(
        nav: String,
        action: String,
        podcasts: PodcastRemoteView,
        player: PlaybackSnapshot = PlaybackSnapshot(),
        booru: BooruRemoteView = BooruRemoteView(),
        images: ImageStatsSnapshot = ImageStatsSnapshot(0, 0, 0),
        reader: ReaderRemoteView = ReaderRemoteView(),
    ): String =
        buildString {
            append("{\"ok\":true,\"nav\":")
            append(quote(nav))
            append(",\"action\":")
            append(quote(action))
            append(",\"podcasts\":{\"shows\":")
            append(podcasts.shows)
            append(",\"openShow\":")
            append(quote(podcasts.openShow))
            append(",\"status\":")
            append(quote(podcasts.status))
            append(",\"episodes\":")
            append(podcasts.episodes)
            append(",\"lastPicked\":")
            append(quote(podcasts.lastPicked))
            append("}")
            append(",\"player\":{\"episodeId\":")
            append(quote(player.episodeId))
            append(",\"title\":")
            append(quote(player.title))
            append(",\"show\":")
            append(quote(player.show))
            append(",\"state\":")
            append(quote(player.state))
            append(",\"playing\":")
            append(player.playing)
            append(",\"positionMs\":")
            append(player.positionMs)
            append(",\"durationMs\":")
            append(player.durationMs)
            append(",\"error\":")
            append(quote(player.error))
            append("}")
            append(",\"booru\":{\"posts\":")
            append(booru.posts)
            append(",\"detail\":")
            append(quote(booru.detail))
            append("}")
            append(",\"images\":{\"loaded\":")
            append(images.loaded)
            append(",\"failed\":")
            append(images.failed)
            append(",\"inFlight\":")
            append(images.inFlight)
            append(",\"lastFailure\":")
            append(quote(images.lastFailure))
            append("}")
            append(",\"reader\":{\"open\":")
            append(reader.open)
            append(",\"mode\":")
            append(quote(reader.mode))
            append(",\"title\":")
            append(quote(reader.title))
            append(",\"blocks\":")
            append(reader.blocks)
            append(",\"photos\":")
            append(reader.photos)
            append("}}")
        }

    private fun quote(value: String): String =
        buildString(value.length + 2) {
            append('"')
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else ->
                        if (ch.code < 0x20) {
                            append("\\u")
                            append(ch.code.toString(16).padStart(4, '0'))
                        } else {
                            append(ch)
                        }
                }
            }
            append('"')
        }
}
