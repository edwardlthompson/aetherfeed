package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val P1 =
    "The first real paragraph of this report carries enough words and detail to pass any length threshold we use."
private const val P2 =
    "The second real paragraph continues the same story with more context, numbers and a few quotable sentences."
private const val P3 =
    "The third real paragraph wraps the report up with a conclusion that readers on every screen can follow."
private const val SUMMARY_SHORT = "A short feed summary."

class ReaderDisplayTest {

    private val base = "https://news.test/story/1"

    private fun pageWithArticle(): String =
        "<html><head><title>Site title</title></head><body>" +
            "<article><h1>The real headline</h1>" +
            "<p>$P1</p><h2>A section heading</h2><p>$P2</p>" +
            "<figure><img src=\"/up/a.jpg\"/><figcaption>A caption for the photo</figcaption></figure>" +
            "<p>$P3</p></article></body></html>"

    private fun pageWithOnlyDivText(): String =
        "<html><body><article><div>This article element holds only div text and no paragraphs at all, " +
            "so the extractor must fall back to the summary instead of showing nothing useful here.</div>" +
            "</article></body></html>"

    @Test
    fun aPageWithArticleTextWinsOverTheSummary() {
        val result = ReaderDisplay.build(pageWithArticle(), "<p>Summary paragraph with its own words.</p>", base, true)
        assertEquals("The real headline", result.title)
        assertEquals(1, result.blocks.count { it is ReaderBlock.Heading })
        assertEquals(3, result.blocks.count { it is ReaderBlock.Paragraph })
        assertEquals(1, result.blocks.count { it is ReaderBlock.Photo })
        assertTrue(result.blocks.filterIsInstance<ReaderBlock.Paragraph>().any { it.text == P1 })
        assertTrue(result.blocks.none { it is ReaderBlock.Paragraph && it.text.contains("Summary paragraph") })
    }

    @Test
    fun aPageWithNoTextBlocksFallsBackToTheSummaryHtml() {
        val result = ReaderDisplay.build(
            pageWithOnlyDivText(),
            "<p>The summary has a paragraph that must appear in the reader view for this story.</p>",
            base,
            true,
        )
        assertEquals(1, result.blocks.size)
        val paragraph = result.blocks.single() as ReaderBlock.Paragraph
        assertTrue(paragraph.text.contains("summary has a paragraph"))
    }

    @Test
    fun aPlainTextSummaryWithTwoLinesGivesTwoParagraphsAndNullTitle() {
        val result = ReaderDisplay.build(null, "First summary line\nSecond summary line\n", base, true)
        assertNull(result.title)
        assertEquals(2, result.blocks.size)
        assertEquals("First summary line", (result.blocks[0] as ReaderBlock.Paragraph).text)
        assertEquals("Second summary line", (result.blocks[1] as ReaderBlock.Paragraph).text)
    }

    @Test
    fun showPhotosFalseRemovesThePhotoButKeepsTextAndTitle() {
        val result = ReaderDisplay.build(pageWithArticle(), "<p>$SUMMARY_SHORT</p>", base, false)
        assertEquals("The real headline", result.title)
        assertTrue(result.blocks.none { it is ReaderBlock.Photo })
        assertEquals(1, result.blocks.count { it is ReaderBlock.Heading })
        assertEquals(3, result.blocks.count { it is ReaderBlock.Paragraph })
    }

    @Test
    fun nullPageAndNullSummaryGiveAnEmptyArticle() {
        val result = ReaderDisplay.build(null, null, base, true)
        assertNull(result.title)
        assertTrue(result.blocks.isEmpty())
    }

    @Test
    fun blankPageAndBlankSummaryGiveAnEmptyArticle() {
        val result = ReaderDisplay.build("   \n  ", "\t ", base, true)
        assertNull(result.title)
        assertTrue(result.blocks.isEmpty())
    }

    @Test
    fun aPageBelowEightyCharactersIsIgnoredInFavorOfTheSummary() {
        val shortPage = "<html><body><article><p>$SUMMARY_SHORT</p></article></body></html>"
        val summary = "<p>The feed summary paragraph is the only useful text available for this particular story.</p>"
        val result = ReaderDisplay.build(shortPage, summary, base, true)
        assertEquals(1, result.blocks.size)
        assertTrue((result.blocks.single() as ReaderBlock.Paragraph).text.contains("feed summary paragraph"))
        assertTrue(result.blocks.none { it is ReaderBlock.Paragraph && it.text == SUMMARY_SHORT })
    }

    @Test
    fun relativeImageSrcIsResolvedAgainstTheBaseUrl() {
        val result = ReaderDisplay.build(pageWithArticle(), "<p>$SUMMARY_SHORT</p>", base, true)
        val photo = result.blocks.filterIsInstance<ReaderBlock.Photo>().single()
        assertEquals("https://news.test/up/a.jpg", photo.url)
    }

    @Test
    fun showPhotosFalseAlsoRemovesPhotosFromTheFallbackSummary() {
        val summary = "<p>A summary paragraph that is long enough to be a text block on its own.</p>" +
            "<figure><img src=\"/up/b.jpg\"/></figure>"
        val result = ReaderDisplay.build(pageWithOnlyDivText(), summary, base, false)
        assertEquals(1, result.blocks.size)
        assertTrue(result.blocks.single() is ReaderBlock.Paragraph)
        assertTrue(result.blocks.none { it is ReaderBlock.Photo })
    }

    @Test
    fun aPlainTextSummaryWithPhotosDisabledStillGivesItsLines() {
        val result = ReaderDisplay.build(null, "One line about the story\nAnother line about the story", base, false)
        assertNull(result.title)
        assertEquals(2, result.blocks.size)
        assertTrue(result.blocks.all { it is ReaderBlock.Paragraph })
    }
}
