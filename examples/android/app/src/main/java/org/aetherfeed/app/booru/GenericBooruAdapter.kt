package org.aetherfeed.app.booru

import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.shared.domain.booru.BooruParsers

class GenericBooruAdapter : BooruAdapter {
    override fun mapPosts(rawJson: String, sourceId: String): List<BooruPost> =
        BooruParsers.parseGeneric(rawJson, sourceId)

    companion object {
        fun gelbooruSearchUrl(baseUrl: String, query: BooruSearchQuery): String =
            BooruParsers.searchUrl(
                BooruSource(
                    id = "",
                    baseUrl = baseUrl,
                    kind = BooruSourceKind.Gelbooru,
                    defaultTags = emptyList(),
                ),
                query,
            )

        fun moebooruSearchUrl(baseUrl: String, query: BooruSearchQuery): String =
            BooruParsers.searchUrl(
                BooruSource(
                    id = "",
                    baseUrl = baseUrl,
                    kind = BooruSourceKind.Generic,
                    defaultTags = emptyList(),
                ),
                query,
            )
    }
}
