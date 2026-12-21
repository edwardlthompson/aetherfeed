package org.aetherfeed.app.booru

import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.shared.domain.booru.BooruParsers

class DanbooruAdapter : BooruAdapter {
    override fun mapPosts(rawJson: String, sourceId: String): List<BooruPost> =
        BooruParsers.parseDanbooru(rawJson, sourceId)

    fun mapPosts(bytes: ByteArray, sourceId: String): List<BooruPost> =
        BooruParsers.parseDanbooru(bytes.decodeToString(), sourceId)

    companion object {
        fun searchUrl(baseUrl: String, query: BooruSearchQuery): String =
            BooruParsers.searchUrl(
                BooruSource(
                    id = "",
                    baseUrl = baseUrl,
                    kind = BooruSourceKind.Danbooru,
                    defaultTags = emptyList(),
                ),
                query,
            )
    }
}
