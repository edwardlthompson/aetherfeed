package org.aetherfeed.shared.domain.booru

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Test-first for BooruClient, using a loopback HttpServer (JDK only). */
class BooruClientTest {

    private class Stub(
        val body: String,
        val status: Int = 200,
    ) {
        var sawPath: String = ""
        var sawRawQuery: String = ""

        fun <T> use(block: (BooruSource) -> T): T {
            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            val executor = Executors.newCachedThreadPool { r ->
                Thread(r).apply { isDaemon = true }
            }
            server.executor = executor
            server.createContext("/") { exchange: HttpExchange ->
                sawPath = exchange.requestURI.path
                sawRawQuery = exchange.requestURI.rawQuery ?: ""
                val bytes = body.toByteArray(Charsets.UTF_8)
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.start()
            try {
                val source = BooruSource(
                    id = "stub",
                    baseUrl = "http://127.0.0.1:${server.address.port}",
                    kind = BooruSourceKind.Generic,
                )
                return block(source)
            } finally {
                server.stop(0)
                executor.shutdownNow()
            }
        }
    }

    private val gelbooruJson =
        """[{"id":1,"file_url":"https://img.test/1.jpg","tags":"cat"}]"""
    private val moebooruJson =
        """{"posts":[{"id":2,"file_url":"https://img.test/2.jpg","tags":"dog"}]}"""
    private val danbooruJson =
        """[{"id":3,"tag_string":"sky cloud","file_url":"https://img.test/3.jpg"}]"""

    @Test
    fun gelbooruSearchFetchesTheBuiltUrlAndParsesPosts() {
        val stub = Stub(gelbooruJson)
        stub.use { source ->
            val gelbooru = source.copy(kind = BooruSourceKind.Gelbooru)
            val result = BooruClient.search(gelbooru, BooruSearchQuery(listOf("cat", "safe"), 2, 20))
            assertTrue(result is BooruFetch.Ok, "$result")
            assertEquals(1, result.posts.size)
            assertEquals("stub:1", result.posts[0].id)
            assertEquals("/index.php", stub.sawPath)
            assertEquals(
                "page=dapi&s=post&q=index&json=1&limit=20&pid=1&tags=cat+safe",
                stub.sawRawQuery,
            )
        }
    }

    @Test
    fun genericSearchFetchesTheBuiltUrlAndParsesThePostsObject() {
        val stub = Stub(moebooruJson)
        stub.use { source ->
            val result = BooruClient.search(source, BooruSearchQuery(emptyList(), 1, 20))
            assertTrue(result is BooruFetch.Ok, "$result")
            assertEquals(1, result.posts.size)
            assertEquals("stub:2", result.posts[0].id)
            assertEquals("/post.json", stub.sawPath)
            assertEquals("limit=20&page=1", stub.sawRawQuery)
        }
    }

    @Test
    fun danbooruSearchUsesTheDanbooruParser() {
        val stub = Stub(danbooruJson)
        stub.use { source ->
            val danbooru = source.copy(kind = BooruSourceKind.Danbooru)
            val result = BooruClient.search(danbooru, BooruSearchQuery(listOf("sky"), 1, 20))
            assertTrue(result is BooruFetch.Ok, "$result")
            assertEquals(1, result.posts.size)
            assertEquals(listOf("sky", "cloud"), result.posts[0].tags)
            assertEquals("/posts.json", stub.sawPath)
            assertEquals("tags=sky&page=1&limit=20", stub.sawRawQuery)
        }
    }

    @Test
    fun httpErrorPassesThroughAsFailed() {
        Stub("nope", status = 500).use { source ->
            val result = BooruClient.search(source)
            assertEquals(BooruFetch.Failed("HTTP 500"), result)
        }
    }

    @Test
    fun htmlErrorPageWithStatus200GivesUnexpectedResponse() {
        Stub("<html><body>not json</body></html>").use { source ->
            val result = BooruClient.search(source)
            assertEquals(BooruFetch.Failed("unexpected response"), result)
        }
    }

    @Test
    fun emptyArrayGivesOkWithNoPosts() {
        Stub("[]").use { source ->
            val result = BooruClient.search(source)
            assertTrue(result is BooruFetch.Ok, "$result")
            assertEquals(emptyList(), result.posts)
        }
    }

    @Test
    fun blankBodyGivesOkWithNoPosts() {
        Stub("   ").use { source ->
            val result = BooruClient.search(source)
            assertTrue(result is BooruFetch.Ok, "$result")
            assertEquals(emptyList(), result.posts)
        }
    }
}
