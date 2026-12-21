package org.aetherfeed.app.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.domain.ModuleKind
import org.aetherfeed.app.domain.PlaybackPosition
import org.aetherfeed.app.domain.ReadState
import org.aetherfeed.app.domain.Star
import org.aetherfeed.app.domain.Tag
import org.aetherfeed.app.domain.totalUnread
import org.aetherfeed.app.di.IoDispatcher
import org.aetherfeed.app.sync.FeedChangeNotifier
import org.aetherfeed.shared.vault.VaultDao
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SQLDelight-based [LibraryRepository] for Android.
 * Bridges [VaultDao] generated types to the Android domain model,
 * keeping the Room layer as a transitional fallback until parity gates pass.
 */
@Singleton
class VaultLibraryRepository
@Inject
constructor(
    private val vaultDao: VaultDao,
    private val feedChangeNotifier: FeedChangeNotifier,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LibraryRepository {

    override suspend fun feeds(): List<Feed> = withContext(ioDispatcher) {
        vaultDao.getAllFeeds().first().map { it.toVaultDomain() }
    }

    override suspend fun upsertFeed(feed: Feed) = withContext(ioDispatcher) {
        val entity = feed.toVaultEntity()
        vaultDao.getFeedById(feed.id)?.let { vaultDao.updateFeed(entity) }
            ?: vaultDao.insertFeed(entity)
        if (feed.kind == ModuleKind.News || feed.kind == ModuleKind.Podcast || feed.kind == ModuleKind.Booru) {
            feedChangeNotifier.notifyChanged()
        }
    }

    override suspend fun deleteFeed(id: String) = withContext(ioDispatcher) {
        vaultDao.deleteFeed(id)
        feedChangeNotifier.notifyChanged()
    }

    override suspend fun articles(feedId: String?): List<Article> = withContext(ioDispatcher) {
        if (feedId != null) {
            vaultDao.getArticlesByFeed(feedId).map { it.toVaultDomain() }
        } else {
            vaultDao.getAllFeeds().first().flatMap { feed ->
                vaultDao.getArticlesByFeed(feed.id).map { it.toVaultDomain() }
            }
        }
    }

    override suspend fun upsertArticle(article: Article) = withContext(ioDispatcher) {
        vaultDao.getArticleById(article.id)?.let { vaultDao.updateArticle(article.toVaultEntity()) }
            ?: vaultDao.insertArticle(article.toVaultEntity())
    }

    override suspend fun articleBody(id: String): String? = withContext(ioDispatcher) {
        vaultDao.getArticleBody(id)?.body
    }

    override suspend fun cacheArticleBody(id: String, body: String) {
        withContext(ioDispatcher) {
            vaultDao.getArticleBody(id)?.let {
                vaultDao.deleteArticleBody(id)
            }
            vaultDao.insertArticleBody(
                org.aetherfeed.shared.vault.Article_bodies(id, body)
            )
        }
    }

    override suspend fun readState(targetId: String): ReadState? = withContext(ioDispatcher) {
        vaultDao.getReadState(targetId)?.toVaultDomain()
    }

    override suspend fun readStates(): List<ReadState> = withContext(ioDispatcher) {
        vaultDao.getAllReadStates().map { it.toVaultDomain() }
    }

    override suspend fun upsertReadState(state: ReadState) = withContext(ioDispatcher) {
        vaultDao.upsertReadState(state.toVaultEntity())
    }

    override suspend fun stars(): List<Star> = withContext(ioDispatcher) {
        vaultDao.getAllStars().first().map { it.toVaultDomain() }
    }

    override suspend fun upsertStar(star: Star) = withContext(ioDispatcher) {
        vaultDao.upsertStar(star.toVaultEntity())
    }

    override suspend fun removeStar(targetId: String) {
        withContext(ioDispatcher) {
            vaultDao.deleteStar(targetId)
        }
    }

    override suspend fun tags(): List<Tag> = withContext(ioDispatcher) {
        vaultDao.getAllTags().map { it.toVaultDomain() }
    }

    override suspend fun unreadCount(): Int = withContext(ioDispatcher) {
        totalUnread(readStates())
    }

    override suspend fun playback(episodeId: String): PlaybackPosition? = withContext(ioDispatcher) {
        vaultDao.getPlayback(episodeId)?.toVaultDomain()
    }

    override suspend fun playbackAll(): List<PlaybackPosition> = withContext(ioDispatcher) {
        vaultDao.getAllPlayback().map { it.toVaultDomain() }
    }

    override suspend fun upsertPlayback(position: PlaybackPosition) = withContext(ioDispatcher) {
        vaultDao.upsertPlayback(position.toVaultEntity())
    }

}
