package org.aetherfeed.desktop.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import org.aetherfeed.shared.domain.Article

class DesktopArticleReaderTest {
    private fun article(summary: String?): Article = Article(
        id = "a1",
        feedId = "f1",
        title = "Title",
        url = "https://example.test/a",
        summary = summary,
    )

    @Test
    fun decodesEntitiesInBody() {
        assertEquals("Burnham's plan", readerBodyText(article("Burnham&#x27;s plan")))
    }

    @Test
    fun nullSummaryGivesEmptyBody() {
        assertEquals("", readerBodyText(article(null)))
    }

    @Test
    fun imageOnlySummaryGivesEmptyBody() {
        val summary = "<img src=\"https://imgs.xkcd.com/comics/x.jpg\" title=\"t\" alt=\"a\" />"
        assertEquals("", readerBodyText(article(summary)))
    }

    @Test
    fun articleNeighborsFindsPrevAndNextAtEdgesAndMiddle() {
        val list = listOf(
            article("a").copy(id = "1"),
            article("b").copy(id = "2"),
            article("c").copy(id = "3"),
        )
        assertEquals(null to "2", articleNeighbors(list, "1").let { it.first?.id to it.second?.id })
        assertEquals("1" to "3", articleNeighbors(list, "2").let { it.first?.id to it.second?.id })
        assertEquals("2" to null, articleNeighbors(list, "3").let { it.first?.id to it.second?.id })
        assertEquals(null to null, articleNeighbors(list, "missing").let { it.first?.id to it.second?.id })
    }
}
