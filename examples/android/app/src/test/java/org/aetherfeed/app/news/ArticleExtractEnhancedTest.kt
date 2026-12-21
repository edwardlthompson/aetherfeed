package org.aetherfeed.app.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleExtractEnhancedTest {
    @Test
    fun htmlToTextDecodesEntities() {
        assertEquals("Burnham's plan", ArticleExtract.htmlToText("<p>Burnham&#x27;s plan</p>"))
    }

    @Test
    fun htmlToTextDecodesOnce() {
        assertEquals("Tom &lt; Jerry", ArticleExtract.htmlToText("<p>Tom &amp;lt; Jerry</p>"))
    }

    @Test
    fun newsFixtureStripsPageChrome() {
        val html = """
<!DOCTYPE html>
<html>
<head><title>News</title></head>
<body>
<header>
    <button>Close</button>
    <nav>Subsection</nav>
</header>
<aside>Menu</aside>
<article>
    <h1>Headline</h1>
    <p>This is the first paragraph of the article with more than sixty characters to satisfy the length requirement.</p>
    <p>This is the second paragraph with at least sixty characters to ensure the extractor keeps it for reading.</p>
</article>
<footer>Related</footer>
<aside>Sign in</aside>
</body>
</html>
        """.trimIndent()
        val blocks = ArticleExtract.blocks(html)
        val text = blocks.filterIsInstance<ArticleBlock.Text>().joinToString("") { it.value }
        assertTrue(text.contains("first paragraph"))
        assertTrue(text.contains("second paragraph"))
        assertFalse(text.contains("Close"))
        assertFalse(text.contains("Subsection"))
        assertFalse(text.contains("Menu"))
        assertFalse(text.contains("Related"))
        assertFalse(text.contains("Sign in"))
    }

    @Test
    fun comicFixtureKeepsImageRemovesNav() {
        val html = """
<!DOCTYPE html>
<html>
<head><title>xkcd</title></head>
<body>
<nav>
    <a href="/archive">Archive</a> &bull; <a href="/what-if">What If?</a> &bull;
    <a href="/store">Store</a> &bull; <a href="/about">About</a>
</nav>
<div id="comic">
    <img src="//imgs.xkcd.com/comics/example.jpg"
         title="Hover text"
         alt="Alt text"
         srcset="//imgs.xkcd.com/comics/example_2x.jpg 2x"/>
</div>
<footer>
    <p>xkcd is licensed under a Creative Commons License.</p>
</footer>
</body>
</html>
        """.trimIndent()
        val blocks = ArticleExtract.blocks(html)
        // First block should be the image (srcset picks the 2x version)
        assertTrue(blocks.firstOrNull() is ArticleBlock.Image)
        val image = blocks.firstOrNull() as? ArticleBlock.Image
        assertEquals("https://imgs.xkcd.com/comics/example_2x.jpg", image?.url)
        val text = blocks.filterIsInstance<ArticleBlock.Text>().joinToString("")
        assertFalse(text.contains("Archive"))
        assertFalse(text.contains("What If?"))
        assertFalse(text.contains("Store"))
        assertFalse(text.contains("About"))
        assertFalse(text.contains("xkcd is licensed"))
    }

    @Test
    fun safetyFixtureFallsBackWhenStripLeavesTooLittle() {
        val html = """
<!DOCTYPE html>
<html>
<body>
<header>
    <p>Only text is here inside a header element, less than eighty characters.</p>
</header>
</body>
</html>
        """.trimIndent()
        val blocks = ArticleExtract.blocks(html)
        val text = blocks.filterIsInstance<ArticleBlock.Text>().joinToString("")
        assertTrue(text.contains("Only text is here"))
    }
}