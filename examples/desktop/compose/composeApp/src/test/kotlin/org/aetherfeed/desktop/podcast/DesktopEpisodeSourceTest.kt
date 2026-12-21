package org.aetherfeed.desktop.podcast

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.net.TextFetch

class DesktopEpisodeSourceTest {

    private fun rss(count: Int, withAudio: Boolean = true): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        append("<rss version=\"2.0\" xmlns:itunes=\"http://www.itunes.com/dtds/podcast-1.0.dtd\"><channel>")
        append("<title>Test Show</title>")
        repeat(count) { index ->
            val n = index + 1
            append("<item><guid>guid-$n</guid><title>Episode $n</title>")
            append("<pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>")
            append("<itunes:duration>${200 + n * 10}</itunes:duration>")
            if (withAudio) {
                append("<enclosure url=\"https://x.test/ep$n.mp3\" type=\"audio/mpeg\" length=\"123\"/>")
            }
            append("</item>")
        }
        append("</channel></rss>")
    }

    private fun show() = Feed(
        id = "show1",
        title = "Show One",
        url = "https://x.test/one.xml",
        kind = ModuleKind.Podcast,
        updatedAt = 0,
    )

    @Test
    fun loadsEpisodesInFeedOrderWithParserIdsAndDurations() {
        var calls = 0
        val result = DesktopEpisodeSource.load(show(), fetch = { url ->
            calls++
            assertEquals("https://x.test/one.xml", url)
            TextFetch.Ok(rss(2), "application/rss+xml")
        })
        assertEquals(1, calls)
        assertTrue(result is DesktopEpisodeLoad.Loaded, "expected Loaded, got $result")
        val episodes = result.list.episodes
        assertEquals(listOf("Episode 1", "Episode 2"), episodes.map { it.title })
        assertTrue(episodes[0].id.startsWith("show1"), "id was ${episodes[0].id}")
        assertTrue(episodes[1].id.startsWith("show1"), "id was ${episodes[1].id}")
        assertEquals(listOf(210_000L, 220_000L), episodes.map { it.durationMs })
    }

    @Test
    fun maxEpisodesLimitsTheList() {
        val result = DesktopEpisodeSource.load(
            show(),
            maxEpisodes = 1,
            fetch = { TextFetch.Ok(rss(3), "application/rss+xml") },
        )
        assertTrue(result is DesktopEpisodeLoad.Loaded, "expected Loaded, got $result")
        assertEquals(1, result.list.episodes.size)
    }

    @Test
    fun failedFetchReportsTheReason() {
        val result = DesktopEpisodeSource.load(show(), fetch = { TextFetch.Failed("HTTP 404") })
        assertEquals(DesktopEpisodeLoad.Failed("Could not load this feed (HTTP 404)"), result)
    }

    @Test
    fun feedWithoutPlayableEpisodesIsRejected() {
        val result = DesktopEpisodeSource.load(
            show(),
            fetch = { TextFetch.Ok(rss(2, withAudio = false), "application/rss+xml") },
        )
        assertEquals(DesktopEpisodeLoad.Failed("No playable episodes in this feed"), result)
    }

    @Test
    fun fetchExceptionMessageIsReported() {
        val result = DesktopEpisodeSource.load(show(), fetch = { throw IllegalStateException("boom") })
        assertEquals(DesktopEpisodeLoad.Failed("boom"), result)
    }

    @Test
    fun blankExceptionMessageFallsBackToGenericError() {
        val result = DesktopEpisodeSource.load(show(), fetch = { throw IllegalStateException("   ") })
        assertEquals(DesktopEpisodeLoad.Failed("Could not load this feed"), result)
    }
}
