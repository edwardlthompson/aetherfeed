package org.aetherfeed.shared.domain.news

import org.aetherfeed.shared.domain.podcast.parsePodcastEpisodes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeedImagesTest {
    private fun rss(item: String) =
        """<rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
<channel><title>T</title><link>https://ex.com/</link>
<item><title>A</title><link>https://ex.com/a</link><guid>a</guid>$item</item>
</channel></rss>"""

    private fun firstImage(xml: String) =
        parseFeed(xml, "application/xml", "https://ex.com/feed", 1L).articles.first().imageUrl

    @Test
    fun rssMediaThumbnail() {
        val url = firstImage(rss("""<media:thumbnail url="https://ex.com/t.jpg"/>"""))
        assertEquals("https://ex.com/t.jpg", url)
    }

    @Test
    fun rssImageEnclosure() {
        val url = firstImage(rss("""<enclosure url="https://ex.com/e.png" type="image/png"/>"""))
        assertEquals("https://ex.com/e.png", url)
    }

    @Test
    fun rssImgInDescription() {
        val url = firstImage(
            rss("<description><![CDATA[<p><img src=\"https://ex.com/d.webp\"></p>]]></description>"),
        )
        assertEquals("https://ex.com/d.webp", url)
    }

    @Test
    fun rssWithoutImageIsNull() {
        assertNull(firstImage(rss("<description>plain</description>")))
    }

    @Test
    fun jsonFeedImageField() {
        val json = """{"version":"https://jsonfeed.org/version/1.1","title":"T","home_page_url":"https://ex.com/",
"items":[{"id":"1","url":"https://ex.com/1","title":"A","image":"https://ex.com/j.jpg"}]}"""
        val doc = parseFeed(json, "application/json", "https://ex.com/feed.json", 1L)
        assertEquals("https://ex.com/j.jpg", doc.articles.first().imageUrl)
    }

    @Test
    fun podcastShowAndEpisodeArtwork() {
        val xml = """<rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"><channel>
<title>Show</title><itunes:image href="https://ex.com/show.jpg"/>
<item><title>E1</title><guid>1</guid><enclosure url="https://ex.com/1.mp3" type="audio/mpeg"/>
<itunes:image href="https://ex.com/ep1.jpg"/></item>
<item><title>E2</title><guid>2</guid><enclosure url="https://ex.com/2.mp3" type="audio/mpeg"/></item>
</channel></rss>"""
        val list = parsePodcastEpisodes(xml, "show", 10)
        assertEquals("https://ex.com/show.jpg", list.imageUrl)
        val byTitle = list.episodes.associateBy { it.title }
        assertEquals("https://ex.com/ep1.jpg", byTitle.getValue("E1").imageUrl)
        assertNull(byTitle.getValue("E2").imageUrl)
    }
}
