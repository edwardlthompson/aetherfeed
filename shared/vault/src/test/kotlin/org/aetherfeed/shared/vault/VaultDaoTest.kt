package org.aetherfeed.shared.vault

import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Unit tests for the shared SQLDelight vault DAO. Runs on an in-memory
 * SQLite driver so no platform, encryption, or filesystem is required.
 */
class VaultDaoTest {

    private fun newDao(): VaultDao = VaultDao(VaultDatabase(VaultDatabaseDriver.inMemory()))

    private fun feed(id: String = "feed1", title: String = "Test Feed") = Feeds(
        id = id,
        title = title,
        url = "https://example.com/rss",
        kind = "NEWS",
        siteUrl = "https://example.com",
        updatedAt = 1_234_567_890L,
    )

    @Test
    fun insertAndRetrieveFeed() {
        val dao = newDao()
        dao.insertFeed(feed())
        val retrieved = dao.getFeedById("feed1")
        assertNotNull(retrieved)
        assertEquals("Test Feed", retrieved.title)
    }

    @Test
    fun updateFeed() {
        val dao = newDao()
        dao.insertFeed(feed())
        dao.updateFeed(feed(title = "New Title"))
        assertEquals("New Title", dao.getFeedById("feed1")?.title)
    }

    @Test
    fun deleteFeed() {
        val dao = newDao()
        dao.insertFeed(feed())
        dao.deleteFeed("feed1")
        assertNull(dao.getFeedById("feed1"))
    }

    @Test
    fun getAllFeedsOrdersByUpdatedAt() {
        val dao = newDao()
        dao.insertFeed(feed(id = "old", title = "Old").copy(updatedAt = 10L))
        dao.insertFeed(feed(id = "new", title = "New").copy(updatedAt = 99L))
        val ids = kotlinx.coroutines.runBlocking { dao.getAllFeeds().first() }.map { it.id }
        assertEquals(listOf("new", "old"), ids)
    }

    @Test
    fun insertRetrieveUpdateDeleteArticle() {
        val dao = newDao()
        val article = Articles(
            id = "article1",
            feedId = "feed1",
            title = "Test Article",
            url = "https://example.com/article",
            publishedAt = 1_234_567_890L,
            summary = "Summary",
            localPath = null,
            imageUrl = null,
        )
        dao.insertArticle(article)
        assertEquals("Test Article", dao.getArticleById("article1")?.title)
        assertEquals(1, dao.getArticlesByFeed("feed1").size)

        dao.updateArticle(article.copy(title = "Updated"))
        assertEquals("Updated", dao.getArticleById("article1")?.title)

        dao.deleteArticle("article1")
        assertNull(dao.getArticleById("article1"))
    }

    @Test
    fun insertRetrieveDeleteArticleBody() {
        val dao = newDao()
        dao.insertArticleBody(Article_bodies(id = "article1", body = "<p>hello</p>"))
        assertEquals("<p>hello</p>", dao.getArticleBody("article1")?.body)
        dao.deleteArticleBody("article1")
        assertNull(dao.getArticleBody("article1"))
    }

    @Test
    fun upsertReadState() {
        val dao = newDao()
        dao.upsertReadState(
            Read_states(
                targetId = "article1",
                module = "NEWS",
                status = "READ",
                updatedAt = 1_234_567_890L,
            ),
        )
        assertEquals("READ", dao.getReadState("article1")?.status)
        // Upsert repeats idempotently instead of failing.
        dao.upsertReadState(
            Read_states(targetId = "article1", module = "NEWS", status = "UNREAD", updatedAt = 2L),
        )
        assertEquals("UNREAD", dao.getReadState("article1")?.status)
        assertEquals(1, dao.getAllReadStates().size)
    }

    @Test
    fun insertDeleteStar() {
        val dao = newDao()
        dao.upsertStar(Stars(targetId = "article1", module = "NEWS", createdAt = 1L))
        assertNotNull(dao.getStar("article1"))
        dao.deleteStar("article1")
        assertNull(dao.getStar("article1"))
    }

    @Test
    fun insertRetrieveUpdateDeleteTag() {
        val dao = newDao()
        dao.insertTag(Tags(id = "tag1", name = "Technology"))
        assertEquals("Technology", dao.getTag("tag1")?.name)

        dao.updateTag(Tags(id = "tag1", name = "Science"))
        assertEquals("Science", dao.getTag("tag1")?.name)

        dao.deleteTag("tag1")
        assertNull(dao.getTag("tag1"))
    }

    @Test
    fun upsertPlayback() {
        val dao = newDao()
        dao.upsertPlayback(
            Playback(episodeId = "episode1", positionMs = 5_000L, durationMs = 30_000L, updatedAt = 1L),
        )
        assertEquals(5_000L, dao.getPlayback("episode1")?.positionMs)

        dao.upsertPlayback(
            Playback(episodeId = "episode1", positionMs = 9_000L, durationMs = 30_000L, updatedAt = 2L),
        )
        assertEquals(9_000L, dao.getPlayback("episode1")?.positionMs)
        assertEquals(1, dao.getAllPlayback().size)
    }

    @Test
    fun isolatedDatabasesDoNotShareState() {
        val a = newDao()
        val b = newDao()
        a.insertFeed(feed())
        assertNotNull(a.getFeedById("feed1"))
        assertNull(b.getFeedById("feed1"), "second in-memory DB must start empty")
    }
}