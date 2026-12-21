package org.aetherfeed.desktop.feeds

import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.news.FeedDocument
import org.aetherfeed.shared.domain.news.FixtureLoader
import java.security.MessageDigest

data class FeedImportResult(
    val feed: Feed?,
    val articles: List<Article>,
    val itemCount: Int,
    val message: String
)

object DesktopFeedImport {

    private fun feedIdForUrl(url: String): String {
        val hex = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
            .take(6)
            .joinToString("") { "%02x".format(it) }
        return "feed-$hex"
    }

    fun add(
        url: String,
        title: String,
        kind: ModuleKind,
        fetch: (String) -> FeedDocument? = { FixtureLoader.parseRealFeed(it, timeoutMs = 15000) },
        now: Long = System.currentTimeMillis()
    ): FeedImportResult {
        val trimmedUrl = url.trim()
        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            return FeedImportResult(
                feed = null,
                articles = emptyList(),
                itemCount = 0,
                message = "That is not a web address."
            )
        }
        if (kind == ModuleKind.Booru) {
            return FeedImportResult(
                feed = null,
                articles = emptyList(),
                itemCount = 0,
                message = "Booru boards are built in (safebooru and konachan)."
            )
        }

        val doc = try {
            fetch(trimmedUrl)
        } catch (e: Exception) {
            null
        }
        if (doc == null || doc.feeds.isEmpty()) {
            return FeedImportResult(
                feed = null,
                articles = emptyList(),
                itemCount = 0,
                message = "Could not read a feed from that address."
            )
        }

        val resolvedKind = when {
            kind == ModuleKind.Podcast -> ModuleKind.Podcast
            doc.feeds.first().kind == ModuleKind.Podcast -> ModuleKind.Podcast
            else -> ModuleKind.News
        }

        val givenTitle = title.trim()
        val parsedTitle = doc.feeds.first().title.trim()
        val finalTitle = when {
            givenTitle.isNotEmpty() -> givenTitle
            parsedTitle.isNotEmpty() -> parsedTitle
            else -> trimmedUrl
        }

        val feed = Feed(
            id = feedIdForUrl(trimmedUrl),
            title = finalTitle,
            url = trimmedUrl,
            kind = resolvedKind,
            siteUrl = doc.feeds.first().siteUrl,
            updatedAt = now
        )

        val articles = if (resolvedKind == ModuleKind.News) {
            doc.articles.take(10).map { it.copy(feedId = feed.id) }
        } else {
            emptyList()
        }

        val message = when (resolvedKind) {
            ModuleKind.News -> "Added ${feed.title} (${articles.size} articles)"
            ModuleKind.Podcast -> "Added ${feed.title} (podcast)"
            else -> "" // unreachable
        }

        return FeedImportResult(
            feed = feed,
            articles = articles,
            itemCount = doc.articles.size,
            message = message
        )
    }
}

fun podcastShowsOf(feeds: List<Feed>): List<Feed> = feeds.filter { it.kind == ModuleKind.Podcast }