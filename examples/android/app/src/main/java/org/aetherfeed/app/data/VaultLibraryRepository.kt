package org.aetherfeed.app.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.domain.ModuleKind
import org.aetherfeed.app.domain.PlaybackPosition
import org.aetherfeed.app.domain.ReadState
import org.aetherfeed.app.domain.ReadStatus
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
        vaultDao.getAllFeeds().first().map { it.toDomain() }
    }

    override suspend fun upsertFeed(feed: Feed) = withContext(ioDispatcher) {
        val entity = feed.toEntity()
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
            vaultDao.getArticlesByFeed(feedId).map { it.toDomain() }
        } else {
            vaultDao.getAllFeeds().first().flatMap { feed ->
                vaultDao.getArticlesByFeed(feed.id).map { it.toDomain() }
            }
        }
    }

    override suspend fun upsertArticle(article: Article) = withContext(ioDispatcher) {
        vaultDao.getArticleById(article.id)?.let { vaultDao.updateArticle(article.toEntity()) }
            ?: vaultDao.insertArticle(article.toEntity())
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
        vaultDao.getReadState(targetId)?.toDomain()
    }

    override suspend fun readStates(): List<ReadState> = withContext(ioDispatcher) {
        vaultDao.getAllReadStates().map { it.toDomain() }
    }

    override suspend fun upsertReadState(state: ReadState) = withContext(ioDispatcher) {
        vaultDao.upsertReadState(state.toEntity())
    }

    override suspend fun stars(): List<Star> = withContext(ioDispatcher) {
        vaultDao.getAllStars().first().map { it.toDomain() }
    }

    override suspend fun upsertStar(star: Star) = withContext(ioDispatcher) {
        vaultDao.upsertStar(star.toEntity())
    }

    override suspend fun removeStar(targetId: String) {
        withContext(ioDispatcher) {
            vaultDao.deleteStar(targetId)
        }
    }

    override suspend fun tags(): List<Tag> = withContext(ioDispatcher) {
        vaultDao.getAllTags().map { it.toDomain() }
    }

    override suspend fun unreadCount(): Int = withContext(ioDispatcher) {
        totalUnread(readStates())
    }

    override suspend fun playback(episodeId: String): PlaybackPosition? = withContext(ioDispatcher) {
        vaultDao.getPlayback(episodeId)?.toDomain()
    }

    override suspend fun playbackAll(): List<PlaybackPosition> = withContext(ioDispatcher) {
        vaultDao.getAllPlayback().map { it.toDomain() }
    }

    override suspend fun upsertPlayback(position: PlaybackPosition) = withContext(ioDispatcher) {
        vaultDao.upsertPlayback(position.toEntity())
    }

    // ─── Conversions: SQLDelight generated → Android domain ───────────────

    private fun org.aetherfeed.shared.vault.Feeds.toDomain(): Feed = Feed(
        id = id,
        title = title,
        url = url,
        kind = moduleStringToKind(kind),
        siteUrl = siteUrl,
        updatedAt = updatedAt,
    )

    private fun Feed.toEntity(): org.aetherfeed.shared.vault.Feeds = org.aetherfeed.shared.vault.Feeds(
        id = id,
        title = title,
        url = url,
        kind = kind.name.lowercase(),
        siteUrl = siteUrl,
        updatedAt = updatedAt,
    )

    private fun org.aetherfeed.shared.vault.Articles.toDomain(): Article = Article(
        id = id,
        feedId = feedId,
        title = title,
        url = url,
        publishedAt = publishedAt,
        summary = summary,
        localPath = localPath,
    )

    private fun Article.toEntity(): org.aetherfeed.shared.vault.Articles = org.aetherfeed.shared.vault.Articles(
        id = id,
        feedId = feedId,
        title = title,
        url = url,
        publishedAt = publishedAt,
        summary = summary,
        localPath = localPath,
    )

    private fun org.aetherfeed.shared.vault.Read_states.toDomain(): ReadState = ReadState(
        targetId = targetId,
        module = moduleStringToKind(module),
        status = readStatusStringToStatus(status),
        updatedAt = updatedAt,
    )

    private fun ReadState.toEntity(): org.aetherfeed.shared.vault.Read_states = org.aetherfeed.shared.vault.Read_states(
        targetId = targetId,
        module = module.name.lowercase(),
        status = status.name.lowercase(),
        updatedAt = updatedAt,
    )

    private fun org.aetherfeed.shared.vault.Stars.toDomain(): Star = Star(
        targetId = targetId,
        module = moduleStringToKind(module),
        createdAt = createdAt,
    )

    private fun Star.toEntity(): org.aetherfeed.shared.vault.Stars = org.aetherfeed.shared.vault.Stars(
        targetId = targetId,
        module = module.name.lowercase(),
        createdAt = createdAt,
    )

    private fun org.aetherfeed.shared.vault.Tags.toDomain(): Tag = Tag(
        id = id,
        name = name,
    )

    private fun org.aetherfeed.shared.vault.Playback.toDomain(): PlaybackPosition = PlaybackPosition(
        episodeId = episodeId,
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = updatedAt,
    )

    private fun PlaybackPosition.toEntity(): org.aetherfeed.shared.vault.Playback = org.aetherfeed.shared.vault.Playback(
        episodeId = episodeId,
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = updatedAt,
    )

    // ─── Enum helpers ─────────────────────────────────────────────────────

    private fun moduleStringToKind(s: String): ModuleKind =
        ModuleKind.entries.find { it.name.equals(s, ignoreCase = true) }
            ?: ModuleKind.News

    private fun readStatusStringToStatus(s: String): ReadStatus =
        when (s.lowercase()) {
            "in_progress" -> ReadStatus.InProgress
            "read" -> ReadStatus.Read
            else -> ReadStatus.Unread
        }
}
