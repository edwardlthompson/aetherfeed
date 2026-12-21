package org.aetherfeed.desktop.ui

import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.browse.ContentFilter
import org.aetherfeed.shared.domain.browse.SortOrder
import org.aetherfeed.shared.domain.browse.TreeNode

/** Pure browse-bar filtering and state-reset helpers shared across News, Podcasts, and Booru. */
object DesktopBrowseLogic {
    fun newsTree(
        feeds: List<Feed>,
        articles: List<Article>,
        readIds: Set<String>,
        starredIds: Set<String>,
        unreadOnly: Boolean,
    ): List<TreeNode> {
        val newsFeeds = feeds.filter { it.kind == ModuleKind.News }
        val urlById = newsFeeds.associate { it.id to it.url }
        val unreadArticles = articles.filter { it.id !in readIds }
        val unreadByUrl = mutableMapOf<String, Int>()
        for (article in unreadArticles) {
            val key = urlById[article.feedId] ?: article.feedId
            unreadByUrl[key] = (unreadByUrl[key] ?: 0) + 1
        }
        val starredUnread = unreadArticles.count { it.id in starredIds }
        return ContentFilter.feedTree(
            feeds = newsFeeds.map { it.url to it.title },
            unreadByFeed = unreadByUrl,
            totalUnread = unreadArticles.size,
            starredUnread = starredUnread,
            hideEmpty = unreadOnly,
            allLabel = "All",
            starredLabel = "Starred",
        )
    }

    fun filterNews(
        articles: List<Article>,
        feeds: List<Feed>,
        nodeId: String,
        unreadOnly: Boolean,
        sort: SortOrder,
        readIds: Set<String>,
        starredIds: Set<String>,
    ): List<Article> {
        val urlById = feeds.associate { it.id to it.url }
        val filtered =
            ContentFilter.apply(
                items = articles,
                unreadOnly = unreadOnly,
                starredOnly = nodeId == "starred",
                inCategory = { article ->
                    ContentFilter.matchesFolder(nodeId, urlById[article.feedId] ?: article.feedId, article.feedId)
                },
                isUnread = { it.id !in readIds },
                isStarred = { it.id in starredIds },
            )
        return ContentFilter.sortBy(filtered, sort) { it.publishedAt ?: 0L }
    }

    fun podcastTree(
        shows: List<Feed>,
        starredShowIds: Set<String>,
        unreadOnly: Boolean,
    ): List<TreeNode> =
        ContentFilter.feedTree(
            feeds = shows.map { it.url to it.title },
            unreadByFeed = shows.associate { it.url to 1 },
            totalUnread = shows.size,
            starredUnread = shows.count { it.id in starredShowIds },
            hideEmpty = unreadOnly,
            allLabel = "All",
            starredLabel = "Starred",
        )

    fun filterPodcastShows(
        shows: List<Feed>,
        nodeId: String,
        unreadOnly: Boolean,
        sort: SortOrder,
        starredShowIds: Set<String>,
        listenedShowIds: Set<String> = emptySet(),
    ): List<Feed> {
        val filtered =
            ContentFilter.apply(
                items = shows,
                unreadOnly = unreadOnly,
                starredOnly = nodeId == "starred",
                inCategory = { show -> ContentFilter.matchesFolder(nodeId, show.url, show.id) },
                isUnread = { it.id !in listenedShowIds },
                isStarred = { it.id in starredShowIds },
            )
        return ContentFilter.sortBy(filtered, sort) { it.updatedAt }
    }

    fun filterBooruPosts(
        posts: List<BooruPost>,
        nodeId: String,
        unreadOnly: Boolean,
        sort: SortOrder,
        starredIds: Set<String>,
        viewedIds: Set<String> = emptySet(),
    ): List<BooruPost> {
        val indexed = posts.mapIndexed { index, post -> index to post }
        val filtered =
            ContentFilter.apply(
                items = indexed,
                unreadOnly = unreadOnly,
                starredOnly = nodeId == "starred",
                inCategory = { (_, post) ->
                    nodeId.isEmpty() || nodeId == "starred" || nodeId in post.tags
                },
                isUnread = { (_, post) -> post.id !in viewedIds },
                isStarred = { (_, post) -> post.id in starredIds },
            )
        val sorted =
            ContentFilter.sortBy(filtered, sort) { (index, post) ->
                post.remoteId.toLongOrNull() ?: (posts.size - index).toLong()
            }
        return sorted.map { it.second }
    }

    /** Clears transient booru save banner on Back, Booru reload, or destination change. */
    fun nextBooruSaveStatus(current: String, trigger: String): String =
        when (trigger) {
            "back", "reload", "nav", "select" -> ""
            else -> current
        }
}
