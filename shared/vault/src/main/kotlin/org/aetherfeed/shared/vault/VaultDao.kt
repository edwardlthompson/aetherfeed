package org.aetherfeed.shared.vault

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

/**
 * Shared vault DAO over the SQLDelight [VaultDatabase] generated from
 * `VaultDatabase.sq`. All 7 tables (feeds, articles, article_bodies,
 * read_states, stars, tags, playback) get insert/update/delete + query
 * accessors mirroring Room's `VaultDaos`, so Android, desktop, and web can
 * share one persistence contract.
 */
class VaultDao(private val database: VaultDatabase) {

    private val queries get() = database.vaultDatabaseQueries

    // --- Feeds -------------------------------------------------------------

    fun insertFeed(feed: Feeds) {
        queries.insertFeed(
            id = feed.id,
            title = feed.title,
            url = feed.url,
            kind = feed.kind,
            siteUrl = feed.siteUrl,
            updatedAt = feed.updatedAt,
        )
    }

    fun updateFeed(feed: Feeds) {
        queries.updateFeed(
            title = feed.title,
            url = feed.url,
            kind = feed.kind,
            siteUrl = feed.siteUrl,
            updatedAt = feed.updatedAt,
            id = feed.id,
        )
    }

    fun deleteFeed(id: String) = queries.deleteFeedById(id)

    fun getAllFeeds(): Flow<List<Feeds>> =
        queries.selectAllFeeds().asFlow().mapToList(Dispatchers.Default)

    fun getFeedById(id: String): Feeds? = queries.selectFeedById(id).executeAsOneOrNull()

    // --- Articles ----------------------------------------------------------

    fun insertArticle(article: Articles) {
        queries.insertArticle(
            id = article.id,
            feedId = article.feedId,
            title = article.title,
            url = article.url,
            publishedAt = article.publishedAt,
            summary = article.summary,
            localPath = article.localPath,
            imageUrl = article.imageUrl,
        )
    }

    fun updateArticle(article: Articles) {
        queries.updateArticle(
            feedId = article.feedId,
            title = article.title,
            url = article.url,
            publishedAt = article.publishedAt,
            summary = article.summary,
            localPath = article.localPath,
            imageUrl = article.imageUrl,
            id = article.id,
        )
    }

    fun deleteArticle(id: String) = queries.deleteArticleById(id)

    fun getArticlesByFeed(feedId: String): List<Articles> =
        queries.selectArticlesByFeed(feedId).executeAsList()

    fun getArticleById(id: String): Articles? = queries.selectArticleById(id).executeAsOneOrNull()

    // --- Article bodies ----------------------------------------------------

    fun insertArticleBody(body: Article_bodies) =
        queries.insertArticleBody(id = body.id, body = body.body)

    fun getArticleBody(id: String): Article_bodies? =
        queries.selectArticleBodyById(id).executeAsOneOrNull()

    fun deleteArticleBody(id: String) = queries.deleteArticleBodyById(id)

    // --- Read states -------------------------------------------------------

    fun upsertReadState(readState: Read_states) {
        queries.insertOrReplaceReadState(
            targetId = readState.targetId,
            module = readState.module,
            status = readState.status,
            updatedAt = readState.updatedAt,
        )
    }

    fun getReadState(targetId: String): Read_states? =
        queries.selectReadStateByTargetId(targetId).executeAsOneOrNull()

    fun getAllReadStates(): List<Read_states> = queries.selectAllReadStates().executeAsList()

    // --- Stars -------------------------------------------------------------

    fun upsertStar(star: Stars) {
        queries.insertOrReplaceStar(
            targetId = star.targetId,
            module = star.module,
            createdAt = star.createdAt,
        )
    }

    fun deleteStar(targetId: String) = queries.deleteStarByTargetId(targetId)

    fun getStar(targetId: String): Stars? = queries.selectStarByTargetId(targetId).executeAsOneOrNull()

    fun getAllStars(): Flow<List<Stars>> =
        queries.selectAllStars().asFlow().mapToList(Dispatchers.Default)

    // --- Tags ---------------------------------------------------------------

    fun insertTag(tag: Tags) = queries.insertTag(id = tag.id, name = tag.name)

    fun updateTag(tag: Tags) = queries.updateTag(name = tag.name, id = tag.id)

    fun deleteTag(id: String) = queries.deleteTagById(id)

    fun getTag(id: String): Tags? = queries.selectTagById(id).executeAsOneOrNull()

    // --- Playback -----------------------------------------------------------

    fun upsertPlayback(playback: Playback) {
        queries.insertOrReplacePlayback(
            episodeId = playback.episodeId,
            positionMs = playback.positionMs,
            durationMs = playback.durationMs,
            updatedAt = playback.updatedAt,
        )
    }

    fun getPlayback(episodeId: String): Playback? =
        queries.selectPlaybackByEpisodeId(episodeId).executeAsOneOrNull()

    fun getAllPlayback(): List<Playback> = queries.selectAllPlayback().executeAsList()

    // --- Tags ---------------------------------------------------------------

    fun getAllTags(): List<Tags> = queries.selectAllTags().executeAsList()
}