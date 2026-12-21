package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlTextTest {
    @Test
    fun decodesAmpersandAndHexApostrophe() {
        assertEquals(
            "Burnham's plan & more",
            HtmlText.toPlainText("Burnham&#x27;s plan &amp; more"),
        )
    }

    @Test
    fun decodesTypographyEntitiesAndNonBreakingSpace() {
        assertEquals(
            "A\u2022B C \u2014 D\u2026",
            HtmlText.toPlainText("A&bull;B&nbsp;C &mdash; D&hellip;"),
        )
    }

    @Test
    fun turnsBreaksAndClosingBlocksIntoLineBreaks() {
        assertEquals(
            "One\nTwo\nThree",
            HtmlText.toPlainText("<p>One</p><p>Two<br/>Three</p>"),
        )
    }

    @Test
    fun removesScriptAndStyleBlocksWithContent() {
        assertEquals("Hi", HtmlText.toPlainText("<style>a{}</style>Hi<script>x()</script>"))
    }

    @Test
    fun decodesEntitiesExactlyOnce() {
        assertEquals("&lt;b&gt;", HtmlText.toPlainText("&amp;lt;b&amp;gt;"))
    }

    @Test
    fun decodesDecimalNumericEntity() {
        assertEquals("\u2019", HtmlText.toPlainText("&#8217;"))
    }

    @Test
    fun keepsUnknownEntitiesAsWritten() {
        assertEquals("&notanentity;", HtmlText.toPlainText("&notanentity;"))
    }

    @Test
    fun removesImageTagsAndTheirAttributes() {
        assertEquals(
            "",
            HtmlText.toPlainText("<img src=\"https://imgs.xkcd.com/comics/x.jpg\" title=\"t\" alt=\"a\" />"),
        )
    }

    @Test
    fun nullGivesEmptyString() {
        assertEquals("", HtmlText.toPlainText(null))
    }

    @Test
    fun decodesAstralCodePointToSurrogatePair() {
        assertEquals(
            String(Character.toChars(0x1F600)),
            HtmlText.toPlainText("&#x1F600;"),
        )
    }

    @Test
    fun keepsOutOfRangeCodePointAsWritten() {
        assertEquals("&#x110000;", HtmlText.toPlainText("&#x110000;"))
    }

    @Test
    fun collapsesHorizontalWhitespaceAndDropsEmptyLines() {
        assertEquals("A B", HtmlText.toPlainText("  A \t  B  <p></p>  \n "))
    }

    @Test
    fun decodesRemainingNamedEntitiesAndDecimalHex() {
        assertEquals(
            "< > \" ' \u2013 \u2018 \u2019 \u201C \u201D",
            HtmlText.toPlainText(
                "&lt; &gt; &quot; &apos; &ndash; &lsquo; &#x2019; &ldquo; &rdquo;",
            ),
        )
    }
}
