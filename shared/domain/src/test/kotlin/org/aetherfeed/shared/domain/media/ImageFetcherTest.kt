package org.aetherfeed.shared.domain.media

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImageFetcherTest {

    private lateinit var server: HttpServer
    private lateinit var base: String
    private val seenAgent = AtomicReference<String?>(null)
    private val seenReferer = AtomicReference<String?>(null)

    @BeforeTest
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.start()
        base = "http://127.0.0.1:${server.address.port}"
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
    }

    private fun record(exchange: HttpExchange) {
        seenAgent.set(exchange.requestHeaders.getFirst("User-Agent"))
        seenReferer.set(exchange.requestHeaders.getFirst("Referer"))
    }

    private fun send(
        exchange: HttpExchange,
        status: Int,
        type: String?,
        body: ByteArray,
        contentLength: Long = body.size.toLong(),
    ) {
        if (type != null) exchange.responseHeaders.set("Content-Type", type)
        exchange.sendResponseHeaders(status, contentLength)
        exchange.responseBody.use { it.write(body) }
        exchange.close()
    }

    @Test
    fun okWithBinaryBody() {
        server.createContext("/ok") { ex ->
            record(ex)
            send(ex, 200, "application/octet-stream", byteArrayOf(1, 2, 3, 4))
        }
        val result = ImageFetcher.fetch("$base/ok")
        assertTrue(result is ImageFetch.Ok, "expected Ok, got $result")
        assertEquals(listOf<Byte>(1, 2, 3, 4), (result as ImageFetch.Ok).bytes.toList())
        assertEquals("application/octet-stream", result.contentType)
    }

    @Test
    fun notFoundGivesHttp404() {
        server.createContext("/missing") { ex ->
            record(ex)
            send(ex, 404, "text/plain", "nope".toByteArray())
        }
        assertEquals(
            ImageFetch.Failed("HTTP 404"),
            ImageFetcher.fetch("$base/missing"),
        )
    }

    @Test
    fun textContentTypeIsRejected() {
        server.createContext("/html") { ex ->
            record(ex)
            send(ex, 200, "text/html", "<html></html>".toByteArray())
        }
        val result = ImageFetcher.fetch("$base/html")
        assertTrue(result is ImageFetch.Failed, "expected Failed, got $result")
        assertTrue(
            (result as ImageFetch.Failed).reason.startsWith("wrong content type"),
            "reason was ${result.reason}",
        )
    }

    @Test
    fun knownContentLengthOverBudgetIsRejected() {
        val body = ByteArray(2000) { 7 }
        server.createContext("/big") { ex ->
            record(ex)
            send(ex, 200, "application/octet-stream", body)
        }
        assertEquals(
            ImageFetch.Failed("too large"),
            ImageFetcher.fetch("$base/big", maxBytes = 1000),
        )
    }

    @Test
    fun chunkedBodyOverBudgetIsRejected() {
        val body = ByteArray(2000) { 7 }
        server.createContext("/chunked") { ex ->
            record(ex)
            send(ex, 200, "application/octet-stream", body, contentLength = 0)
        }
        assertEquals(
            ImageFetch.Failed("too large"),
            ImageFetcher.fetch("$base/chunked", maxBytes = 1000),
        )
    }

    @Test
    fun redirectOnceIsFollowed() {
        server.createContext("/a") { ex ->
            record(ex)
            ex.responseHeaders.set("Location", "/b")
            ex.sendResponseHeaders(302, -1)
            ex.close()
        }
        server.createContext("/b") { ex ->
            record(ex)
            send(ex, 200, "application/octet-stream", byteArrayOf(9, 8))
        }
        val result = ImageFetcher.fetch("$base/a")
        assertTrue(result is ImageFetch.Ok, "expected Ok, got $result")
        assertEquals(listOf<Byte>(9, 8), (result as ImageFetch.Ok).bytes.toList())
    }

    @Test
    fun endlessRedirectGivesTooManyRedirects() {
        server.createContext("/loop") { ex ->
            ex.responseHeaders.set("Location", "/loop")
            ex.sendResponseHeaders(302, -1)
            ex.close()
        }
        assertEquals(
            ImageFetch.Failed("too many redirects"),
            ImageFetcher.fetch("$base/loop"),
        )
    }

    @Test
    fun userAgentAndRefererAreSentOnEveryHop() {
        server.createContext("/hop") { ex ->
            record(ex)
            send(ex, 200, "application/octet-stream", byteArrayOf(1))
        }
        val result = ImageFetcher.fetch("$base/hop", referer = "https://site.test/page")
        assertTrue(result is ImageFetch.Ok, "expected Ok, got $result")
        assertEquals(ImageFetcher.USER_AGENT, seenAgent.get())
        assertEquals("https://site.test/page", seenReferer.get())
    }

    @Test
    fun badUrlsAreRejected() {
        assertEquals(ImageFetch.Failed("bad url"), ImageFetcher.fetch("ftp://x"))
        assertEquals(ImageFetch.Failed("bad url"), ImageFetcher.fetch("not a url"))
    }

    @Test
    fun slowBodyGivesTimeout() {
        server.createContext("/slow") { ex ->
            record(ex)
            ex.sendResponseHeaders(200, 4L)
            Thread.sleep(1500)
            ex.responseBody.use { it.write(byteArrayOf(1, 2, 3, 4)) }
            ex.close()
        }
        assertEquals(
            ImageFetch.Failed("timeout"),
            ImageFetcher.fetch("$base/slow", readTimeoutMs = 300),
        )
    }
}
