package org.aetherfeed.app.news

import org.aetherfeed.shared.domain.net.TextFetch
import org.aetherfeed.shared.domain.net.TextFetcher

object ArticleFetch {
    fun html(url: String): String? {
        if (!ArticleImages.isHttpUrl(url)) return null
        return when (val fetched = TextFetcher.fetch(url)) {
            is TextFetch.Ok -> fetched.text
            is TextFetch.Failed -> null
        }
    }
}
