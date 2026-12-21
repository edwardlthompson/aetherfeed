package org.aetherfeed.shared.domain.podcast

import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ITUNES_NS = "http://www.itunes.com/dtds/podcast-1.0.dtd"
private const val MEDIA_NS = "http://search.yahoo.com/mrss/"

private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0, second: Int = 0): Long =
    OffsetDateTime.of(year, month, day, hour, minute, second, 0, ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

/** NPR-shaped: artwork block first, url LAST, &amp; in url, duration 280, +0000 dates, CDATA. */
private val NPR_FEED = """
<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0" xmlns:itunes="$ITUNES_NS">
<channel>
<image>
  <title>Artwork Title Must Not Win</title>
  <url>https://example.test/art.jpg</url>
  <link>https://example.test/</link>
</image>
<itunes:image href="https://example.test/cover.jpg"/>
<title>  The Test Hour  </title>
<itunes:author><![CDATA[Alice &amp; Bob]]></itunes:author>
<item>
  <title><![CDATA[Episode One: The &amp; Beginning]]></title>
  <guid isPermaLink="false">guid-one</guid>
  <pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>
  <itunes:duration>280</itunes:duration>
  <description><![CDATA[A description with &amp; entities.]]></description>
  <enclosure length="1234" type="audio/mpeg" url="https://example.test/ep1.mp3?x=1&amp;y=2&amp;z=3"/>
</item>
<item>
  <title>Episode Two</title>
  <guid>guid-two</guid>
  <pubDate>Sun, 01 Jan 2023 10:00:00 +0000</pubDate>
  <itunes:duration>35:01</itunes:duration>
  <enclosure url="https://example.test/ep2.m4a" type="audio/mp4" length="99"/>
</item>
<item>
  <title>Episode Video Only</title>
  <guid>guid-video</guid>
  <pubDate>Sat, 31 Dec 2022 10:00:00 +0000</pubDate>
  <enclosure url="https://example.test/v.mp4" type="video/mp4" length="1"/>
</item>
<item>
  <title>Episode No Enclosure</title>
  <guid>guid-none</guid>
  <pubDate>Fri, 30 Dec 2022 10:00:00 +0000</pubDate>
  <description>Plain text, no media at all.</description>
</item>
</channel>
</rss>
""".trimIndent()

/** Darknet-Diaries-shaped: url FIRST, media:content copy, -0000 dates, long durations. */
private val DD_FEED = """
<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0" xmlns:itunes="$ITUNES_NS" xmlns:media="$MEDIA_NS">
<channel>
<image><title>DD Artwork Title</title><url>https://example.test/dd-art.jpg</url></image>
<title>Darknet Test Diaries</title>
<itunes:author>Jack &amp; Co</itunes:author>
<item>
  <title>DD Episode A</title>
  <guid isPermaLink="false">dd-a</guid>
  <pubDate>Fri, 13 Jan 2023 09:00:00 -0000</pubDate>
  <itunes:duration>01:04:46</itunes:duration>
  <enclosure url="https://cdn.example.test/dd/dd-a.mp3?utm_source=rss" type="audio/mpeg" length="5000"/>
  <media:content url="https://cdn.example.test/dd/dd-a.mp3?utm_source=rss" type="audio/mpeg" isDefault="true"/>
</item>
<item>
  <title>DD Episode B</title>
  <guid>dd-b</guid>
  <pubDate>Thu, 12 Jan 2023 09:00:00 -0000</pubDate>
  <itunes:duration>35:01</itunes:duration>
  <enclosure url="https://cdn.example.test/dd/dd-b.MP3" type="application/octet-stream" length="4000"/>
</item>
<item>
  <title>DD Media Only</title>
  <guid>dd-media</guid>
  <pubDate>Wed, 11 Jan 2023 09:00:00 -0500</pubDate>
  <itunes:duration>280.5</itunes:duration>
  <media:content url="https://cdn.example.test/dd/media.opus" type="audio/ogg" medium="audio"/>
</item>
<item>
  <title>DD Video Only</title>
  <guid>dd-video</guid>
  <pubDate>Tue, 10 Jan 2023 09:00:00 -0000</pubDate>
  <media:content url="https://cdn.example.test/dd/video.mp4" type="video/mp4"/>
  <enclosure url="https://cdn.example.test/dd/video.mp4" type="video/mp4"/>
</item>
</channel>
</rss>
""".trimIndent()

private val PLAIN_NEWS_FEED = """
<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0"><channel>
<title>News Site</title>
<item><title>Story One</title><guid>n1</guid><pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate></item>
<item><title>Story Two</title><guid>n2</guid><pubDate>Sun, 01 Jan 2023 10:00:00 +0000</pubDate></item>
</channel></rss>
""".trimIndent()

private fun rssItems(vararg items: String): String =
    "<?xml version=\"1.0\"?><rss version=\"2.0\" xmlns:itunes=\"$ITUNES_NS\"><channel>" +
        "<title>Test Channel</title><itunes:author>Test Author</itunes:author>" +
        items.joinToString("") + "</channel></rss>"

private fun item(title: String, extra: String = "") =
    "<item><title>$title</title>$extra" +
        "<enclosure url=\"https://example.test/$title.mp3\" type=\"audio/mpeg\" length=\"1\"/></item>"

class PodcastEpisodesTest {

    // Rule 1: only usable audio enclosures produce episodes.
    @Test
    fun skipsVideoOnlyAndEnclosurelessItems() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals(2, result.episodes.size)
        assertEquals("Episode One: The & Beginning", result.episodes[0].title)
        assertEquals("Episode Two", result.episodes[1].title)
    }

    @Test
    fun videoEnclosurePlusVideoMediaContentIsSkipped() {
        val result = parsePodcastEpisodes(DD_FEED, "dd")
        assertFalse(result.episodes.any { it.title == "DD Video Only" })
        assertEquals(3, result.episodes.size)
    }

    @Test
    fun audioExtensionIsCaseInsensitiveEvenWhenTypeIsOctetStream() {
        val result = parsePodcastEpisodes(DD_FEED, "dd")
        val b = result.episodes.single { it.title == "DD Episode B" }
        assertEquals("https://cdn.example.test/dd/dd-b.MP3", b.enclosureUrl)
    }

    @Test
    fun fallsBackToUsableMediaContentWhenNoAudioEnclosure() {
        val result = parsePodcastEpisodes(DD_FEED, "dd")
        val mediaOnly = result.episodes.single { it.title == "DD Media Only" }
        assertEquals("https://cdn.example.test/dd/media.opus", mediaOnly.enclosureUrl)
    }

    @Test
    fun rejectsNonHttpSchemes() {
        val feed = rssItems(
            "<item><title>FTP</title><enclosure url=\"ftp://example.test/a.mp3\" type=\"audio/mpeg\"/></item>",
            "<item><title>File</title><enclosure url=\"file:///tmp/a.mp3\" type=\"audio/mpeg\"/></item>",
            "<item><title>HTTPS</title><enclosure url=\"https://example.test/a.mp3\" type=\"audio/mpeg\"/></item>",
        )
        val result = parsePodcastEpisodes(feed, "s")
        assertEquals(listOf("HTTPS"), result.episodes.map { it.title })
    }

    // Rule 2: attributes in any order, single or double quotes, entity decoding once.
    @Test
    fun decodesEntitiesInUrlExactlyOnceWithUrlLast() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals(
            "https://example.test/ep1.mp3?x=1&y=2&z=3",
            result.episodes[0].enclosureUrl,
        )
    }

    @Test
    fun acceptsSingleQuotedAttributesInAnyOrder() {
        val feed = rssItems(
            "<item><title>Single</title><guid>g1</guid>" +
                "<enclosure type='audio/mpeg' url='https://example.test/single.mp3' length='7'/></item>",
        )
        val result = parsePodcastEpisodes(feed, "s")
        assertEquals("https://example.test/single.mp3", result.episodes.single().enclosureUrl)
    }

    // Rule 3: title from <title>, CDATA unwrap, decode once, itunes:title fallback, blank skipped.
    @Test
    fun unwrapsCdataAndDecodesTitleEntitiesOnce() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals("Episode One: The & Beginning", result.episodes[0].title)
    }

    @Test
    fun usesItunesTitleWhenTitleIsBlankAndSkipsWhenBothBlank() {
        val feed = rssItems(
            "<item><title>   </title><itunes:title>Fallback Title</itunes:title>" +
                "<enclosure url=\"https://example.test/fb.mp3\" type=\"audio/mpeg\"/></item>",
            "<item><title> </title><itunes:title>  </itunes:title>" +
                "<enclosure url=\"https://example.test/skip.mp3\" type=\"audio/mpeg\"/></item>",
        )
        val result = parsePodcastEpisodes(feed, "s")
        assertEquals(listOf("Fallback Title"), result.episodes.map { it.title })
    }

    // Rule 4: id = "<showId>#<guid>", guid may carry attributes, no guid uses enclosure url.
    @Test
    fun buildsIdFromGuidWithAttribute() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals("show-1#guid-one", result.episodes[0].id)
        assertEquals("show-1#guid-two", result.episodes[1].id)
        assertEquals("show-1", result.episodes[0].showId)
    }

    @Test
    fun usesEnclosureUrlAsIdWhenGuidIsMissing() {
        val feed = rssItems(
            "<item><title>No Guid</title><pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>" +
                "<enclosure url=\"https://example.test/noguid.mp3\" type=\"audio/mpeg\"/></item>",
        )
        val result = parsePodcastEpisodes(feed, "s")
        assertEquals("s#https://example.test/noguid.mp3", result.episodes.single().id)
    }

    // Rule 5: durations.
    @Test
    fun parsesItunesDurations() {
        val cases = listOf(
            null to null,
            "" to null,
            "   " to null,
            "280" to 280000L,
            "280.5" to 280500L,
            " 280 " to 280000L,
            "35:01" to 2101000L,
            "01:04:46" to 3886000L,
            "35:01.5" to 2101500L,
            "0" to null,
            "-5" to null,
            "-1:30" to null,
            "abc" to null,
            "12:xx" to null,
            "1:2:3:4" to null,
        )
        cases.forEach { (input, expected) ->
            assertEquals(expected, parseItunesDuration(input), "duration for <$input>")
        }
    }

    @Test
    fun durationNeverZeroAndNeverThrows() {
        assertNull(parseItunesDuration("not a number"))
        assertNull(parseItunesDuration("1e5"))
        assertNull(parseItunesDuration("999999999999999999999999"))
    }

    // Rule 6: RFC 822 / 1123 dates, java.time only.
    @Test
    fun parsesRfc822DatesWithOffsetsAndZoneNames() {
        val expected = utcMillis(2023, 1, 2, 10, 0, 0)
        val valid = listOf(
            "Mon, 02 Jan 2023 10:00:00 +0000",
            "Mon, 02 Jan 2023 10:00 +0000",
            "02 Jan 2023 10:00:00 GMT",
            "2 Jan 2023 10:00:00 GMT",
            "Mon, 02 Jan 2023 10:00:00 -0000",
            "Mon, 02 Jan 2023 05:00:00 -0500",
            "Mon, 02 Jan 2023 10:00:00 UTC",
            "Mon, 02 Jan 2023 10:00:00 UT",
            "Mon, 02 Jan 2023 05:00:00 EST",
            "Mon, 02 Jan 2023 06:00:00 EDT",
            "Mon, 02 Jan 2023 04:00:00 CST",
            "Mon, 02 Jan 2023 05:00:00 CDT",
            "Mon, 02 Jan 2023 03:00:00 MST",
            "Mon, 02 Jan 2023 04:00:00 MDT",
            "Mon, 02 Jan 2023 02:00:00 PST",
            "Mon, 02 Jan 2023 03:00:00 PDT",
        )
        valid.forEach { input ->
            assertEquals(expected, parseRfc822Millis(input), "date for <$input>")
        }
    }

    @Test
    fun invalidRfc822DatesGiveNull() {
        val invalid = listOf(
            null,
            "",
            "   ",
            "not a date",
            "Mon, 02 Jan 2023",
            "Mon, 99 Jan 2023 10:00:00 +0000",
            "Mon, 02 Xxx 2023 10:00:00 +0000",
            "Mon, 02 Jan 2023 25:00:00 +0000",
            "Mon, 02 Jan 2023 10:00:00 +9900",
            "Mon, 02 Jan 2023 10:00:00 XYZ",
        )
        invalid.forEach { input ->
            assertNull(parseRfc822Millis(input), "date for <$input>")
        }
    }

    @Test
    fun populatesPublishedAtFromPubDate() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals(utcMillis(2023, 1, 2, 10, 0, 0), result.episodes[0].publishedAt)
        assertEquals(utcMillis(2023, 1, 1, 10, 0, 0), result.episodes[1].publishedAt)
    }

    // Rule 7: ordering, undated last in feed order, maxEpisodes.
    private val ORDERING_FEED = rssItems(
        item("Oldest", "<pubDate>Sun, 01 Jan 2023 10:00:00 +0000</pubDate>"),
        item("Newest", "<pubDate>Tue, 03 Jan 2023 10:00:00 +0000</pubDate>"),
        item("Undated One"),
        item("Middle", "<pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>"),
    )

    @Test
    fun sortsDatedNewestFirstAndKeepsUndatedInFeedOrder() {
        val result = parsePodcastEpisodes(ORDERING_FEED, "s")
        assertEquals(
            listOf("Newest", "Middle", "Oldest", "Undated One"),
            result.episodes.map { it.title },
        )
        assertNull(result.episodes.last().publishedAt)
    }

    @Test
    fun maxEpisodesCapsTheResultAndNonPositiveGivesEmpty() {
        assertEquals(
            listOf("Newest", "Middle"),
            parsePodcastEpisodes(ORDERING_FEED, "s", 2).episodes.map { it.title },
        )
        assertTrue(parsePodcastEpisodes(ORDERING_FEED, "s", 0).episodes.isEmpty())
        assertTrue(parsePodcastEpisodes(ORDERING_FEED, "s", -3).episodes.isEmpty())
        assertEquals(4, parsePodcastEpisodes(ORDERING_FEED, "s", 50).episodes.size)
    }

    // Rule 8: channel values must survive an artwork block with its own <title> first.
    @Test
    fun readsChannelTitleAndAuthorAfterStrippingArtworkAndItems() {
        val result = parsePodcastEpisodes(NPR_FEED, "show-1")
        assertEquals("The Test Hour", result.showTitle)
        assertEquals("Alice & Bob", result.author)
    }

    @Test
    fun artworkListedBeforeChannelTitleOnDarknetShape() {
        val result = parsePodcastEpisodes(DD_FEED, "dd")
        assertEquals("Darknet Test Diaries", result.showTitle)
        assertEquals("Jack & Co", result.author)
    }

    // Rule 9: CDATA in text fields + speed on a large feed.
    @Test
    fun unwrapsCdataInEveryTextField() {
        val feed = rssItems(
            "<item><title><![CDATA[Title &amp; More]]></title>" +
                "<guid><![CDATA[g-cdata]]></guid>" +
                "<itunes:duration><![CDATA[280]]></itunes:duration>" +
                "<pubDate><![CDATA[Mon, 02 Jan 2023 10:00:00 +0000]]></pubDate>" +
                "<enclosure url=\"https://example.test/c.mp3\" type=\"audio/mpeg\"/></item>",
        )
        val ep = parsePodcastEpisodes(feed, "s").episodes.single()
        assertEquals("Title & More", ep.title)
        assertEquals("s#g-cdata", ep.id)
        assertEquals(280000L, ep.durationMs)
        assertEquals(utcMillis(2023, 1, 2, 10, 0, 0), ep.publishedAt)
    }

    @Test
    fun parsesThreeThousandItemsInUnderFiveSecondsAndCapsAtFifty() {
        val padding = "word ".repeat(60)
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\"?><rss version=\"2.0\" xmlns:itunes=\"$ITUNES_NS\"><channel>")
        sb.append("<title>Big Show</title><itunes:author>Big Author</itunes:author>")
        repeat(3000) { i ->
            sb.append("<item><title>Episode $i</title><guid>g$i</guid>")
            sb.append("<pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>")
            sb.append("<itunes:duration>280</itunes:duration>")
            sb.append("<description><![CDATA[$padding]]></description>")
            sb.append("<enclosure url=\"https://example.test/e$i.mp3?a=1&amp;b=2\" type=\"audio/mpeg\" length=\"1\"/>")
            sb.append("</item>")
        }
        sb.append("</channel></rss>")
        val xml = sb.toString()
        assertTrue(xml.length > 1_000_000, "fixture should be about 1.5 MB, was ${xml.length}")

        val start = System.nanoTime()
        val result = parsePodcastEpisodes(xml, "big")
        val elapsedMs = (System.nanoTime() - start) / 1_000_000

        assertEquals(50, result.episodes.size)
        assertTrue(elapsedMs < 5000, "parsing took $elapsedMs ms (limit 5000)")
    }

    // looksLikePodcast + empty / non-XML input.
    @Test
    fun looksLikePodcastIsTrueForFeedsWithAudioEnclosures() {
        assertTrue(looksLikePodcast(NPR_FEED))
        assertTrue(looksLikePodcast(DD_FEED))
    }

    @Test
    fun looksLikePodcastIsFalseForPlainNewsFeed() {
        assertFalse(looksLikePodcast(PLAIN_NEWS_FEED))
        assertTrue(parsePodcastEpisodes(PLAIN_NEWS_FEED, "news").episodes.isEmpty())
    }

    @Test
    fun emptyOrNonXmlInputGivesEmptyListAndFalse() {
        listOf("", "   ", "hello world", "<not-xml", "{}").forEach { input ->
            assertTrue(parsePodcastEpisodes(input, "s").episodes.isEmpty(), "episodes for <$input>")
            assertFalse(looksLikePodcast(input), "looksLikePodcast for <$input>")
        }
        assertNull(parsePodcastEpisodes("", "s").showTitle)
    }
}
