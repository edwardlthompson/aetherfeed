package org.aetherfeed.app.podcasts

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.NewsHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastEpisodeSourceTest {
    private val show =
        Feed(
            id = "show-1",
            title = "Stored title",
            url = "https://example.com/feed.xml",
            kind = ModuleKind.Podcast,
            updatedAt = 0L,
        )

    private val twoItemFeed =
        """<?xml version="1.0"?><rss version="2.0"><channel>
            <title>Test Show</title><itunes:author>Tester</itunes:author>
            <item><title>Ep 1</title><guid>g1</guid>
            <enclosure url="https://example.com/1.mp3" type="audio/mpeg" length="1"/></item>
            <item><title>Ep 2</title><guid>g2</guid>
            <enclosure url="https://example.com/2.mp3" type="audio/mpeg" length="1"/></item>
            </channel></rss>"""

    private val plainNewsFeed =
        """<?xml version="1.0"?><rss version="2.0"><channel>
            <title>Plain News</title>
            <item><title>Story</title><link>https://example.com/story</link></item>
            </channel></rss>"""

    @Test
    fun loadsEpisodesWithShowId() =
        runTest {
            val source = PodcastEpisodeSource(FakeHttp(body = twoItemFeed))
            val result = source.load(show)
            assertTrue("expected Loaded but was $result", result is EpisodeLoad.Loaded)
            val loaded = result as EpisodeLoad.Loaded
            assertEquals("Test Show", loaded.list.showTitle)
            assertEquals("Tester", loaded.list.author)
            assertEquals(2, loaded.list.episodes.size)
            loaded.list.episodes.forEach { assertEquals("show-1", it.showId) }
            assertEquals("https://example.com/1.mp3", loaded.list.episodes[0].enclosureUrl)
        }

    @Test
    fun maxEpisodesCapsTheResult() =
        runTest {
            val source = PodcastEpisodeSource(FakeHttp(body = twoItemFeed), maxEpisodes = 1)
            val result = source.load(show)
            assertTrue(result is EpisodeLoad.Loaded)
            assertEquals(1, (result as EpisodeLoad.Loaded).list.episodes.size)
        }

    @Test
    fun ioExceptionBecomesFailedWithMessage() =
        runTest {
            val source = PodcastEpisodeSource(FakeHttp(error = IOException("boom")))
            val result = source.load(show)
            assertTrue(result is EpisodeLoad.Failed)
            assertEquals("boom", (result as EpisodeLoad.Failed).message)
        }

    @Test
    fun blankExceptionMessageFallsBack() =
        runTest {
            val source = PodcastEpisodeSource(FakeHttp(error = IOException()))
            val result = source.load(show)
            assertTrue(result is EpisodeLoad.Failed)
            assertEquals("Could not load this feed", (result as EpisodeLoad.Failed).message)
        }

    @Test
    fun newsFeedWithNoPlayableEpisodeFails() =
        runTest {
            val source = PodcastEpisodeSource(FakeHttp(body = plainNewsFeed))
            val result = source.load(show)
            assertTrue(result is EpisodeLoad.Failed)
            assertEquals("No playable episodes in this feed", (result as EpisodeLoad.Failed).message)
        }

    @Test
    fun cancellationPropagates() =
        runTest {
            val source =
                PodcastEpisodeSource(FakeHttp(error = CancellationException("cancelled")))
            var thrown: Throwable? = null
            try {
                source.load(show)
            } catch (e: Throwable) {
                thrown = e
            }
            assertTrue("expected CancellationException but was $thrown", thrown is CancellationException)
            assertEquals("cancelled", thrown?.message)
        }

    private class FakeHttp(
        private val body: String? = null,
        private val error: Throwable? = null,
    ) : NewsHttpClient {
        override suspend fun getText(url: String): String {
            error?.let { throw it }
            return body ?: ""
        }
    }
}
