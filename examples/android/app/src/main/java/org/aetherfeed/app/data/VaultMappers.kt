package org.aetherfeed.app.data

import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.app.domain.ModuleKind
import org.aetherfeed.app.domain.PlaybackPosition
import org.aetherfeed.app.domain.ReadState
import org.aetherfeed.app.domain.ReadStatus
import org.aetherfeed.app.domain.Star
import org.aetherfeed.app.domain.Tag

// ─── Conversions: SQLDelight generated → Android domain ───────────────

internal fun org.aetherfeed.shared.vault.Feeds.toVaultDomain(): Feed = Feed(
    id = id,
    title = title,
    url = url,
    kind = moduleStringToKind(kind),
    siteUrl = siteUrl,
    updatedAt = updatedAt,
)

internal fun Feed.toVaultEntity(): org.aetherfeed.shared.vault.Feeds = org.aetherfeed.shared.vault.Feeds(
    id = id,
    title = title,
    url = url,
    kind = kind.name.lowercase(),
    siteUrl = siteUrl,
    updatedAt = updatedAt,
)

internal fun org.aetherfeed.shared.vault.Articles.toVaultDomain(): Article = Article(
    id = id,
    feedId = feedId,
    title = title,
    url = url,
    publishedAt = publishedAt,
    summary = summary,
    localPath = localPath,
    imageUrl = imageUrl,
)

internal fun Article.toVaultEntity(): org.aetherfeed.shared.vault.Articles = org.aetherfeed.shared.vault.Articles(
    id = id,
    feedId = feedId,
    title = title,
    url = url,
    publishedAt = publishedAt,
    summary = summary,
    localPath = localPath,
    imageUrl = imageUrl,
)

internal fun org.aetherfeed.shared.vault.Read_states.toVaultDomain(): ReadState = ReadState(
    targetId = targetId,
    module = moduleStringToKind(module),
    status = readStatusStringToStatus(status),
    updatedAt = updatedAt,
)

internal fun ReadState.toVaultEntity(): org.aetherfeed.shared.vault.Read_states = org.aetherfeed.shared.vault.Read_states(
    targetId = targetId,
    module = module.name.lowercase(),
    status = status.name.lowercase(),
    updatedAt = updatedAt,
)

internal fun org.aetherfeed.shared.vault.Stars.toVaultDomain(): Star = Star(
    targetId = targetId,
    module = moduleStringToKind(module),
    createdAt = createdAt,
)

internal fun Star.toVaultEntity(): org.aetherfeed.shared.vault.Stars = org.aetherfeed.shared.vault.Stars(
    targetId = targetId,
    module = module.name.lowercase(),
    createdAt = createdAt,
)

internal fun org.aetherfeed.shared.vault.Tags.toVaultDomain(): Tag = Tag(
    id = id,
    name = name,
)

internal fun org.aetherfeed.shared.vault.Playback.toVaultDomain(): PlaybackPosition = PlaybackPosition(
    episodeId = episodeId,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt,
)

internal fun PlaybackPosition.toVaultEntity(): org.aetherfeed.shared.vault.Playback = org.aetherfeed.shared.vault.Playback(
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
