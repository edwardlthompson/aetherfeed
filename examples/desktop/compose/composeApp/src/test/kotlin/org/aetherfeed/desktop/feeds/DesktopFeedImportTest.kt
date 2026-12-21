package org.aetherfeed.desktop.feeds

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.news.FeedDocument
import java.security.MessageDigest

class DesktopFeedImportTest {

    private fun sha256First12hex(url: String): String =
        MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
            .take(6) // 6 bytes = 12 hex characters
            .joinToString("") { "%02x".format(it) }

    private fun feedDocument(
        title: String = "Parsed Feed Title",
        articleCount: Int = 12,
        kind: ModuleKind = ModuleKind.News,
        siteUrl: String? = "https://example.test"
    ): FeedDocument = FeedDocument(
        feeds = listOf(
            Feed(
                id = "parsed-feed-id",
                title = title,
                url = "https://example.test/feed",
                kind = kind,
                siteUrl = siteUrl,
                updatedAt = 0L
            )
        ),
        articles = (1..articleCount).map { i ->
            Article(
                id = "article-$i",
                feedId = "parsed-feed-id",
                title = "Article $i",
                url = "https://example.test/article/$i",
                publishedAt = 0L,
                summary = "Summary $i"
            )
        }
    )

    @Test
    fun newsParseResultKeepsFirst10ArticlesWithGivenTitleAndFeedId() {
        val givenTitle = "My News Feed"
        var capturedUrl = ""
        val fakeFetch = { url: String ->
            capturedUrl = url
            feedDocument(title = "News Feed", articleCount = 12)
        }
        val result = DesktopFeedImport.add(
            url = "https://example.test/feed",
            title = givenTitle,
            kind = ModuleKind.News,
            fetch = fakeFetch,
            now = 123456789L
        )
        assertEquals("https://example.test/feed", capturedUrl)
        assertTrue(result.feed != null)
        val feed = requireNotNull(result.feed)
        assertEquals(givenTitle, feed.title)
        assertEquals("feed-" + sha256First12hex("https://example.test/feed"), feed.id)
        assertEquals(ModuleKind.News, feed.kind)
        assertEquals(10, result.articles.size)
        result.articles.forEach { assertEquals(feed.id, it.feedId) }
        assertEquals(12, result.itemCount)
        assertEquals("Added $givenTitle (10 articles)", result.message)
    }

    @Test
    fun sameUrlTwiceGivesSameIdDifferentUrlsDifferentIds() {
        val fetch = { url: String -> feedDocument(title = "Feed", articleCount = 1) }
        val r1 = DesktopFeedImport.add("https://a.test/feed", "", ModuleKind.News, fetch)
        val r2 = DesktopFeedImport.add("https://a.test/feed", "", ModuleKind.News, fetch)
        val r3 = DesktopFeedImport.add("https://b.test/feed", "", ModuleKind.News, fetch)
        assertEquals(requireNotNull(r1.feed).id, requireNotNull(r2.feed).id)
        assertNotEquals(requireNotNull(r1.feed).id, requireNotNull(r3.feed).id)
    }

    @Test
    fun parseResultWithPodcastKindGivesPodcastFeedNoArticles() {
        val fetch = { url: String -> feedDocument(title = "Podcast Feed", articleCount = 5, kind = ModuleKind.Podcast) }
        val result = DesktopFeedImport.add("https://example.test/podcast", "", ModuleKind.News, fetch)
        assertEquals(ModuleKind.Podcast, result.feed!!.kind)
        assertEquals(0, result.articles.size)
        assertEquals(5, result.itemCount)
        assertEquals("Added Podcast Feed (podcast)", result.message)
    }

    @Test
    fun givenKindPodcastWithNewsParseResultGivesPodcastFeed() {
        val fetch = { url: String -> feedDocument(title = "News Feed", articleCount = 7) }
        val result = DesktopFeedImport.add("https://example.test/feed", "", ModuleKind.Podcast, fetch)
        assertEquals(ModuleKind.Podcast, result.feed!!.kind)
        assertEquals(0, result.articles.size)
        assertEquals(7, result.itemCount)
        assertEquals("Added News Feed (podcast)", result.message)
    }

    @Test
    fun kindBooruGivesBuiltInMessageAndFetchNeverCalled() {
        var fetchCalled = false
        val fetch = { url: String -> fetchCalled = true; null }
        val result = DesktopFeedImport.add("https://example.test/board", "", ModuleKind.Booru, fetch)
        assertNull(result.feed)
        assertEquals(0, result.itemCount)
        assertEquals("Booru boards are built in (safebooru and konachan).", result.message)
        assertTrue(!fetchCalled, "fetch should not be called for Booru")
    }

    @Test
    fun nonHttpAddressGivesNotWebAddressMessage() {
        val result = DesktopFeedImport.add("ftp://example.test/feed", "", ModuleKind.News)
        assertNull(result.feed)
        assertEquals("That is not a web address.", result.message)
    }

    @Test
    fun fetchNullNoFeedsOrThrowingGivesCouldNotReadMessage() {
        val nullFetch = { url: String -> null }
        val noFeedsFetch = { url: String -> FeedDocument(emptyList(), emptyList()) }
        val throwingFetch = { url: String -> throw Exception("boom") }
        listOf(nullFetch, noFeedsFetch, throwingFetch).forEach { fetch ->
            val result = DesktopFeedImport.add("https://example.test/feed", "", ModuleKind.News, fetch)
            assertNull(result.feed)
            assertEquals("Could not read a feed from that address.", result.message)
        }
    }

    @Test
    fun urlTrimmed() {
        var capturedUrl = ""
        val fetch = { url: String -> capturedUrl = url; feedDocument() }
        DesktopFeedImport.add("  https://example.test/feed  ", "", ModuleKind.News, fetch)
        assertEquals("https://example.test/feed", capturedUrl)
    }

    @Test
    fun podcastShowsOfFiltersCorrectly() {
        val feeds = listOf(
            Feed("1", "News", "https://news", ModuleKind.News, null, 0L),
            Feed("2", "Podcast1", "https://pod1", ModuleKind.Podcast, null, 0L),
            Feed("3", "Booru", "https://booru", ModuleKind.Booru, null, 0L),
            Feed("4", "Podcast2", "https://pod2", ModuleKind.Podcast, null, 0L)
        )
        val shows = podcastShowsOf(feeds)
        assertEquals(2, shows.size)
        assertEquals("Podcast1", shows[0].title)
        assertEquals("Podcast2", shows[1].title)
        assertTrue(shows.none { it.kind != ModuleKind.Podcast })
    }
}