package org.aetherfeed.desktop.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import org.aetherfeed.shared.domain.Article

class UnreadIdsTest {
    private fun article(id: String): Article = Article(
        id = id,
        feedId = "f",
        title = id,
        url = "https://example.test/$id",
    )

    private val articles = listOf(article("a"), article("b"), article("c"))

    @Test
    fun excludesReadIds() {
        assertEquals(setOf("a", "c"), unreadIdsFor(articles, setOf("b")))
    }

    @Test
    fun emptyReadIdsGivesAllIds() {
        assertEquals(setOf("a", "b", "c"), unreadIdsFor(articles, emptySet()))
    }
}
