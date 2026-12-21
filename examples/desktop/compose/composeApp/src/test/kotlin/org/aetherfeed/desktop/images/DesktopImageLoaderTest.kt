package org.aetherfeed.desktop.images

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.aetherfeed.shared.domain.media.ImageStats
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface

class DesktopImageLoaderTest {
    private fun resetState() {
        ImageStats.reset()
        DesktopImageLoader.cacheClear()
    }

    private fun solidPng(width: Int, height: Int): ByteArray {
        val surface = Surface.makeRasterN32Premul(width, height)
        surface.canvas.clear(0xFFFF00FF.toInt())
        val image = surface.makeImageSnapshot()
        val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "png encode failed" }
        return data.bytes
    }

    private fun solidBitmap(width: Int, height: Int): ImageBitmap {
        val surface = Surface.makeRasterN32Premul(width, height)
        surface.canvas.clear(0xFFFF00FF.toInt())
        return surface.makeImageSnapshot().toComposeImageBitmap()
    }

    private suspend fun <T> withPhotoServer(
        body: ByteArray,
        contentType: String = "image/png",
        status: Int = 200,
        hits: AtomicInteger = AtomicInteger(0),
        block: suspend (String) -> T,
    ): T {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.createContext("/photo") { exchange ->
            hits.incrementAndGet()
            if (contentType.isNotEmpty()) {
                exchange.responseHeaders.set("Content-Type", contentType)
            }
            if (status == 200) {
                exchange.sendResponseHeaders(status, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            } else {
                exchange.sendResponseHeaders(status, -1)
            }
            exchange.close()
        }
        server.executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "iris-photo-server").apply { isDaemon = true }
        }
        server.start()
        try {
            return block("http://127.0.0.1:${server.address.port}/photo")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun decodeScalesDownAndLeavesSmallerImagesAlone() {
        resetState()
        val bytes = solidPng(2000, 1000)
        val scaled = assertNotNull(DesktopImageLoader.decode(bytes, 800))
        assertEquals(800, scaled.width)
        assertEquals(400, scaled.height)
        val full = assertNotNull(DesktopImageLoader.decode(bytes, 4000))
        assertEquals(2000, full.width)
        assertEquals(1000, full.height)
    }

    @Test
    fun decodeRejectsHtmlAndEmptyBytes() {
        resetState()
        assertNull(DesktopImageLoader.decode("<html>nope</html>".toByteArray(), 800))
        assertNull(DesktopImageLoader.decode(ByteArray(0), 800))
    }

    @Test
    fun loadFromLocalServerCachesAndCountsOneHit() = runBlocking {
        resetState()
        val bytes = solidPng(2000, 1000)
        val hits = AtomicInteger(0)
        withPhotoServer(body = bytes, hits = hits) { url ->
            val first = assertNotNull(DesktopImageLoader.load(url, null, 800) as? DesktopImageResult.Ready)
            assertEquals(800, first.bitmap.width)
            assertEquals(400, first.bitmap.height)
            val second = assertNotNull(DesktopImageLoader.load(url, null, 800) as? DesktopImageResult.Ready)
            assertEquals(800, second.bitmap.width)
        }
        assertEquals(1, hits.get(), "server must be reached only once")
        assertEquals(1, ImageStats.snapshot().loaded)
    }

    @Test
    fun load404ReportsFailureStats() = runBlocking {
        resetState()
        withPhotoServer(body = ByteArray(0), status = 404) { url ->
            val result = DesktopImageLoader.load(url, null, 800)
            assertEquals(DesktopImageResult.Failed("HTTP 404"), result)
        }
        val snapshot = ImageStats.snapshot()
        assertEquals(1, snapshot.failed)
        assertEquals("HTTP 404", snapshot.lastFailure)
    }

    @Test
    fun loadHtmlContentTypeIsRejected() = runBlocking {
        resetState()
        withPhotoServer(body = solidPng(20, 10), contentType = "text/html") { url ->
            val result = DesktopImageLoader.load(url, null, 800)
            val failed = assertNotNull(result as? DesktopImageResult.Failed)
            assertTrue(failed.reason.startsWith("wrong content type"), "reason was ${failed.reason}")
        }
    }

    @Test
    fun loadGarbageBytesCannotBeDecoded() = runBlocking {
        resetState()
        withPhotoServer(body = "not an image".toByteArray()) { url ->
            val result = DesktopImageLoader.load(url, null, 800)
            assertEquals(DesktopImageResult.Failed("could not decode"), result)
        }
    }

    @Test
    fun cachedBitmapLoadsWithoutAnyNetwork() = runBlocking {
        resetState()
        val url = "http://127.0.0.1:1/x.jpg"
        DesktopImageLoader.cachePut(DesktopImageLoader.keyFor(url, 1600), solidBitmap(120, 60))
        val result = DesktopImageLoader.load(url, null, 1600)
        val ready = assertNotNull(result as? DesktopImageResult.Ready)
        assertEquals(120, ready.bitmap.width)
        assertEquals(60, ready.bitmap.height)
    }
}
