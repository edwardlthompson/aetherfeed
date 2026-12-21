package org.aetherfeed.desktop.vault

import org.aetherfeed.shared.domain.Article

/** Newest first, null as 0, ties in arrival order (list is stable). */
internal fun List<Article>.sortedNewestFirst(): List<Article> =
    this.withIndex().sortedWith(
        compareByDescending<IndexedValue<Article>> { it.value.publishedAt ?: 0L }
            .thenBy { it.index },
    ).map { it.value }

/**
 * Returns [articles] unchanged (same instance) when within [max]; otherwise drops the
 * oldest unstarred entries until the size fits. Starred articles are never dropped.
 */
internal fun trimmedArticles(articles: List<Article>, max: Int, stars: Set<String>): List<Article> {
    if (articles.size <= max) return articles
    val excess = articles.size - max
    val victims = articles.sortedNewestFirst().asReversed()
        .filterNot { it.id in stars }
        .take(excess)
        .map { it.id }
        .toSet()
    if (victims.isEmpty()) return articles
    return articles.filterNot { it.id in victims }
}
