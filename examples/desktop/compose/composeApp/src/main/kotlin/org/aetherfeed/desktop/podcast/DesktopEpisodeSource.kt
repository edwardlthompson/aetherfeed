package org.aetherfeed.desktop.podcast

import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.podcast.parsePodcastEpisodes
import org.aetherfeed.shared.domain.net.TextFetch
import org.aetherfeed.shared.domain.podcast.PodcastEpisodeList

sealed interface DesktopEpisodeLoad {
    data class Loaded(val list: PodcastEpisodeList) : DesktopEpisodeLoad
    data class Failed(val message: String) : DesktopEpisodeLoad
}

object DesktopEpisodeSource {
    fun load(
        show: Feed,
        maxEpisodes: Int = 50,
        fetch: (String) -> TextFetch = { url ->
            org.aetherfeed.shared.domain.net.TextFetcher.fetch(url, null, 12_000_000)
        }
    ): DesktopEpisodeLoad {
        return try {
            val fetchResult = fetch(show.url)
            when (fetchResult) {
                is TextFetch.Failed -> DesktopEpisodeLoad.Failed("Could not load this feed (${fetchResult.reason})")
                is TextFetch.Ok -> {
                    val parseResult = parsePodcastEpisodes(fetchResult.text, show.id, maxEpisodes)
                    if (parseResult.episodes.isEmpty()) {
                        DesktopEpisodeLoad.Failed("No playable episodes in this feed")
                    } else {
                        DesktopEpisodeLoad.Loaded(parseResult)
                    }
                }
            }
        } catch (e: Exception) {
            val message = e.message
            DesktopEpisodeLoad.Failed(
                if (message.isNullOrBlank()) "Could not load this feed" else message
            )
        }
    }
}