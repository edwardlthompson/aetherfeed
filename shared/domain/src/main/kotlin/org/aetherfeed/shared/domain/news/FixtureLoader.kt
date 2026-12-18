package org.aetherfeed.shared.domain.news

import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.BooruPost
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads the in‑repo sample fixtures (`scripts/fixtures/`) as Feed/Article instances.
 *
 * Used for hands‑on smoke and development seeding.
 */
object FixtureLoader {

    /** Reads a fixture file from the classpath (resources) and returns its raw text. */
    fun readFixture(name: String): String? =
        javaClass.classLoader.getResourceAsStream("fixtures/$name")?.use { it.reader().readText() }

    /**
     * Loads the sample RSS 2.0 feed.
     */
    fun loadRssFeed(): FeedDocument =
        parseFeed(
            text = readFixture("news_rss.xml") ?: error("Missing fixture news_rss.xml"),
            contentType = "application/rss+xml",
            baseUrl = "http://example.com/news",
            nowMs = System.currentTimeMillis()
        )

    /**
     * Loads the sample Atom feed.
     */
    fun loadAtomFeed(): FeedDocument =
        parseFeed(
            text = readFixture("news_atom.xml") ?: error("Missing fixture news_atom.xml"),
            contentType = "application/atom+xml",
            baseUrl = "http://example.com/atom",
            nowMs = System.currentTimeMillis()
        )

    /**
     * Loads the sample JSON Feed 1.1.
     */
    fun loadJsonFeed(): FeedDocument =
        parseFeed(
            text = readFixture("news_json.json") ?: error("Missing fixture news_json.json"),
            contentType = "application/json",
            baseUrl = "http://example.com/json",
            nowMs = System.currentTimeMillis()
        )

    /**
     * Loads the sample podcast RSS feed.
     */
    fun loadPodcastFeed(): FeedDocument {
        val raw = readFixture("podcast_rss.xml") ?: error("Missing fixture podcast_rss.xml")
        return parseFeed(
            text = raw,
            contentType = "application/rss+xml",
            baseUrl = "http://example.com/podcast",
            nowMs = System.currentTimeMillis()
        )
    }

    /**
     * Creates a mock booru feed (fixture is just XML sim, not a real booru API).
     */
    fun loadBooruFeed(): Pair<Feed, List<BooruPost>> {
        val feed = Feed(
            id = "booru_sample",
            title = "Sample Booru Board",
            url = "http://example.com/booru",
            kind = ModuleKind.Booru,
            siteUrl = "http://example.com/booru",
            updatedAt = System.currentTimeMillis()
        )
        val posts = listOf(
            BooruPost(
                id = "post1",
                sourceId = feed.id,
                remoteId = "remote1",
                fileUrl = "http://example.com/image1.jpg",
                previewUrl = "http://example.com/preview1.jpg",
                tags = listOf("sample", "test", "booru")
            ),
            BooruPost(
                id = "post2",
                sourceId = feed.id,
                remoteId = "remote2",
                fileUrl = "http://example.com/image2.jpg",
                previewUrl = "http://example.com/preview2.jpg",
                tags = listOf("sample", "art")
            )
        )
        return feed to posts
    }

    /**
     * Returns all sample fixtures as a map from module kind to parsed feeds/articles/posts.
     */
    fun loadAllFixtures(): Map<ModuleKind, List<Any>> =
        mapOf(
            ModuleKind.News to listOf(
                loadRssFeed(),
                loadAtomFeed(),
                loadJsonFeed()
            ),
            ModuleKind.Podcast to listOf(loadPodcastFeed()),
            ModuleKind.Booru to listOf(loadBooruFeed())
        )

    /**
     * Fetches a real feed from the network and returns its raw content.
     * Returns null if the fetch fails (network error, timeout, etc.).
     */
    fun fetchRealFeed(urlString: String, timeoutMs: Long = 10000): String? {
        return try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs.toInt()
            connection.readTimeout = timeoutMs.toInt()
            connection.setRequestProperty("User-Agent", "AetherFeed/1.0")
            connection.setRequestProperty("Accept", "*/*")
            
            if (connection.responseCode != 200) {
                return null
            }
            
            connection.inputStream.reader().use { it.readText() }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Parses a real feed URL and returns a FeedDocument.
     * Returns null if the fetch or parse fails.
     */
    fun parseRealFeed(urlString: String, timeoutMs: Long = 10000): FeedDocument? {
        val rawContent = fetchRealFeed(urlString, timeoutMs) ?: return null
        
        // Determine content type from URL extension or defaults to RSS
        val contentType = when {
            urlString.contains(".atom") || urlString.endsWith("feed.xml") -> "application/atom+xml"
            urlString.contains(".json") -> "application/feed+json"
            else -> "application/rss+xml"
        }
        
        return try {
            parseFeed(
                text = rawContent,
                contentType = contentType,
                baseUrl = urlString,
                nowMs = System.currentTimeMillis()
            )
        } catch (e: NewsParseError) {
            null
        }
    }

    /**
     * Tests all real feeds and returns results for each.
     */
    fun testAllRealFeeds(): Map<String, RealFeedResult> {
        val allUrls = RealFeeds.getAllUrls()
        val results = mutableMapOf<String, RealFeedResult>()
        
        for (url in allUrls) {
            val doc = parseRealFeed(url, timeoutMs = 15000)
            val result = if (doc != null) {
                RealFeedResult(
                    success = true,
                    feedCount = doc.feeds.size,
                    articleCount = doc.articles.size,
                    error = null
                )
            } else {
                RealFeedResult(
                    success = false,
                    feedCount = 0,
                    articleCount = 0,
                    error = "Failed to fetch or parse"
                )
            }
            results[url] = result
        }
        
        return results
    }

    /**
     * Result of testing a real feed.
     */
    data class RealFeedResult(
        val success: Boolean,
        val feedCount: Int,
        val articleCount: Int,
        val error: String?
    )
}