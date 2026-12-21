package org.aetherfeed.shared.domain.booru

import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.net.TextFetch
import org.aetherfeed.shared.domain.net.TextFetcher

sealed interface BooruFetch {
    class Ok(val posts: List<BooruPost>) : BooruFetch
    data class Failed(val reason: String) : BooruFetch
}

/** One booru client built on the shared [TextFetcher]; no Android imports. */
object BooruClient {

    fun search(
        source: BooruSource,
        query: BooruSearchQuery = BooruSearchQuery(emptyList(), 1, 20),
    ): BooruFetch {
        val url = BooruParsers.searchUrl(source, query)
        return when (val fetched = TextFetcher.fetch(url)) {
            is TextFetch.Failed -> BooruFetch.Failed(fetched.reason)
            is TextFetch.Ok -> {
                val body = fetched.text
                if (body.isBlank()) return BooruFetch.Ok(emptyList())
                val trimmed = body.trim()
                if (!trimmed.startsWith("[") && !trimmed.startsWith("{")) {
                    return BooruFetch.Failed("unexpected response")
                }
                val posts = if (source.kind == BooruSourceKind.Danbooru) {
                    BooruParsers.parseDanbooru(trimmed, source.id)
                } else {
                    BooruParsers.parseGeneric(trimmed, source.id)
                }
                BooruFetch.Ok(posts)
            }
        }
    }
}
