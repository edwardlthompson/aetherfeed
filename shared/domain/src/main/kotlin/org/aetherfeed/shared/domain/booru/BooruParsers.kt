package org.aetherfeed.shared.domain.booru

import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.media.ImageUrls
import org.aetherfeed.shared.domain.news.JsonValue
import org.aetherfeed.shared.domain.news.NewsParseError

/**
 * Shared, dependency-free booru JSON parsers and search-URL builders.
 *
 * Uses the JSON reader already present in [org.aetherfeed.shared.domain.news.FeedParsers]
 * (JsonValue), so no new library is added. A JSON null, a number where text is
 * expected, or an object counts as missing: text is never coerced from numbers.
 */
object BooruParsers {

    fun parseGeneric(json: String, sourceId: String): List<BooruPost> =
        parse(json, sourceId, danbooru = false)

    fun parseDanbooru(json: String, sourceId: String): List<BooruPost> =
        parse(json, sourceId, danbooru = true)

    private fun parse(json: String, sourceId: String, danbooru: Boolean): List<BooruPost> {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = try {
            JsonValue.parse(trimmed)
        } catch (_: NewsParseError) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        val items: List<Any?> = when (root) {
            is List<*> -> root
            is Map<*, *> -> {
                val posts = root["posts"]
                val post = root["post"]
                when {
                    posts is List<*> -> posts
                    post is List<*> -> post
                    else -> listOf(root)
                }
            }
            else -> return emptyList()
        }
        return items.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            if (danbooru) mapDanbooru(obj, sourceId) else mapGeneric(obj, sourceId)
        }
    }

    private fun mapGeneric(item: Map<*, *>, sourceId: String): BooruPost? {
        val remoteId = remoteIdOf(item["id"]) ?: return null
        val rawFile = item.text("file_url") ?: return null
        val fileUrl = resolve(rawFile)
        val previewUrl = item.text("preview_url")?.let { resolve(it) }
        val sampleUrl = item.text("sample_url")
            ?.takeIf { it != rawFile }
            ?.let { resolve(it) }
            ?.takeIf { it != fileUrl }
        return BooruPost(
            id = "$sourceId:$remoteId",
            sourceId = sourceId,
            remoteId = remoteId,
            fileUrl = fileUrl,
            previewUrl = previewUrl,
            tags = tagsOf(item.text("tags")),
            sampleUrl = sampleUrl,
        )
    }

    private fun mapDanbooru(item: Map<*, *>, sourceId: String): BooruPost? {
        val remoteId = remoteIdOf(item["id"]) ?: return null
        val rawFile = item.text("file_url") ?: item.text("large_file_url") ?: return null
        val rawLarge = item.text("large_file_url")
        val rawPreview = item.text("preview_file_url") ?: item.text("preview_url")
        val fileUrl = resolve(rawFile)
        val sampleUrl = rawLarge
            ?.takeIf { it != rawFile }
            ?.let { resolve(it) }
            ?.takeIf { it != fileUrl }
        return BooruPost(
            id = "$sourceId:$remoteId",
            sourceId = sourceId,
            remoteId = remoteId,
            fileUrl = fileUrl,
            previewUrl = rawPreview?.let { resolve(it) },
            tags = tagsOf(item.text("tag_string") ?: item.text("tags")),
            sampleUrl = sampleUrl,
        )
    }

    private fun Map<*, *>.text(key: String): String? =
        (this[key] as? String)?.trim()?.ifBlank { null }

    private fun remoteIdOf(raw: Any?): String? = when (raw) {
        is Long -> raw.toString()
        is Int -> raw.toString()
        is Double -> if (raw.isFinite() && raw % 1.0 == 0.0) raw.toLong().toString() else null
        is String -> raw.trim().ifBlank { null }
        else -> null
    }

    private fun tagsOf(raw: String?): List<String> =
        raw?.split(' ')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun resolve(raw: String): String = ImageUrls.resolve(raw) ?: raw

    fun searchUrl(source: BooruSource, query: BooruSearchQuery): String {
        val tags = (source.defaultTags + query.tags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val tagsPart = tags.joinToString("+")
        return when (source.kind) {
            BooruSourceKind.Gelbooru -> {
                val pid = (query.page - 1).coerceAtLeast(0)
                val tail = if (tags.isEmpty()) "" else "&tags=$tagsPart"
                "${source.baseUrl}/index.php?page=dapi&s=post&q=index&json=1&limit=${query.limit}&pid=$pid$tail"
            }
            BooruSourceKind.Generic -> {
                val tail = if (tags.isEmpty()) "" else "&tags=$tagsPart"
                "${source.baseUrl}/post.json?limit=${query.limit}&page=${query.page}$tail"
            }
            BooruSourceKind.Danbooru -> {
                val root = source.baseUrl.trimEnd('/')
                val parts = buildList {
                    if (tags.isNotEmpty()) add("tags=$tagsPart")
                    add("page=${query.page}")
                    add("limit=${query.limit}")
                }
                "$root/posts.json?${parts.joinToString("&")}"
            }
        }
    }
}
