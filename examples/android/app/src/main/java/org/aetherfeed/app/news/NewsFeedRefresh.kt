package org.aetherfeed.app.news

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.domain.ModuleKind
import org.aetherfeed.shared.domain.NewsHttpClient

/** Fetch subscribed news feeds over HTTP and ingest into the vault. */
object NewsFeedRefresh {
    suspend fun refresh(
        library: LibraryRepository,
        httpClient: NewsHttpClient,
        limitFeeds: Int = 12
    ) =
        withContext(Dispatchers.IO) {
            val feeds =
                library.feeds()
                    .filter { it.kind == ModuleKind.News }
                    .sortedByDescending { it.updatedAt }
                    .take(limitFeeds)
            for (feed in feeds) {
                val body = runCatching { httpClient.getText(feed.url) }.getOrNull() ?: continue
                runCatching {
                    val text = body
                    val doc = org.aetherfeed.shared.domain.news.parseFeed(text, "application/xml", feed.url, System.currentTimeMillis())
                    DefaultNewsRepository(library, httpClient).ingest(doc)
                }
            }
        }
}
