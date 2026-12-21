package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlTextAdditionalTest {
    @Test
    fun decodeEntitiesDecodesNamed() {
        assertEquals("Burnham's", HtmlText.decodeEntities("Burnham&#x27;s"))
    }

    @Test
    fun decodeEntitiesDecodesHex() {
        assertEquals("'", HtmlText.decodeEntities("&#X27;"))
    }

    @Test
    fun decodeEntitiesDecodesOnce() {
        assertEquals("Tom &lt; Jerry", HtmlText.decodeEntities("Tom &amp;lt; Jerry"))
    }

    @Test
    fun decodeEntitiesNonBreakingSpace() {
        assertEquals("a b", HtmlText.decodeEntities("a&nbsp;b"))
    }

    @Test
    fun decodeEntitiesBullet() {
        assertEquals("a \u2022 b", HtmlText.decodeEntities("a &bull; b"))
    }

    @Test
    fun decodeEntitiesKeepsUnknown() {
        assertEquals("AT&T", HtmlText.decodeEntities("AT&T"))
        assertEquals("&bogus;", HtmlText.decodeEntities("&bogus;"))
        assertEquals("&#0;", HtmlText.decodeEntities("&#0;"))
    }

    @Test
    fun decodeEntitiesEmptyString() {
        assertEquals("", HtmlText.decodeEntities(""))
    }

    @Test
    fun stripPageChromeRemovesHeaderNavFooterAsideButtonSvg() {
        val html = """
            <header>Menu</header>
            <nav><a href="/">Home</a></nav>
            <main>
                <h1>Real content</h1>
                <p>Keep this.</p>
            </main>
            <aside>Sidebar</aside>
            <button>Click</button>
            <footer>Copyright</footer>
            <svg><path d=""/></svg>
        """.trimIndent()
        val stripped = HtmlText.stripPageChrome(html)
        assertEquals("""
            <main>
                <h1>Real content</h1>
                <p>Keep this.</p>
            </main>
        """.trimIndent(), stripped.trim())
    }

    @Test
    fun stripPageChromeHandlesNested() {
        val html = "<header><nav><a>Nested</a></nav></header><p>Stay</p>"
        assertEquals("<p>Stay</p>", HtmlText.stripPageChrome(html))
    }

    @Test
    fun stripPageChromeHandlesAdjacent() {
        val html = "<header>A</header><nav>B</nav><p>C</p>"
        assertEquals("<p>C</p>", HtmlText.stripPageChrome(html))
    }

    @Test
    fun stripPageChromeKeepsCapitalTags() {
        val html = "<HEADER>Menu</HEADER><NAV>Links</NAV><P>Text</P>"
        assertEquals("<P>Text</P>", HtmlText.stripPageChrome(html))
    }

    @Test
    fun stripPageChromeLeavesUnclosedTag() {
        val html = "<nav>Open<article>Real</article>"
        assertEquals("<nav>Open<article>Real</article>", HtmlText.stripPageChrome(html))
    }

    @Test
    fun stripPageChromeKeepsArticleWithParagraphs() {
        val html = "<article><p>First</p><p>Second</p></article>"
        assertEquals("<article><p>First</p><p>Second</p></article>", HtmlText.stripPageChrome(html))
    }
}