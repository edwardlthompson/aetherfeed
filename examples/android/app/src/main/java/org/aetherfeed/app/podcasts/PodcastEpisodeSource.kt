package org.aetherfeed.app.podcasts

import kotlinx.coroutines.CancellationException
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.shared.domain.NewsHttpClient
import org.aetherfeed.shared.domain.podcast.PodcastEpisodeList
import org.aetherfeed.shared.domain.podcast.parsePodcastEpisodes

sealed interface EpisodeLoad {
    data class Loaded(
        val list: PodcastEpisodeList,
    ) : EpisodeLoad

    data class Failed(
        val message: String,
    ) : EpisodeLoad
}

/** Loads the episode list for one show. Cancellation is never swallowed. */
class PodcastEpisodeSource(
    private val http: NewsHttpClient,
    private val maxEpisodes: Int = 50,
) {
    suspend fun load(show: Feed): EpisodeLoad =
        try {
            val xml = http.getText(show.url)
            val list = parsePodcastEpisodes(xml, show.id, maxEpisodes)
            if (list.episodes.isEmpty()) {
                EpisodeLoad.Failed("No playable episodes in this feed")
            } else {
                EpisodeLoad.Loaded(list)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            EpisodeLoad.Failed(e.message?.takeIf { it.isNotBlank() } ?: "Could not load this feed")
        }
}
