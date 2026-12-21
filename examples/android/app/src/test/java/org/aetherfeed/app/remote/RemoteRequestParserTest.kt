package org.aetherfeed.app.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteRequestParserTest {
    private fun request(
        query: Map<String, String>,
        path: String = "/import",
        method: String = "POST",
    ) = RemoteRequest(method = method, path = path, query = query)

    @Test
    fun importKindDefaultsToNews() {
        assertEquals("news", RemoteRequestParser.importKind(request(mapOf("url" to "https://x"))))
    }

    @Test
    fun importKindAcceptsNewsAndPodcast() {
        assertEquals("news", RemoteRequestParser.importKind(request(mapOf("kind" to "news"))))
        assertEquals("podcast", RemoteRequestParser.importKind(request(mapOf("kind" to "podcast"))))
    }

    @Test
    fun importKindRejectsAnythingElse() {
        listOf("video", "booru", "", "NEWS", "Podcast", "news ").forEach { bad ->
            assertNull("kind=$bad", RemoteRequestParser.importKind(request(mapOf("kind" to bad))))
        }
    }

    @Test
    fun importKindWorksOnAParsedRequestLine() {
        val parsed =
            RemoteRequestParser.parseRequestLine(
                "POST /import?url=https%3A%2F%2Fx%2Ffeed.xml&kind=podcast HTTP/1.1",
            )!!
        assertEquals("/import", parsed.path)
        assertEquals("https://x/feed.xml", parsed.query["url"])
        assertEquals("podcast", RemoteRequestParser.importKind(parsed))
    }

    @Test
    fun openIndexAcceptsNonNegativeDigits() {
        assertEquals(0, RemoteRequestParser.openIndex(request(mapOf("index" to "0"), "/open")))
        assertEquals(12, RemoteRequestParser.openIndex(request(mapOf("index" to "12"), "/open")))
        assertEquals(3, RemoteRequestParser.openIndex(request(mapOf("index" to "003"), "/open")))
    }

    @Test
    fun openIndexRejectsMissingNegativeNonNumericAndOverflow() {
        listOf("-1", "abc", "1.5", "+1", "", " 1", "1 ", "0x1").forEach { bad ->
            assertNull(
                "index=$bad",
                RemoteRequestParser.openIndex(request(mapOf("index" to bad), "/open")),
            )
        }
        assertNull(RemoteRequestParser.openIndex(request(emptyMap(), "/open")))
        assertNull(
            "overflow",
            RemoteRequestParser.openIndex(
                request(mapOf("index" to "99999999999999999999"), "/open"),
            ),
        )
    }

    @Test
    fun openIndexWorksOnAParsedRequestLine() {
        val parsed = RemoteRequestParser.parseRequestLine("POST /open?index=7 HTTP/1.1")!!
        assertEquals("/open", parsed.path)
        assertEquals(7, RemoteRequestParser.openIndex(parsed))
    }
}
