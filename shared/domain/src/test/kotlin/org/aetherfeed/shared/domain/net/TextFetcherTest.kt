package org.aetherfeed.shared.domain.net

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpHandler
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.media.ImageFetcher

private fun serve(handle: (HttpExchange) -> Unit, body: (String) -> Unit) {
    val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    server.createContext(
        "/",
        HttpHandler { ex ->
            try {
                handle(ex)
            } catch (_: Exception) {
                // the client may have given up (timeouts, size limits)
            } finally {
                ex.close()
            }
        },
    )
    server.executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "iris-text-fetcher-test").apply { isDaemon = true }
    }
    server.start()
    try {
        body("http://127.0.0.1:${server.address.port}/")
    } finally {
        server.stop(0)
    }
}

private fun respond(
    ex: HttpExchange,
    status: Int,
    bytes: ByteArray,
    contentType: String? = null,
) {
    if (contentType != null) ex.responseHeaders.set("Content-Type", contentType)
    ex.sendResponseHeaders(status, bytes.size.toLong())
    ex.responseBody.use { it.write(bytes) }
}

private fun empty(ex: HttpExchange, status: Int, location: String? = null) {
    if (location != null) ex.responseHeaders.set("Location", location)
    ex.sendResponseHeaders(status, -1)
}

class TextFetcherTest {

    @Test
    fun utf8PageIsReturnedAsTextWithItsContentType() {
        serve({ ex -> respond(ex, 200, "Hello, world".toByteArray(), "text/html; charset=utf-8") }) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertEquals("Hello, world", ok.text)
            assertEquals("text/html; charset=utf-8", ok.contentType)
        }
    }

    @Test
    fun iso88591HeaderDecodesTheBody() {
        serve(
            { ex -> respond(ex, 200, byteArrayOf('A'.code.toByte(), 0xE9.toByte()), "text/html; charset=ISO-8859-1") },
        ) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertEquals("A\u00E9", ok.text)
        }
    }

    @Test
    fun metaCharsetInFirstBytesDecodesTheBody() {
        val head = "<html><head><meta charset=\"windows-1252\"></head><body>"
        val tail = "</body></html>"
        val bytes = head.toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0x93.toByte()) +
            tail.toByteArray(Charsets.ISO_8859_1)
        serve({ ex -> respond(ex, 200, bytes, "text/html") }) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertTrue(ok.text.contains("\u201C"), "expected a curly quote in ${ok.text}")
        }
    }

    @Test
    fun singleQuotedMetaCharsetInFirstBytesDecodesTheBody() {
        val head = "<html><head><meta charset='windows-1252'></head><body>"
        val tail = "</body></html>"
        val bytes = head.toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0xE9.toByte()) +
            tail.toByteArray(Charsets.ISO_8859_1)
        serve({ ex -> respond(ex, 200, bytes, "text/html") }) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertTrue(ok.text.contains("\u00E9"), "expected e-acute in ${ok.text}")
        }
    }

    @Test
    fun singleQuotedHttpEquivMetaCharsetInFirstBytesDecodesTheBody() {
        val head = "<html><head><meta http-equiv='Content-Type' content='text/html; charset=windows-1252'></head><body>"
        val tail = "</body></html>"
        val bytes = head.toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0xE9.toByte()) +
            tail.toByteArray(Charsets.ISO_8859_1)
        serve({ ex -> respond(ex, 200, bytes, "text/html") }) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertTrue(ok.text.contains("\u00E9"), "expected e-acute in ${ok.text}")
        }
    }

    @Test
    fun relativeLocationRedirectIsFollowed() {
        serve(
            { ex ->
                if (ex.requestURI.path == "/final") {
                    respond(ex, 200, "landed".toByteArray(), "text/html; charset=utf-8")
                } else {
                    empty(ex, 301, "/final")
                }
            },
        ) { base ->
            val ok = TextFetcher.fetch(base) as TextFetch.Ok
            assertEquals("landed", ok.text)
        }
    }

    @Test
    fun sixRedirectsGiveTooManyRedirects() {
        serve({ ex -> empty(ex, 302, "/again") }) { base ->
            assertEquals(TextFetch.Failed("too many redirects"), TextFetcher.fetch(base))
        }
    }

    @Test
    fun notFoundGivesHttp404() {
        serve({ ex -> empty(ex, 404) }) { base ->
            assertEquals(TextFetch.Failed("HTTP 404"), TextFetcher.fetch(base))
        }
    }

    @Test
    fun declaredContentLengthAboveLimitGivesTooLarge() {
        serve(
            { ex ->
                ex.sendResponseHeaders(200, 5000L)
                ex.responseBody.use { it.write(ByteArray(5000)) }
            },
        ) { base ->
            assertEquals(TextFetch.Failed("too large"), TextFetcher.fetch(base, maxBytes = 1000))
        }
    }

    @Test
    fun chunkedBodyAboveLimitGivesTooLarge() {
        serve(
            { ex ->
                ex.sendResponseHeaders(200, 0)
                ex.responseBody.use { stream ->
                    repeat(20) { stream.write(ByteArray(1024)) }
                }
            },
        ) { base ->
            assertEquals(TextFetch.Failed("too large"), TextFetcher.fetch(base, maxBytes = 1000))
        }
    }

    @Test
    fun nonHttpSchemeGivesBadUrl() {
        assertEquals(TextFetch.Failed("bad url"), TextFetcher.fetch("ftp://x.test/a"))
    }

    @Test
    fun userAgentAndRefererAreSent() {
        val seenAgent = AtomicReference<String?>(null)
        val seenReferer = AtomicReference<String?>(null)
        val seenAccept = AtomicReference<String?>(null)
        serve(
            { ex ->
                seenAgent.set(ex.requestHeaders.getFirst("User-Agent"))
                seenReferer.set(ex.requestHeaders.getFirst("Referer"))
                seenAccept.set(ex.requestHeaders.getFirst("Accept"))
                respond(ex, 200, "ok".toByteArray(), "text/html; charset=utf-8")
            },
        ) { base ->
            TextFetcher.fetch(base, referer = "https://news.test/story/1")
            assertEquals(ImageFetcher.USER_AGENT, seenAgent.get())
            assertEquals("https://news.test/story/1", seenReferer.get())
            assertEquals(
                "text/html,application/xhtml+xml,application/xml,application/json;q=0.9,*/*;q=0.8",
                seenAccept.get(),
            )
        }
    }

    @Test
    fun slowServerGivesTimeout() {
        serve(
            { ex ->
                try {
                    Thread.sleep(1500)
                    respond(ex, 200, "late".toByteArray(), "text/html; charset=utf-8")
                } catch (_: Exception) {
                    // client timed out
                }
            },
        ) { base ->
            assertEquals(
                TextFetch.Failed("timeout"),
                TextFetcher.fetch(base, readTimeoutMs = 300, connectTimeoutMs = 300),
            )
        }
    }

    @Test
    fun charsetOfHandlesMissingQuotedUnknownAndKnownNames() {
        assertEquals(Charsets.UTF_8.name(), TextFetcher.charsetOf(null).name())
        assertEquals(Charsets.UTF_8.name(), TextFetcher.charsetOf("").name())
        assertEquals(Charsets.UTF_8.name(), TextFetcher.charsetOf("text/html").name())
        assertEquals(Charsets.ISO_8859_1.name(), TextFetcher.charsetOf("text/html; charset=ISO-8859-1").name())
        assertEquals(Charsets.UTF_8.name(), TextFetcher.charsetOf("text/html; Charset=\"utf-8\"").name())
        assertEquals(Charsets.UTF_8.name(), TextFetcher.charsetOf("text/html; charset=bogus-9").name())
        assertEquals("windows-1252", TextFetcher.charsetOf("text/html; charset=\"windows-1252\"").name().lowercase())
    }
}
