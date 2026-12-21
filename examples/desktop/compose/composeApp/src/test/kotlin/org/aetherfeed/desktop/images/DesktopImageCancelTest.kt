package org.aetherfeed.desktop.images

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.cancelAndJoin
import org.aetherfeed.shared.domain.media.ImageStats

class DesktopImageCancelTest {

    private fun withServer(
        sleepMs: Long = 0L,
        status: Int = 200,
        block: (Int) -> Unit,
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val executor = Executors.newCachedThreadPool { runnable ->
            Thread(runnable).apply { isDaemon = true }
        }
        server.executor = executor
        server.createContext("/") { exchange ->
            try {
                if (sleepMs > 0) Thread.sleep(sleepMs)
                val bytes = byteArrayOf(1, 2, 3, 4)
                exchange.responseHeaders.add("Content-Type", "image/jpeg")
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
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

    @Test
    fun cancelledLoadRecordsNoFailureAndNoInFlight() {
        ImageStats.reset()
        DesktopImageLoader.cacheClear()
        withServer(sleepMs = 700L) { port ->
            runBlocking {
                val job = launch(Dispatchers.Default) {
                    DesktopImageLoader.load("http://127.0.0.1:$port/slow.jpg", null, 300)
                }
                delay(300)
                job.cancelAndJoin()
            }
        }
        assertEquals(0, ImageStats.snapshot().inFlight)
        assertEquals("", ImageStats.snapshot().lastFailure)
    }

    @Test
    fun normalFailureStillCounts() {
        ImageStats.reset()
        DesktopImageLoader.cacheClear()
        withServer(status = 404) { port ->
            runBlocking {
                val result = DesktopImageLoader.load("http://127.0.0.1:$port/missing.jpg", null, 300)
                assertTrue(result is DesktopImageResult.Failed, "expected Failed, got $result")
                assertEquals("HTTP 404", result.reason)
            }
        }
        assertEquals(1, ImageStats.snapshot().failed)
        assertEquals(0, ImageStats.snapshot().inFlight)
        assertEquals("HTTP 404", ImageStats.snapshot().lastFailure)
    }
}
