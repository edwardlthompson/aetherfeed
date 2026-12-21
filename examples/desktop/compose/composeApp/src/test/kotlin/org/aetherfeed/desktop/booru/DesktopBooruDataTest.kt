package org.aetherfeed.desktop.booru

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlin.io.path.deleteRecursively
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.booru.BooruFetch
import org.aetherfeed.shared.domain.booru.BooruSearchQuery
import org.aetherfeed.shared.domain.booru.BooruSource
import org.aetherfeed.shared.domain.booru.BooruSourceKind
import org.aetherfeed.shared.domain.booru.saveFileName

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class DesktopBooruDataTest {
    private val first = BooruSource("one", "https://one.test", BooruSourceKind.Gelbooru)
    private val second = BooruSource("two", "https://two.test", BooruSourceKind.Generic)

    private fun post(id: String, sourceId: String): BooruPost = BooruPost(
        id = id,
        sourceId = sourceId,
        remoteId = id.substringAfterLast('-'),
        fileUrl = "https://$sourceId.test/files/$id.jpg",
        previewUrl = "https://$sourceId.test/previews/$id.jpg",
        tags = listOf("sky", "cloud"),
        localPath = null,
        sampleUrl = "https://$sourceId.test/samples/$id.jpg",
    )

    private fun withServer(handler: (HttpExchange) -> Unit, block: (Int) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val executor = Executors.newCachedThreadPool { runnable ->
            Thread(runnable).apply { isDaemon = true }
        }
        server.executor = executor
        server.createContext("/") { exchange ->
            try {
                handler(exchange)
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            block(server.address.port)
        } finally {
            server.stop(0)
            executor.shutdownNow()
        }
    }

    private fun photoHandler(
        bytes: ByteArray,
        status: Int = 200,
        contentType: String = "image/jpeg",
    ): (HttpExchange) -> Unit = { exchange ->
        exchange.responseHeaders.add("Content-Type", contentType)
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun withTempDir(block: (File) -> Unit) {
        val path = Files.createTempDirectory("aetherfeed-booru-save-")
        try {
            block(path.toFile())
        } finally {
            path.deleteRecursively()
        }
    }

    private fun savePost(port: Int, id: String = "safebooru-1"): BooruPost = BooruPost(
        id = id,
        sourceId = "safebooru",
        remoteId = "1",
        fileUrl = "http://127.0.0.1:$port/files/a.jpg",
        previewUrl = null,
        tags = listOf("sky"),
        localPath = null,
        sampleUrl = null,
    )

    @Test
    fun loadAllJoinsPostsInSourceOrderAndKeepsFirstDuplicate() {
        val a = post("one-1", "one")
        val b = post("one-2", "one")
        val duplicate = post("one-1", "two")
        val c = post("two-3", "two")
        val result = DesktopBooruLoader.loadAll(
            sources = listOf(first, second),
            query = BooruSearchQuery(emptyList(), 1, 20),
            search = { source, _ ->
                BooruFetch.Ok(if (source.id == "one") listOf(a, b) else listOf(duplicate, c))
            },
        )
        assertEquals(listOf(a, b, c), result.posts)
        assertEquals(emptyList(), result.failures)
    }

    @Test
    fun failedSourceIsReportedAndRemainingSourcesStillRun() {
        val kept = post("two-1", "two")
        val result = DesktopBooruLoader.loadAll(
            sources = listOf(first, second),
            search = { source, _ ->
                if (source.id == "one") BooruFetch.Failed("HTTP 500")
                else BooruFetch.Ok(listOf(kept))
            },
        )
        assertEquals(listOf(kept), result.posts)
        assertEquals(listOf("one: HTTP 500"), result.failures)
    }

    @Test
    fun throwingSearchIsReportedAndDoesNotStopTheNextSource() {
        val kept = post("two-1", "two")
        var secondCalled = false
        val result = DesktopBooruLoader.loadAll(
            sources = listOf(first, second),
            search = { source, _ ->
                if (source.id == "one") throw IllegalStateException("boom")
                secondCalled = true
                BooruFetch.Ok(listOf(kept))
            },
        )
        assertTrue(secondCalled, "second source was skipped")
        assertEquals(listOf(kept), result.posts)
        assertEquals(listOf("one: error: IllegalStateException"), result.failures)
    }

    @Test
    fun noSourcesGiveAnEmptyResult() {
        val result = DesktopBooruLoader.loadAll(sources = emptyList()) { _, _ -> BooruFetch.Ok(emptyList()) }
        assertEquals(emptyList(), result.posts)
        assertEquals(emptyList(), result.failures)
    }

    @Test
    fun saveWritesTheBytesWithTheSafeNameAndLeavesNoPartFile() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        withServer(photoHandler(bytes)) { port ->
            withTempDir { dir ->
                val target = savePost(port)
                val result = DesktopBooruSave.save(target, dir)
                assertTrue(result is DesktopSaveResult.Saved, "expected Saved, got $result")
                val file = result.file
                assertEquals(saveFileName(target), file.name)
                assertEquals(dir, file.parentFile)
                assertTrue(bytes.contentEquals(file.readBytes()), "saved bytes differ")
                assertEquals(4L, result.bytes)
                assertTrue(dir.listFiles()?.none { it.name.endsWith(".part") } == true, ".part left behind")
            }
        }
    }

    @Test
    fun secondSaveUsesTheFirstFreeCopyAndNeverOverwrites() {
        val bytes = byteArrayOf(9, 8, 7, 6)
        withServer(photoHandler(bytes)) { port ->
            withTempDir { dir ->
                val target = savePost(port)
                val firstResult = DesktopBooruSave.save(target, dir)
                assertTrue(firstResult is DesktopSaveResult.Saved, "first save failed: $firstResult")
                val secondResult = DesktopBooruSave.save(target, dir)
                assertTrue(secondResult is DesktopSaveResult.Saved, "second save failed: $secondResult")
                val name = saveFileName(target)
                val copy = name.substringBeforeLast(".") + "-1." + name.substringAfterLast(".")
                assertEquals(copy, secondResult.file.name)
                assertEquals(2, dir.listFiles()?.size)
                assertTrue(firstResult.file.readBytes().contentEquals(bytes), "first file changed")
                assertTrue(secondResult.file.readBytes().contentEquals(bytes), "second file differs")
            }
        }
    }

    @Test
    fun http404WritesNothing() {
        withServer(photoHandler(byteArrayOf(1, 2, 3, 4), status = 404)) { port ->
            withTempDir { dir ->
                val result = DesktopBooruSave.save(savePost(port), dir)
                assertEquals(DesktopSaveResult.Failed("HTTP 404"), result)
                assertEquals(emptyList(), dir.listFiles()?.toList().orEmpty())
            }
        }
    }

    @Test
    fun htmlContentTypeIsRejected() {
        withServer(photoHandler(byteArrayOf(1, 2, 3, 4), contentType = "text/html")) { port ->
            withTempDir { dir ->
                val result = DesktopBooruSave.save(savePost(port), dir)
                assertTrue(result is DesktopSaveResult.Failed, "expected Failed, got $result")
                assertTrue(result.reason.startsWith("wrong content type"), "reason was ${result.reason}")
                assertEquals(emptyList(), dir.listFiles()?.toList().orEmpty())
            }
        }
    }

    @Test
    fun tooSmallMaxBytesIsRejected() {
        withServer(photoHandler(byteArrayOf(1, 2, 3, 4))) { port ->
            withTempDir { dir ->
                val result = DesktopBooruSave.save(savePost(port), dir, maxBytes = 2)
                assertEquals(DesktopSaveResult.Failed("too large"), result)
                assertEquals(emptyList(), dir.listFiles()?.toList().orEmpty())
            }
        }
    }

    @Test
    fun aPlainFileAsDirectoryCannotBeCreated() {
        withServer(photoHandler(byteArrayOf(1, 2, 3, 4))) { port ->
            val path = Files.createTempFile("aetherfeed-booru-plain-", ".tmp")
            try {
                val result = DesktopBooruSave.save(savePost(port), path.toFile())
                assertEquals(DesktopSaveResult.Failed("cannot create folder"), result)
            } finally {
                Files.deleteIfExists(path)
            }
        }
    }
}
