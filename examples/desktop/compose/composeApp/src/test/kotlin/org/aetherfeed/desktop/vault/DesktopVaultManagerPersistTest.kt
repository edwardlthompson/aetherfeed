package org.aetherfeed.desktop.vault

import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.vault.InMemoryVaultKeychain

class DesktopVaultManagerPersistTest {
    private fun <T> withTempDir(block: (Path) -> T): T {
        val dir = Files.createTempDirectory("aetherfeed-vault-persist-")
        return try {
            block(dir)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    private fun manager(file: File? = null) = DesktopVaultManager(InMemoryVaultKeychain(), file)

    private fun feed(id: String, title: String = "Feed $id") = Feed(
        id = id,
        title = title,
        url = "https://example.com/$id",
        kind = ModuleKind.News,
        updatedAt = 0L,
    )

    private fun article(id: String, publishedAt: Long?, title: String = "Article $id") = Article(
        id = id,
        feedId = "f1",
        title = title,
        url = "https://example.com/$id",
        publishedAt = publishedAt,
    )

    @Test
    fun filelessManagerSortsArticlesNewestFirst() {
        val m = manager()
        m.upsertArticle(article("b", 200L))
        m.upsertArticle(article("c", null))
        m.upsertArticle(article("a", 300L))
        assertEquals(listOf("a", "b", "c"), m.loadArticles().map { it.id })
        assertEquals(setOf(300L, 200L, null), m.loadArticles().map { it.publishedAt }.toSet())
    }

    @Test
    fun reUpsertKeepsArrivalPositionAndUpdatesTitle() {
        val m = manager()
        m.upsertArticle(article("old", 100L, "First"))
        m.upsertArticle(article("mid", 200L))
        m.upsertArticle(article("new", 300L))
        m.upsertArticle(article("old", 100L, "Renamed"))
        assertEquals(listOf("new", "mid", "old"), m.loadArticles().map { it.id })
        assertEquals("Renamed", m.loadArticles().last().title)
    }

    @Test
    fun reUpsertFeedKeepsItsPlace() {
        val m = manager()
        m.upsertFeed(feed("A", "Feed A"))
        m.upsertFeed(feed("B", "Feed B"))
        m.upsertFeed(feed("A", "Feed A renamed"))
        assertEquals(listOf("A", "B"), m.loadFeeds().map { it.id })
        assertEquals("Feed A renamed", m.loadFeeds()[0].title)
    }

    @Test
    fun roundTripThroughFile() = withTempDir { dir ->
        val file = dir.resolve("vault.txt").toFile()
        val first = manager(file)
        first.upsertFeed(feed("f1"))
        first.upsertArticle(article("a1", 10L))
        first.toggleStar("a1")
        first.markRead("a1")
        first.flush()
        first.close()
        val second = manager(file)
        assertEquals(first.loadFeeds(), second.loadFeeds())
        assertEquals(first.loadArticles(), second.loadArticles())
        assertEquals(setOf("a1"), second.loadStars())
        assertEquals(setOf("a1"), second.loadRead())
        second.close()
    }

    @Test
    fun writeBehindFlushesWithoutExplicitCall() = withTempDir { dir ->
        val file = dir.resolve("vault.txt").toFile()
        val m = manager(file)
        m.upsertFeed(feed("f1"))
        val deadline = System.currentTimeMillis() + 3000L
        var observed = VaultSnapshot()
        while (System.currentTimeMillis() < deadline) {
            observed = DesktopVaultFile.load(file)
            if (observed.feeds.isNotEmpty()) break
            Thread.sleep(50L)
        }
        assertTrue(observed.feeds.isNotEmpty(), "write-behind never saved within 3 seconds")
        assertEquals("f1", observed.feeds[0].id)
        m.close()
    }

    @Test
    fun clearAllThenFlushWritesEmptySnapshot() = withTempDir { dir ->
        val file = dir.resolve("vault.txt").toFile()
        val m = manager(file)
        m.upsertFeed(feed("f1"))
        m.upsertArticle(article("a1", 5L))
        m.toggleStar("a1")
        m.markRead("a1")
        m.flush()
        m.clearAll()
        m.flush()
        assertEquals(VaultSnapshot(), DesktopVaultFile.load(file))
        assertEquals(DesktopVaultFile.encode(VaultSnapshot()), String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))
        m.close()
    }

    @Test
    fun corruptFileStartsEmptyAndStillWorks() = withTempDir { dir ->
        val file = dir.resolve("vault.txt").toFile()
        Files.write(file.toPath(), "this is not a vault\n".toByteArray(StandardCharsets.UTF_8))
        val m = manager(file)
        assertTrue(m.loadFeeds().isEmpty())
        assertTrue(m.loadArticles().isEmpty())
        m.upsertFeed(feed("f1"))
        m.flush()
        assertEquals("f1", manager(file).loadFeeds().single().id)
        m.close()
    }

    @Test
    fun loadStarsReturnsACopy() {
        val m = manager()
        m.toggleStar("a1")
        val copy = m.loadStars() as? MutableSet<String>
        copy?.add("x")
        assertEquals(setOf("a1"), m.loadStars())
        assertFalse(m.loadStars().contains("x"))
    }

    @Test
    fun concurrentWritersAndReadersDoNotThrowAndKeepEverything() {
        val m = manager()
        val pool = Executors.newFixedThreadPool(5)
        val error = AtomicReference<Throwable?>(null)
        try {
            val futures = (0 until 4).map { writer ->
                pool.submit {
                    try {
                        repeat(200) { i -> m.upsertArticle(article("w${writer}_$i", (writer * 200 + i).toLong())) }
                    } catch (t: Throwable) { error.compareAndSet(null, t) }
                }
            }
            val reader = pool.submit {
                try {
                    repeat(400) { m.loadArticles(); m.loadFeeds() }
                } catch (t: Throwable) { error.compareAndSet(null, t) }
            }
            futures.forEach { it.get(10, TimeUnit.SECONDS) }
            reader.get(10, TimeUnit.SECONDS)
            error.get()?.let { throw it }
            assertEquals(800, m.loadArticles().size)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun capDropsFiveOldestUnstarredArticles() {
        val m = manager()
        repeat(1005) { i -> m.upsertArticle(article("a$i", i.toLong())) }
        assertEquals(DesktopVaultManager.MAX_ARTICLES, m.loadArticles().size)
        val ids = m.loadArticles().map { it.id }.toSet()
        repeat(5) { i -> assertFalse(ids.contains("a$i"), "oldest a$i should be gone") }
        assertTrue(ids.contains("a5"))
        assertTrue(ids.contains("a1004"))
    }

    @Test
    fun starredOldestSurvivesCapAndOldestUnstarredGoInstead() {
        val m = manager()
        m.toggleStar("a0")
        repeat(1005) { i -> m.upsertArticle(article("a$i", i.toLong())) }
        val ids = m.loadArticles().map { it.id }.toSet()
        assertEquals(DesktopVaultManager.MAX_ARTICLES, ids.size)
        assertTrue(ids.contains("a0"), "starred oldest must stay")
        assertTrue(ids.contains("a6"))
        repeat(5) { i -> assertFalse(ids.contains("a${i + 1}"), "a${i + 1} should be gone") }
    }

    @Test
    fun failedSaveDoesNotThrowAndManagerKeepsWorking() = withTempDir { dir ->
        val blocker = dir.resolve("blocker").toFile()
        Files.write(blocker.toPath(), byteArrayOf(1))
        val target = File(blocker, "vault.txt")
        val m = manager(target)
        m.upsertFeed(feed("f1"))
        m.flush()
        assertEquals(listOf("f1"), m.loadFeeds().map { it.id })
        m.upsertArticle(article("a1", 1L))
        m.flush()
        assertEquals(listOf("a1"), m.loadArticles().map { it.id })
        m.close()
    }
}
