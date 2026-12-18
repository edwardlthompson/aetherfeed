package org.aetherfeed.desktop.vault

import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.vault.InMemoryVaultKeychain

/**
 * Desktop-specific vault orchestration. 
 * Uses an in-memory stub until SQLDelight integration lands.
 */
class DesktopVaultManager(private val keychain: InMemoryVaultKeychain) {
    
    // A real implementation would use SQLDelight here. 
    // For now, we maintain a local cache of the domain models to simulate the vault load.
    private var cachedFeeds = mutableListOf<Feed>()
    private var cachedArticles = mutableListOf<Article>()
    private var cachedStars = mutableSetOf<String>()

    fun loadFeeds(): List<Feed> = cachedFeeds
    fun loadArticles(): List<Article> = cachedArticles
    fun loadStars(): Set<String> = cachedStars

    fun upsertFeed(feed: Feed) {
        cachedFeeds.removeIf { it.id == feed.id }
        cachedFeeds.add(feed)
    }

    fun upsertArticle(article: Article) {
        cachedArticles.removeIf { it.id == article.id }
        cachedArticles.add(article)
    }

    fun toggleStar(id: String) {
        if (cachedStars.contains(id)) cachedStars.remove(id) else cachedStars.add(id)
    }

    fun clearAll() {
        cachedFeeds.clear()
        cachedArticles.clear()
        cachedStars.clear()
    }
}
