package org.aetherfeed.app.booru

object BooruSources {
    val BOORU_SOURCES = listOf(
        BooruSource("safebooru", "https://safebooru.org", BooruSourceKind.Gelbooru),
        BooruSource("konachan", "https://konachan.net", BooruSourceKind.Generic, defaultTags = listOf("rating:safe"))
    )
}