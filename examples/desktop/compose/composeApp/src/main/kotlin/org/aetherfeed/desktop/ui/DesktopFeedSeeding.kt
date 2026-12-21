package org.aetherfeed.desktop.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.news.FixtureLoader

internal suspend fun DesktopAppState.seedFirstSync() {
    val initialFeeds = listOf(
        "https://feeds.bbci.co.uk/news/rss.xml" to "BBC News",
        "https://feeds.npr.org/1001/rss.xml" to "NPR News"
    )

    if (newsArticles.isEmpty() && allFeeds.isEmpty()) {
        for ((url, title) in initialFeeds) {
            val result = withContext(Dispatchers.IO) { FixtureLoader.parseRealFeed(url, timeoutMs = 15000) }
            result?.let { doc ->
                doc.feeds.firstOrNull()?.let { feedDoc ->
                    val feed = Feed(
                        id = "seed-$title".lowercase().replace(" ", "-"),
                        title = feedDoc.title,
                        url = url,
                        kind = feedDoc.kind,
                        updatedAt = System.currentTimeMillis()
                    )
                    vaultManager.upsertFeed(feed)
                }
                doc.articles.take(10).forEach { article ->
                    vaultManager.upsertArticle(article.copy())
                }
            }
        }
        // Seed two podcast feeds directly, without network call
        val now = System.currentTimeMillis()
        val podcastSeeds = listOf(
            Feed(
                id = "seed-npr-news-now",
                title = "NPR News Now",
                url = "https://feeds.npr.org/500005/podcast.xml",
                kind = ModuleKind.Podcast,
                updatedAt = now
            ),
            Feed(
                id = "seed-darknet-diaries",
                title = "Darknet Diaries",
                url = "https://feeds.megaphone.fm/darknetdiaries",
                kind = ModuleKind.Podcast,
                updatedAt = now
            )
        )
        podcastSeeds.forEach { vaultManager.upsertFeed(it) }
        newsArticles = vaultManager.loadArticles()
        allFeeds = vaultManager.loadFeeds()
    }
}

internal suspend fun DesktopAppState.refreshNewsForever() {
    while (true) {
        val feedsToRefresh = allFeeds.filter { it.kind == ModuleKind.News }
        for (feed in feedsToRefresh) {
            val result = withContext(Dispatchers.IO) { FixtureLoader.parseRealFeed(feed.url, timeoutMs = 15000) }
            result?.let { doc ->
                doc.articles.take(5).forEach { article ->
                    vaultManager.upsertArticle(article.copy())
                }
                vaultManager.incrementRefreshCount()
            }
        }
        newsArticles = vaultManager.loadArticles()
        allFeeds = vaultManager.loadFeeds()
        kotlinx.coroutines.delay(60000L)
    }
}
