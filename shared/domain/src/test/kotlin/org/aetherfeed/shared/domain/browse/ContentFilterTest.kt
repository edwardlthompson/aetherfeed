package org.aetherfeed.shared.domain.browse

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.BooruPost

class ContentFilterTest {
    private data class Item(val id: String, val feedUrl: String, val unread: Boolean, val starred: Boolean, val ts: Long)

    @Test
    fun applyFiltersUnreadStarredAndCategory() {
        val items = listOf(
            Item("1", "https://a.example/rss", unread = true, starred = false, ts = 10),
            Item("2", "https://a.example/rss", unread = false, starred = true, ts = 20),
            Item("3", "https://b.example/rss", unread = true, starred = true, ts = 30),
        )
        val unreadOnly = ContentFilter.apply(items, true, false, { true }, { it.unread }, { it.starred })
        assertEquals(listOf("1", "3"), unreadOnly.map { it.id })

        val starredOnly = ContentFilter.apply(items, false, true, { true }, { it.unread }, { it.starred })
        assertEquals(listOf("2", "3"), starredOnly.map { it.id })

        val folderA = ContentFilter.apply(
            items,
            unreadOnly = false,
            starredOnly = false,
            inCategory = { ContentFilter.matchesFolder("folder:a.example", it.feedUrl, it.id) },
            isUnread = { it.unread },
            isStarred = { it.starred },
        )
        assertEquals(listOf("1", "2"), folderA.map { it.id })
    }

    @Test
    fun sortByOrdersNewestAndOldest() {
        val items = listOf(10L, 30L, 20L)
        assertEquals(listOf(30L, 20L, 10L), ContentFilter.sortBy(items, SortOrder.Newest) { it })
        assertEquals(listOf(10L, 20L, 30L), ContentFilter.sortBy(items, SortOrder.Oldest) { it })
    }

    @Test
    fun feedTreeGroupsByHostWithUnreadCountsAndHidesEmptyWhenRequested() {
        val feeds = listOf(
            "https://www.bbc.co.uk/news/rss.xml" to "BBC News",
            "https://bbc.co.uk/sport/rss.xml" to "BBC Sport",
            "https://npr.org/rss.xml" to "NPR",
        )
        val unread = mapOf(
            "https://www.bbc.co.uk/news/rss.xml" to 4,
            "https://bbc.co.uk/sport/rss.xml" to 0,
            "https://npr.org/rss.xml" to 0,
        )
        val full = ContentFilter.feedTree(feeds, unread, totalUnread = 4, starredUnread = 1, hideEmpty = false, allLabel = "All", starredLabel = "Starred")
        assertEquals(listOf("", "starred", "folder:bbc.co.uk", "folder:npr.org"), full.map { it.id })
        assertEquals(4, full[0].unreadCount)
        assertEquals(1, full[1].unreadCount)
        assertEquals(4, full[2].unreadCount)
        assertEquals(2, full[2].children.size)

        val nonEmpty = ContentFilter.feedTree(feeds, unread, totalUnread = 4, starredUnread = 1, hideEmpty = true, allLabel = "All", starredLabel = "Starred")
        assertEquals(listOf("", "starred", "folder:bbc.co.uk"), nonEmpty.map { it.id })
        assertEquals(listOf("https://www.bbc.co.uk/news/rss.xml"), nonEmpty[2].children.map { it.id })
    }

    @Test
    fun matchesFolderHandlesAllStarredDirectAndHostFolder() {
        assertTrue(ContentFilter.matchesFolder("", "https://x.test/a", "f1"))
        assertTrue(ContentFilter.matchesFolder("starred", "https://x.test/a", "f1"))
        assertTrue(ContentFilter.matchesFolder("https://x.test/a", "https://x.test/a", "f1"))
        assertTrue(ContentFilter.matchesFolder("f1", "https://x.test/a", "f1"))
        assertTrue(ContentFilter.matchesFolder("folder:x.test", "https://www.x.test/a", "f1"))
        assertFalse(ContentFilter.matchesFolder("folder:y.test", "https://x.test/a", "f1"))
    }

    @Test
    fun booruTagTreeCountsPostsPerTagAndSortsDescending() {
        val posts = listOf(
            BooruPost("1", "sb", "1", "https://i/1.jpg", tags = listOf("sky", "blue", "sky")),
            BooruPost("2", "sb", "2", "https://i/2.jpg", tags = listOf("sky", "cat")),
            BooruPost("3", "sb", "3", "https://i/3.jpg", tags = listOf("cat")),
        )
        val tree = ContentFilter.booruTagTree(posts, starredIds = setOf("2"))
        assertEquals(listOf("", "starred", "cat", "sky", "blue"), tree.map { it.id })
        assertEquals(3, tree[0].unreadCount)
        assertEquals(1, tree[1].unreadCount)
        assertEquals(2, tree[2].unreadCount)
        assertEquals(2, tree[3].unreadCount)
        assertEquals(1, tree[4].unreadCount)
    }
}
