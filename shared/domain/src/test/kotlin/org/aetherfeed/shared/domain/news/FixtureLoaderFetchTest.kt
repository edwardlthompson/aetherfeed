package org.aetherfeed.shared.domain.news

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpHandler
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        Thread(runnable, "iris-fixture-loader-test").apply { isDaemon = true }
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

class FixtureLoaderFetchTest {

    @Test
    fun smallRssIsReturnedExactly() {
        val rss = "<rss version=\"2.0\"><channel><title>T</title></channel></rss>"
        serve({ ex -> respond(ex, 200, rss.toByteArray(), "application/rss+xml") }) { base ->
            assertEquals(rss, FixtureLoader.fetchRealFeed(base))
        }
    }

    @Test
    fun hugeBodyIsRejectedWithoutReadingItAll() {
        serve(
            { ex ->
                ex.sendResponseHeaders(200, 13_000_000L)
                ex.responseBody.use { it.write(ByteArray(13_000_000)) }
            },
        ) { base ->
            assertNull(FixtureLoader.fetchRealFeed(base))
        }
    }

    @Test
    fun notFoundGivesNull() {
        serve({ ex -> empty(ex, 404) }) { base ->
            assertNull(FixtureLoader.fetchRealFeed(base))
        }
    }

    @Test
    fun headerCharsetDecodesTheBody() {
        val bytes = byteArrayOf('A'.code.toByte(), 0xE9.toByte())
        serve({ ex -> respond(ex, 200, bytes, "text/xml; charset=ISO-8859-1") }) { base ->
            assertTrue(FixtureLoader.fetchRealFeed(base)?.contains("\u00E9") == true)
        }
    }

    @Test
    fun relativeLocationRedirectIsFollowed() {
        serve(
            { ex ->
                if (ex.requestURI.path == "/final") {
                    respond(ex, 200, "landed".toByteArray(), "application/rss+xml")
                } else {
                    empty(ex, 302, "/final")
                }
            },
        ) { base ->
            assertEquals("landed", FixtureLoader.fetchRealFeed(base))
        }
    }

    @Test
    fun nonHttpSchemeGivesNull() {
        assertNull(FixtureLoader.fetchRealFeed("ftp://x.test/a"))
    }

    @Test
    fun slowServerTimesOutQuickly() {
        serve(
            { ex ->
                try {
                    Thread.sleep(2000)
                    respond(ex, 200, "late".toByteArray(), "application/rss+xml")
                } catch (_: Exception) {
                    // client timed out
                }
            },
        ) { base ->
            val start = System.currentTimeMillis()
            assertNull(FixtureLoader.fetchRealFeed(base, timeoutMs = 300))
            assertTrue(System.currentTimeMillis() - start < 5000, "call took too long")
        }
    }
}
