package org.aetherfeed.desktop.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.browse.SortOrder

class DesktopBrowseLogicTest {
    private val feedA = Feed("fa", "BBC News", "https://www.bbc.co.uk/rss", ModuleKind.News, updatedAt = 100)
    private val feedB = Feed("fb", "NPR", "https://npr.org/rss", ModuleKind.News, updatedAt = 200)
    private val articles = listOf(
        Article("a1", "fa", "Old BBC", "https://bbc/1", publishedAt = 10),
        Article("a2", "fa", "New BBC", "https://bbc/2", publishedAt = 30),
        Article("a3", "fb", "Mid NPR", "https://npr/1", publishedAt = 20),
    )

    @Test
    fun newsTreeCountsUnreadAndStarred() {
        val tree = DesktopBrowseLogic.newsTree(
            feeds = listOf(feedA, feedB),
            articles = articles,
            readIds = setOf("a1"),
            starredIds = setOf("a2"),
            unreadOnly = false,
        )
        assertEquals(2, tree[0].unreadCount)
        assertEquals(1, tree[1].unreadCount)
        assertEquals("folder:bbc.co.uk", tree[2].id)
        assertEquals(1, tree[2].unreadCount)
    }

    @Test
    fun filterNewsAppliesFolderUnreadStarredAndSort() {
        val oldest = DesktopBrowseLogic.filterNews(
            articles = articles,
            feeds = listOf(feedA, feedB),
            nodeId = "folder:bbc.co.uk",
            unreadOnly = false,
            sort = SortOrder.Oldest,
            readIds = emptySet(),
            starredIds = emptySet(),
        )
        assertEquals(listOf("a1", "a2"), oldest.map { it.id })

        val unreadNewest = DesktopBrowseLogic.filterNews(
            articles = articles,
            feeds = listOf(feedA, feedB),
            nodeId = "",
            unreadOnly = true,
            sort = SortOrder.Newest,
            readIds = setOf("a2"),
            starredIds = emptySet(),
        )
        assertEquals(listOf("a3", "a1"), unreadNewest.map { it.id })
    }

    @Test
    fun filterBooruPostsFiltersByTagStarredUnreadAndSort() {
        val posts = listOf(
            BooruPost("p1", "sb", "10", "https://i/10.jpg", tags = listOf("sky", "blue")),
            BooruPost("p2", "sb", "30", "https://i/30.jpg", tags = listOf("sky", "cat")),
            BooruPost("p3", "sb", "20", "https://i/20.jpg", tags = listOf("cat")),
        )
        val byTagOldest = DesktopBrowseLogic.filterBooruPosts(
            posts = posts,
            nodeId = "sky",
            unreadOnly = false,
            sort = SortOrder.Oldest,
            starredIds = emptySet(),
        )
        assertEquals(listOf("p1", "p2"), byTagOldest.map { it.id })

        val unreadCat = DesktopBrowseLogic.filterBooruPosts(
            posts = posts,
            nodeId = "cat",
            unreadOnly = true,
            sort = SortOrder.Newest,
            starredIds = emptySet(),
            viewedIds = setOf("p2"),
        )
        assertEquals(listOf("p3"), unreadCat.map { it.id })
    }

    @Test
    fun nextBooruSaveStatusClearsOnBackReloadNavAndSelect() {
        assertEquals("", DesktopBrowseLogic.nextBooruSaveStatus("Saved x.jpg", "back"))
        assertEquals("", DesktopBrowseLogic.nextBooruSaveStatus("Saved x.jpg", "reload"))
        assertEquals("", DesktopBrowseLogic.nextBooruSaveStatus("Saved x.jpg", "nav"))
        assertEquals("", DesktopBrowseLogic.nextBooruSaveStatus("Saved x.jpg", "select"))
        assertEquals("Saved x.jpg", DesktopBrowseLogic.nextBooruSaveStatus("Saved x.jpg", "other"))
    }
}
