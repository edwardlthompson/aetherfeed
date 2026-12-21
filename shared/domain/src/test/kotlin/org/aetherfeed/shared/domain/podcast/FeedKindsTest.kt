package org.aetherfeed.shared.domain.podcast

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.news.parseFeed

class FeedKindsTest {

    private fun rssWithAudioEnclosure(title: String = "Podcast Feed"): String = """
        <?xml version="1.0"?>
        <rss version="2.0">
        <channel>
        <title>$title</title>
        <item>
            <title>Episode One</title>
            <enclosure url="https://example.test/ep1.mp3" type="audio/mpeg" length="1"/>
        </item>
        <item>
            <title>Episode Two</title>
            <enclosure url="https://example.test/ep2.mp3" type="audio/mpeg" length="1"/>
        </item>
        </channel>
        </rss>
    """.trimIndent()

    private fun rssWithoutEnclosure(title: String = "News Feed"): String = """
        <?xml version="1.0"?>
        <rss version="2.0">
        <channel>
        <title>$title</title>
        <item><title>Story One</title></item>
        <item><title>Story Two</title></item>
        </channel>
        </rss>
    """.trimIndent()

    private fun atomFeed(): String = """
        <?xml version="1.0"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Atom Feed</title>
        <link href="https://example.test/atom"/>
        <updated>2024-01-01T00:00:00Z</updated>
        <id>urn:uuid:atom-feed-id</id>
        <entry>
            <title>Entry One</title>
            <link href="https://example.test/atom/1"/>
            <id>urn:uuid:atom-entry-1</id>
            <updated>2024-01-01T00:00:00Z</updated>
        </entry>
        </feed>
    """.trimIndent()

    private fun rssWithPhotoEnclosureOnly(): String = """
        <?xml version="1.0"?>
        <rss version="2.0">
        <channel>
        <title>Photo Feed</title>
        <item>
            <title>Image Post</title>
            <enclosure url="https://example.test/image.jpg" type="image/jpeg" length="1"/>
        </item>
        </channel>
        </rss>
    """.trimIndent()

    @Test
    fun withPodcastKindChangesNewsToPodcastWhenAudioEnclosurePresent() {
        val raw = rssWithAudioEnclosure("Test Podcast")
        val parsed = parseFeed(raw, "application/rss+xml", "https://example.test/p.xml", 0L)
        // raw parse gives News (default)
        assertEquals(ModuleKind.News, parsed.feeds.first().kind)
        val after = withPodcastKind(parsed, raw)
        assertEquals(ModuleKind.Podcast, after.feeds.first().kind)
        assertEquals(parsed.articles, after.articles)
        assertEquals("Test Podcast", after.feeds.first().title)
    }

    @Test
    fun withPodcastKindKeepsNewsWhenNoAudioEnclosure() {
        val raw = rssWithoutEnclosure()
        val parsed = parseFeed(raw, "application/rss+xml", "https://example.test/n.xml", 0L)
        val after = withPodcastKind(parsed, raw)
        assertEquals(ModuleKind.News, after.feeds.first().kind)
        assertSame(parsed, after)
    }

    @Test
    fun withPodcastKindKeepsNewsForAtomFeed() {
        val raw = atomFeed()
        val parsed = parseFeed(raw, "application/atom+xml", "https://example.test/a.xml", 0L)
        val after = withPodcastKind(parsed, raw)
        assertEquals(ModuleKind.News, after.feeds.first().kind)
        assertSame(parsed, after)
    }

    @Test
    fun withPodcastKindIgnoresPhotoEnclosure() {
        val raw = rssWithPhotoEnclosureOnly()
        val parsed = parseFeed(raw, "application/rss+xml", "https://example.test/pic.xml", 0L)
        val after = withPodcastKind(parsed, raw)
        assertEquals(ModuleKind.News, after.feeds.first().kind)
        assertSame(parsed, after)
    }
}