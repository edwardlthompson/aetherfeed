package org.aetherfeed.shared.domain.podcast

import java.time.Instant
import java.time.ZoneOffset

/** One recorded local podcast listening segment used to build a year-in-listening recap. */
data class ListeningEvent(
    val episodeId: String,
    val showTitle: String,
    val episodeTitle: String,
    val enclosureUrl: String,
    val listenedMs: Long,
    val finishedAtMs: Long,
)

data class ShowRecap(
    val showTitle: String,
    val totalMs: Long,
    val episodeCount: Int,
)

data class EpisodeRecap(
    val episodeId: String,
    val showTitle: String,
    val episodeTitle: String,
    val enclosureUrl: String,
    val totalMs: Long,
    val lastPlayedAtMs: Long,
)

data class ListeningRecap(
    val year: Int,
    val totalListenedMs: Long,
    val episodeCount: Int,
    val topShows: List<ShowRecap>,
    val episodes: List<EpisodeRecap>,
)

/** Local-first year-in-listening recap calculator (top shows, time listened, jump back into episodes). */
object ListeningRecapCalculator {
    fun build(
        events: List<ListeningEvent>,
        year: Int,
        topLimit: Int = 5,
    ): ListeningRecap {
        val inYear =
            events.filter { e ->
                e.listenedMs > 0L && yearOf(e.finishedAtMs) == year
            }
        val totalMs = inYear.sumOf { it.listenedMs }

        val topShows =
            inYear
                .groupBy { it.showTitle.ifBlank { "Unknown show" } }
                .map { (show, list) ->
                    ShowRecap(
                        showTitle = show,
                        totalMs = list.sumOf { it.listenedMs },
                        episodeCount = list.map { it.episodeId }.distinct().size,
                    )
                }
                .sortedWith(compareByDescending<ShowRecap> { it.totalMs }.thenBy { it.showTitle })
                .take(topLimit)

        val episodes =
            inYear
                .groupBy { it.episodeId }
                .map { (id, list) ->
                    val latest = list.maxBy { it.finishedAtMs }
                    EpisodeRecap(
                        episodeId = id,
                        showTitle = latest.showTitle.ifBlank { "Unknown show" },
                        episodeTitle = latest.episodeTitle.ifBlank { id },
                        enclosureUrl = latest.enclosureUrl,
                        totalMs = list.sumOf { it.listenedMs },
                        lastPlayedAtMs = latest.finishedAtMs,
                    )
                }
                .sortedWith(
                    compareByDescending<EpisodeRecap> { it.lastPlayedAtMs }
                        .thenByDescending { it.totalMs },
                )

        return ListeningRecap(
            year = year,
            totalListenedMs = totalMs,
            episodeCount = episodes.size,
            topShows = topShows,
            episodes = episodes,
        )
    }

    fun formatTotalTime(ms: Long): String {
        val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            totalMinutes > 0L -> "${totalMinutes}m"
            ms > 0L -> "<1m"
            else -> "0m"
        }
    }

    private fun yearOf(epochMs: Long): Int =
        Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC).year
}
