package org.aetherfeed.shared.domain.news

import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind

/**
 * Real-world feed URLs for testing and smoke testing.
 * 
 * These are actual live feeds that AetherFeed should be able to parse:
 * - RSS 2.0: BBC News, Ars Technica
 * - Atom: XKCD, Rust Blog
 * - Podcasts: NPR Up First, Darknet Diaries
 * - Booru: Safebooru (tags-based), Konachan (API-based)
 * 
 * Note: Booru boards don't use RSS/Atom - they have their own JSON APIs.
 * The booru URLs here are the base URLs for reference; actual fetching
 * uses the Booru adapters in examples/android/app/src/main/java/org/aetherfeed/app/booru/
 */
object RealFeeds {
    
    val rssFeeds = listOf(
        "https://feeds.bbci.co.uk/news/rss.xml" to "BBC News",
        "https://feeds.arstechnica.com/arstechnica/index" to "Ars Technica"
    )
    
    val atomFeeds = listOf(
        "https://xkcd.com/atom.xml" to "XKCD Comics",
        "https://blog.rust-lang.org/feed.xml" to "Rust Blog"
    )
    
    val podcastFeeds = listOf(
        "https://feeds.npr.org/500005/podcast.xml" to "NPR Up First",
        "https://feeds.megaphone.fm/darknetdiaries" to "Darknet Diaries"
    )
    
    val booruBoards = listOf(
        "safebooru" to "https://safebooru.org" to ModuleKind.Booru,
        "konachan" to "https://konachan.net" to ModuleKind.Booru
    )
    
    /**
     * Creates sample Feed objects for all real feeds.
     * These are not fetched - they're just the Feed metadata.
     */
    fun createSampleFeeds(): List<Feed> {
        val now = System.currentTimeMillis()
        val feeds = mutableListOf<Feed>()
        
        // RSS feeds
        rssFeeds.forEach { (url, title) ->
            feeds.add(Feed(
                id = url.hashCode().toString(),
                title = title,
                url = url,
                kind = ModuleKind.News,
                siteUrl = null,
                updatedAt = now
            ))
        }
        
        // Atom feeds
        atomFeeds.forEach { (url, title) ->
            feeds.add(Feed(
                id = url.hashCode().toString(),
                title = title,
                url = url,
                kind = ModuleKind.News,
                siteUrl = null,
                updatedAt = now
            ))
        }
        
        // Podcast feeds
        podcastFeeds.forEach { (url, title) ->
            feeds.add(Feed(
                id = url.hashCode().toString(),
                title = title,
                url = url,
                kind = ModuleKind.Podcast,
                siteUrl = null,
                updatedAt = now
            ))
        }
        
        return feeds
    }
    
    /** Returns all feed URLs (news + podcast) as a flat list */
    fun getAllUrls(): List<String> {
        val urls = mutableListOf<String>()
        urls.addAll(rssFeeds.map { it.first })
        urls.addAll(atomFeeds.map { it.first })
        urls.addAll(podcastFeeds.map { it.first })
        return urls
    }
}
