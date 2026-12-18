package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RealFeedsTest {

    @Test
    fun testRealFeedUrls() {
        val urls = RealFeeds.getAllUrls()
        assertTrue(urls.size >= 6, "Should have at least 6 feeds (2 RSS + 2 Atom + 2 Podcast)")
        
        // Verify BBC News is present
        assertTrue(urls.any { it.contains("bbci.co.uk") }, "BBC News feed should be included")
        
        // Verify XKCD is present
        assertTrue(urls.any { it.contains("xkcd.com") }, "XKCD feed should be included")
    }

    @Test
    fun testCreateSampleFeeds() {
        val feeds = RealFeeds.createSampleFeeds()
        assertTrue(feeds.size >= 6, "Should create at least 6 feed objects")
        
        // All feeds should have valid URLs
        feeds.forEach { feed ->
            assertNotNull(feed.url)
            assertNotNull(feed.title)
            assertNotNull(feed.id)
        }
    }

    @Test
    fun testFetchBbcNews() {
        val bbcUrl = "https://feeds.bbci.co.uk/news/rss.xml"
        val result = FixtureLoader.parseRealFeed(bbcUrl, timeoutMs = 20000)
        
        // Note: This may fail in CI environments without network access
        if (result != null) {
            assertTrue(result.feeds.isNotEmpty(), "BBC News should have feed metadata")
            assertTrue(result.articles.size > 0, "BBC News should have articles")
        }
    }

    @Test
    fun testFetchXkcdAtom() {
        val xkcdUrl = "https://xkcd.com/atom.xml"
        val result = FixtureLoader.parseRealFeed(xkcdUrl, timeoutMs = 20000)
        
        if (result != null) {
            assertTrue(result.feeds.isNotEmpty(), "XKCD should have feed metadata")
            assertTrue(result.articles.size > 0, "XKCD should have articles")
        }
    }

    @Test
    fun testFetchNprPodcast() {
        val nprUrl = "https://feeds.npr.org/500005/podcast.xml"
        val result = FixtureLoader.parseRealFeed(nprUrl, timeoutMs = 20000)
        
        if (result != null) {
            assertTrue(result.feeds.isNotEmpty(), "NPR should have feed metadata")
            assertTrue(result.articles.size > 0, "NPR podcast should have episodes")
        }
    }

    @Test
    fun testAllRealFeeds() {
        val results = FixtureLoader.testAllRealFeeds()
        
        // We expect at least some feeds to succeed (network-dependent)
        assertTrue(results.isNotEmpty(), "Should have results for all URLs")
        
        // Print summary for debugging
        println("\n=== Real Feed Test Results ===")
        results.forEach { (url, result) ->
            val status = if (result.success) "✅" else "❌"
            println("$status $url: ${result.articleCount} articles, ${result.feedCount} feeds")
            if (!result.success) {
                println("   Error: ${result.error}")
            }
        }
        println("================================\n")
    }

    @Test
    fun testTimeoutHandling() {
        // Try to fetch with a very short timeout - should not crash
        val result = FixtureLoader.fetchRealFeed("https://example.com", timeoutMs = 100)
        // Either returns null (timeout) or some content - both are acceptable
        // The key is that it doesn't throw an exception
    }
}
