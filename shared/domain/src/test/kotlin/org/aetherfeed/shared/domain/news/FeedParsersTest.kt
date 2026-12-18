package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

class FeedParsersTest {

    private val rss20 =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
          <channel>
            <title>Test Feed</title>
            <link>https://example.test/</link>
            <item>
              <title>First & foremost</title>
              <link>https://example.test/a</link>
              <guid>https://example.test/a</guid>
              <description><![CDATA[<p>Hello <b>world</b></p>]]></description>
              <pubDate>Mon, 01 Jan 2024 00:00:00 GMT</pubDate>
            </item>
            <item>
              <title>Second</title>
              <guid isPermaLink="false">urn:2</guid>
              <description>Plain text</description>
            </item>
          </channel>
        </rss>
        """.trimIndent()

    private val atom =
        """
        <?xml version="1.0" encoding="utf-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
          <title>Atom Feed</title>
          <entry>
            <id>urn:entry-1</id>
            <title>Entry one</title>
            <link rel="alternate" href="https://example.test/e1"/>
            <summary>Summary of entry</summary>
          </entry>
        </feed>
        """.trimIndent()

    private val jsonFeed =
        """
        {
          "version": "https://jsonfeed.org/version/1.1",
          "title": "JSON Feed",
          "items": [
            {"id": "j1", "title": "JSON one", "url": "https://example.test/j1",
             "content_html": "<p>hi</p>"},
            {"id": "j2", "title": "JSON two"}
          ]
        }
        """.trimIndent()

    @Test
    fun parsesRss20() {
        val doc = parseFeed(rss20, "application/rss+xml", "https://example.test/feed.xml", 0L)
        assertTrue(doc.articles.isNotEmpty(), "expected RSS items as articles")
        val first = doc.articles.first()
        assertTrue(
            first.title.contains("First", ignoreCase = true),
            "entity-decoded title expected: ${first.title}",
        )
        assertTrue(first.title.contains("&"), "raw ampersand must survive decoding: ${first.title}")
        assertNotNull(first.id)
        assertTrue(doc.feeds.isNotEmpty(), "expected a feed record for the channel")
    }

    @Test
    fun parsesAtom() {
        val doc = parseFeed(atom, "application/atom+xml", "https://example.test/atom.xml", 0L)
        assertTrue(doc.articles.isNotEmpty(), "expected Atom entries as articles")
        val first = doc.articles.first()
        assertTrue(first.title.contains("Entry one"), "got: ${first.title}")
    }

    @Test
    fun parsesJsonFeed() {
        val doc = parseFeed(jsonFeed, "application/feed+json", "https://example.test/feed.json", 0L)
        assertEquals(2, doc.articles.size, "expected 2 JSON Feed items")
        assertTrue(
            doc.articles.any { it.title.contains("JSON two") },
            "titles must round-trip: ${doc.articles.map { it.title }}",
        )
    }

    @Test
    fun rejectsMalformedInput() {
        val cases =
            listOf(
                "" to "text/xml",
                "not xml at all <" to "application/rss+xml",
                "{ nope }" to "application/feed+json",
                """{"version":"x","items":[{"title":"missing id"}]}""" to "application/feed+json",
                """{"version":"x","items":[]}""" to "application/feed+json",
            )
        for ((body, type) in cases) {
            try {
                parseFeed(body, type, "https://example.test/x", 0L)
                fail("expected NewsParseError for type=$type body=${body.take(20)}")
            } catch (_: NewsParseError) {
                // expected
            }
        }
    }
}