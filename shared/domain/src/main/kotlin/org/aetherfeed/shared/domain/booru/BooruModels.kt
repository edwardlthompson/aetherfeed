package org.aetherfeed.shared.domain.booru

enum class BooruSourceKind { Danbooru, Gelbooru, Generic }

data class BooruSource(
    val id: String,
    val baseUrl: String,
    val kind: BooruSourceKind,
    val defaultTags: List<String> = emptyList(),
)

data class BooruSearchQuery(
    val tags: List<String>,
    val page: Int = 1,
    val limit: Int = 40,
)

object BooruSources {
    val ALL: List<BooruSource> = listOf(
        BooruSource("safebooru", "https://safebooru.org", BooruSourceKind.Gelbooru),
        BooruSource(
            "konachan",
            "https://konachan.net",
            BooruSourceKind.Generic,
            defaultTags = listOf("rating:safe"),
        ),
    )
}
