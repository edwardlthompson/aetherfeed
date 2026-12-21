package org.aetherfeed.desktop.vault

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.vault.InMemoryVaultKeychain

/**
 * Desktop vault orchestration. All four collections are guarded by [lock]; when
 * a [file] is set every mutation is written behind by [DebouncedFlusher] 300 ms
 * later, and [flush] can be called explicitly (also from a shutdown hook).
 */
class DesktopVaultManager(
    private val keychain: InMemoryVaultKeychain,
    private val file: File? = null,
) {
    companion object {
        const val MAX_ARTICLES = 1000
        private const val FLUSH_DELAY_MS = 300L
    }

    private val lock = Any()
    private val feeds = mutableListOf<Feed>()
    private val articles = mutableListOf<Article>()
    private val stars = mutableSetOf<String>()
    private val read = mutableSetOf<String>()

    private var dirty = false
    private val flusher = DebouncedFlusher(FLUSH_DELAY_MS) { flush() }

    private val _refreshCount = MutableStateFlow(0)
    val refreshCount: StateFlow<Int> = _refreshCount.asStateFlow()

    init {
        if (file != null) {
            val snapshot = DesktopVaultFile.load(file)
            synchronized(lock) {
                feeds.addAll(snapshot.feeds)
                articles.addAll(snapshot.articles)
                stars.addAll(snapshot.stars)
                read.addAll(snapshot.read)
            }
        }
    }

    fun loadFeeds(): List<Feed> = synchronized(lock) { feeds.toList() }

    fun loadArticles(): List<Article> = synchronized(lock) { articles.sortedNewestFirst() }

    fun loadStars(): Set<String> = synchronized(lock) { stars.toMutableSet() }

    fun loadRead(): Set<String> = synchronized(lock) { read.toSet() }

    fun getRefreshCount(): Int = _refreshCount.value

    fun upsertFeed(feed: Feed) {
        synchronized(lock) {
            val index = feeds.indexOfFirst { it.id == feed.id }
            if (index >= 0) feeds[index] = feed else feeds.add(feed)
            dirty = true
        }
        scheduleFlush()
    }

    fun upsertArticle(article: Article) {
        synchronized(lock) {
            val index = articles.indexOfFirst { it.id == article.id }
            if (index >= 0) articles[index] = article else articles.add(article)
            trimArticlesLocked()
            dirty = true
        }
        scheduleFlush()
    }

    fun toggleStar(id: String) {
        synchronized(lock) {
            if (!stars.remove(id)) stars.add(id)
            dirty = true
        }
        scheduleFlush()
    }

    fun markRead(id: String) {
        synchronized(lock) {
            read.add(id)
            dirty = true
        }
        scheduleFlush()
    }

    fun clearAll() {
        synchronized(lock) {
            feeds.clear()
            articles.clear()
            stars.clear()
            read.clear()
            dirty = true
        }
        scheduleFlush()
    }

    /** Write the current snapshot to disk. Safe to call from any thread. */
    fun flush() {
        val target = file ?: return
        val snapshot = synchronized(lock) {
            if (!dirty) return
            dirty = false
            VaultSnapshot(feeds.toList(), articles.sortedNewestFirst(), stars.toSet(), read.toSet())
        }
        if (!DesktopVaultFile.save(target, snapshot)) {
            synchronized(lock) { dirty = true }
        }
    }

    /** Flush and stop the daemon scheduler. */
    fun close() {
        flush()
        flusher.shutdown()
    }

    internal fun incrementRefreshCount() {
        _refreshCount.value++
    }

    private fun scheduleFlush() {
        if (file == null) return
        flusher.schedule()
    }

    private fun trimArticlesLocked() {
        val keep = trimmedArticles(articles, MAX_ARTICLES, stars)
        if (keep === articles) return
        articles.clear()
        articles.addAll(keep)
    }
}
