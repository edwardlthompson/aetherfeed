package org.aetherfeed.app.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleExtractHeadMetaTest {
    @Test
    fun ogImageInHeadStillKeptWhenBodyUsed() {
        val html = """
<!DOCTYPE html>
<html>
<head>
    <title>Site Title</title>
    <meta property="og:image" content="https://cdn.example.com/hero.jpg">
</head>
<body>
    <p>Paragraph text.</p>
</body>
</html>
        """.trimIndent()
        val blocks = ArticleExtract.blocks(html)
        val images = blocks.filterIsInstance<ArticleBlock.Image>()
        assertEquals(1, images.size)
        assertEquals("https://cdn.example.com/hero.jpg", images[0].url)
        val texts = blocks.filterIsInstance<ArticleBlock.Text>()
        assertTrue(texts.any { it.value.contains("Paragraph text") })
        assertTrue(texts.none { it.value.contains("Site Title") })
    }
}