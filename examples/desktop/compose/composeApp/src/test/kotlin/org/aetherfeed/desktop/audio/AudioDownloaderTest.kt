package org.aetherfeed.desktop.audio

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AudioDownloaderTest {
    private fun <T> withTempDir(block: (File) -> T): T {
        val dir = Files.createTempDirectory("aetherfeed-audio-test").toFile()
        try {
            return block(dir)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun <T> withAudioServer(
        hits: AtomicInteger = AtomicInteger(0),
        handler: (HttpExchange, Int) -> Unit,
        block: (String) -> T,
    ): T {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        val port = server.address.port
        server.createContext("/") { exchange ->
            hits.incrementAndGet()
            try {
                handler(exchange, port)
            } finally {
                exchange.close()
            }
        }
        server.executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "iris-audio-server").apply { isDaemon = true }
        }
        server.start()
        try {
            return block("http://127.0.0.1:$port")
        } finally {
            server.stop(0)
        }
    }

    private fun <T> withRawServer(hits: AtomicInteger, handler: (InputStream, OutputStream, Int) -> Unit, block: (String) -> T): T {
        val ss = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        val port = ss.localPort
        val t = Thread({
            while (!ss.isClosed) {
                val conn = try { ss.accept() } catch (e: Exception) { break }
                hits.incrementAndGet()
                val inStream = conn.getInputStream()
                val outStream = conn.getOutputStream()
                try { handler(inStream, outStream, port) } finally { conn.close() }
            }
        }, "raw-server").apply { isDaemon = true; start() }
        return try { block("http://127.0.0.1:$port") } finally { ss.close(); t.join(500) }
    }

    /** Consume an HTTP request head (up to and including the blank line). */
    private fun readRequestHead(input: InputStream) {
        val tail = ByteArray(4)
        var count = 0
        while (count < 4) {
            val b = input.read()
            if (b == -1) return
            tail[count++] = b.toByte()
        }
        while (true) {
            if (tail[0] == 0x0D.toByte() && tail[1] == 0x0A.toByte() &&
                tail[2] == 0x0D.toByte() && tail[3] == 0x0A.toByte()
            ) return
            val b = input.read()
            if (b == -1) return
            tail[0] = tail[1]
            tail[1] = tail[2]
            tail[2] = tail[3]
            tail[3] = b.toByte()
        }
    }

    private fun writeAudio(exchange: HttpExchange, body: ByteArray, contentType: String = "audio/mpeg") {
        exchange.responseHeaders.set("Content-Type", contentType)
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
    }

    private fun writeStatus(exchange: HttpExchange, status: Int, location: String? = null) {
        if (location != null) exchange.responseHeaders.set("Location", location)
        exchange.sendResponseHeaders(status, -1)
    }

    private fun makeFile(dir: File, name: String, size: Int, ageMs: Long, now: Long): File {
        val file = File(dir, name)
        file.writeBytes(ByteArray(size) { (it % 251).toByte() })
        file.setLastModified(now - ageMs)
        return file
    }

    // ---- fileFor ----

    @Test
    fun fileForIsStableAndDiffersPerAddress() {
        val dir = File("C:\\temp\\never-used-aetherfeed-cache")
        val url = "https://example.com/audio/ep.mp3"
        val a = AudioDownloader.fileFor(url, dir)
        val b = AudioDownloader.fileFor(url, dir)
        assertEquals(a, b)
        val c = AudioDownloader.fileFor("https://example.com/audio/other.mp3", dir)
        assertFalse(a == c)
        assertEquals(dir, a.parentFile)
    }

    @Test
    fun fileForUsesQueryCutExtensionInLowerCase() {
        val dir = File("C:\\temp\\never-used-aetherfeed-cache")
        val mp3 = AudioDownloader.fileFor("https://example.com/audio/ep.mp3?x=1", dir).name
        assertTrue(Regex("[0-9a-f]{16}\\.mp3").matches(mp3), "name was $mp3")
        assertEquals("m4a", AudioDownloader.fileFor("https://example.com/ep.M4A", dir).extension)
        assertEquals("mp3", AudioDownloader.fileFor("https://example.com/stream", dir).extension)
        assertEquals("mp3", AudioDownloader.fileFor("https://example.com/a.exe", dir).extension)
        assertEquals("flac", AudioDownloader.fileFor("https://example.com/x/song.flac#frag", dir).extension)
        assertEquals("opus", AudioDownloader.fileFor("https://example.com/x/song.opus?z=2", dir).extension)
    }

    // ---- download ----

    @Test
    fun downloadWritesTheWholeFileWithProgressAndACacheHit() {
        withTempDir { dir ->
            val body = ByteArray(300_000) { (it % 251).toByte() }
            val hits = AtomicInteger(0)
            withAudioServer(hits = hits, handler = { ex, _ -> writeAudio(ex, body) }) { base ->
                val url = "$base/ep.mp3"
                val progress = mutableListOf<Int>()
                val first = AudioDownloader.download(url, dir = dir, onProgress = { progress.add(it) })
                val ready = assertNotNull(first as? AudioDownload.Ready)
                assertEquals(AudioDownloader.fileFor(url, dir), ready.file)
                assertEquals(body.size.toLong(), ready.file.length())
                assertTrue(body.contentEquals(ready.file.readBytes()))
                assertTrue(progress.isNotEmpty(), "progress must be reported")
                assertTrue(progress.zipWithNext().all { (a, b) -> b >= a }, "progress decreased: $progress")
                assertEquals(100, progress.last())
                assertTrue(dir.listFiles().none { it.name.endsWith(".part") }, ".part file left behind")

                val secondProgress = mutableListOf<Int>()
                val second = AudioDownloader.download(url, dir = dir, onProgress = { secondProgress.add(it) })
                val secondReady = assertNotNull(second as? AudioDownload.Ready)
                assertEquals(ready.file, secondReady.file)
                assertEquals(listOf(100), secondProgress)
                assertEquals(1, hits.get(), "second call must not reach the server")
            }
        }
    }

    @Test
    fun downloadFollowsRelativeThenAbsoluteRedirects() {
        withTempDir { dir ->
            val body = ByteArray(12_345) { (it % 251).toByte() }
            withAudioServer(handler = { ex, port ->
                when (ex.requestURI.path) {
                    "/a" -> writeStatus(ex, 302, "b")
                    "/b" -> writeStatus(ex, 302, "http://127.0.0.1:$port/final.mp3")
                    else -> writeAudio(ex, body)
                }
            }) { base ->
                val url = "$base/a"
                val ready = assertNotNull(AudioDownloader.download(url, dir = dir) as? AudioDownload.Ready)
                assertTrue(body.contentEquals(ready.file.readBytes()))
            }
        }
    }

    @Test
    fun download404FailsAndLeavesNoFile() {
        withTempDir { dir ->
            withAudioServer(handler = { ex, _ -> writeStatus(ex, 404) }) { base ->
                val result = AudioDownloader.download("$base/missing.mp3", dir = dir)
                assertEquals(AudioDownload.Failed("HTTP 404"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
            }
        }
    }

    @Test
    fun downloadRejectsHtmlContentType() {
        withTempDir { dir ->
            withAudioServer(handler = { ex, _ -> writeAudio(ex, "<html>nope</html>".toByteArray(), "text/html") }) { base ->
                val result = AudioDownloader.download("$base/page.mp3", dir = dir)
                val failed = assertNotNull(result as? AudioDownload.Failed)
                assertTrue(failed.reason.startsWith("wrong content type"), "reason was ${failed.reason}")
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
            }
        }
    }

    @Test
    fun downloadDeclaredLengthAboveLimitFailsWithoutAFile() {
        withTempDir { dir ->
            val body = ByteArray(5000) { (it % 251).toByte() }
            withAudioServer(handler = { ex, _ -> writeAudio(ex, body) }) { base ->
                val result = AudioDownloader.download("$base/big.mp3", dir = dir, maxBytes = 1000L)
                assertEquals(AudioDownload.Failed("too large"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
            }
        }
    }

    @Test
    fun downloadUndeclaredLengthAboveLimitFailsWithNoPartFile() {
        withTempDir { dir ->
            val body = ByteArray(5000) { (it % 251).toByte() }
            withAudioServer(handler = { ex, _ ->
                ex.responseHeaders.set("Content-Type", "audio/mpeg")
                ex.sendResponseHeaders(200, 0)
                ex.responseBody.use { it.write(body) }
            }) { base ->
                val result = AudioDownloader.download("$base/chunked.mp3", dir = dir, maxBytes = 1000L)
                assertEquals(AudioDownload.Failed("too large"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "no .part file may be left")
            }
        }
    }

    @Test
    fun downloadRedirectLoopFails() {
        withTempDir { dir ->
            withAudioServer(handler = { ex, port ->
                writeStatus(ex, 302, "http://127.0.0.1:$port/loop")
            }) { base ->
                val result = AudioDownloader.download("$base/loop", dir = dir)
                assertEquals(AudioDownload.Failed("too many redirects"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
            }
        }
    }

    @Test
    fun downloadNonHttpUrlFails() {
        withTempDir { dir ->
            val result = AudioDownloader.download("file:///C:/x.mp3", dir = dir)
            assertEquals(AudioDownload.Failed("bad url"), result)
            assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
        }
    }

    // ---- prune ----

    @Test
    fun pruneDeletesOldestUntilUnderBudget() {
        withTempDir { dir ->
            val now = System.currentTimeMillis()
            val a = makeFile(dir, "0000000000000001.mp3", 400, 400_000L, now)
            val b = makeFile(dir, "0000000000000002.mp3", 400, 300_000L, now)
            val c = makeFile(dir, "0000000000000003.mp3", 400, 200_000L, now)
            val d = makeFile(dir, "0000000000000004.mp3", 400, 100_000L, now)
            val deleted = AudioDownloader.prune(dir, maxTotalBytes = 900L, now = now)
            assertEquals(2, deleted)
            assertFalse(a.exists())
            assertFalse(b.exists())
            assertTrue(c.exists())
            assertTrue(d.exists())
        }
    }

    @Test
    fun pruneNeverDeletesAKeptFile() {
        withTempDir { dir ->
            val now = System.currentTimeMillis()
            val oldest = makeFile(dir, "0000000000000001.mp3", 400, 400_000L, now)
            val b = makeFile(dir, "0000000000000002.mp3", 400, 300_000L, now)
            makeFile(dir, "0000000000000003.mp3", 400, 200_000L, now)
            makeFile(dir, "0000000000000004.mp3", 400, 100_000L, now)
            val deleted = AudioDownloader.prune(
                dir,
                maxTotalBytes = 900L,
                keep = setOf(oldest),
                now = now,
            )
            assertTrue(oldest.exists(), "kept file must survive")
            assertFalse(b.exists())
            assertEquals(2, deleted)
        }
    }

    @Test
    fun pruneDeletesOldPartFilesButKeepsFreshOnes() {
        withTempDir { dir ->
            val now = System.currentTimeMillis()
            val oldPart = makeFile(dir, "000000000000000a.mp3.part", 400, 7_200_000L, now)
            val freshPart = makeFile(dir, "000000000000000b.mp3.part", 400, 60_000L, now)
            val deleted = AudioDownloader.prune(dir, maxTotalBytes = 1_000_000_000L, now = now)
            assertEquals(1, deleted)
            assertFalse(oldPart.exists())
            assertTrue(freshPart.exists())
        }
    }

    @Test
    fun pruneNeverTouchesNonCacheFiles() {
        withTempDir { dir ->
            val now = System.currentTimeMillis()
            val engine = makeFile(dir, "engine.ps1", 400, 400_000L, now)
            val notes = makeFile(dir, "notes.txt", 400, 400_000L, now)
            val cache = makeFile(dir, "0000000000000001.mp3", 400, 400_000L, now)
            val deleted = AudioDownloader.prune(dir, maxTotalBytes = 1L, now = now)
            assertEquals(1, deleted)
            assertFalse(cache.exists())
            assertTrue(engine.exists())
            assertTrue(notes.exists())
        }
    }

    // ---- incomplete body and cancellation ----

    @Test
    fun downloadReadTimeoutInTheBodyReportsTimeout() {
        withTempDir { dir ->
            val release = CountDownLatch(1)
            val hits = AtomicInteger(0)
            withRawServer(hits = hits, handler = { input, output, _ ->
                readRequestHead(input)
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: audio/mpeg\r\nContent-Length: 5000\r\nConnection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.ISO_8859_1))
                output.write(ByteArray(100))
                output.flush()
                release.await(10, TimeUnit.SECONDS)
            }) { base ->
                val started = System.nanoTime()
                val result = try {
                    AudioDownloader.download("$base/slow.mp3", dir = dir, readTimeoutMs = 400)
                } finally {
                    release.countDown()
                }
                val elapsedMs = (System.nanoTime() - started) / 1_000_000L
                assertEquals(AudioDownload.Failed("timeout"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
                assertTrue(
                    dir.listFiles()?.none { it.name.endsWith(".part") } ?: true,
                    "no .part file may be left",
                )
                assertTrue(elapsedMs < 5000L, "took ${elapsedMs}ms, expected under 5s")
            }
        }
    }

    @Test
    fun downloadWithShortDeclaredBodyFailsAndCachesNothing() {
        withTempDir { dir ->
            val hits = AtomicInteger(0)
            val body = ByteArray(3000) { (it % 251).toByte() }
            val headers = "HTTP/1.1 200 OK\r\nContent-Type: audio/mpeg\r\nContent-Length: 5000\r\nConnection: close\r\n\r\n"
            withRawServer(hits = hits, handler = { input, output, _ ->
                readRequestHead(input)
                output.write(headers.toByteArray(Charsets.ISO_8859_1))
                output.write(body)
                output.flush()
            }) { base ->
                val url = "$base/short.mp3"
                assertEquals(AudioDownload.Failed("incomplete"), AudioDownloader.download(url, dir = dir))
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
                assertEquals(AudioDownload.Failed("incomplete"), AudioDownloader.download(url, dir = dir))
                assertEquals(2, hits.get(), "nothing may be cached; the second call must reach the server")
            }
        }
    }

    @Test
    fun downloadCancelledBeforeStartMakesNoRequest() {
        withTempDir { dir ->
            val hits = AtomicInteger(0)
            withAudioServer(hits = hits, handler = { ex, _ ->
                writeAudio(ex, ByteArray(1000))
            }) { base ->
                val result = AudioDownloader.download(
                    "$base/never.mp3",
                    dir = dir,
                    isCancelled = { true },
                )
                assertEquals(AudioDownload.Failed("cancelled"), result)
                assertEquals(0, hits.get(), "no request may reach the server")
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
            }
        }
    }

    @Test
    fun downloadCancelledWhileStreamingLeavesNoFile() {
        withTempDir { dir ->
            val cancelled = AtomicBoolean(false)
            val declared = 2_000_000L
            val block = ByteArray(65536) { (it % 251).toByte() }
            withAudioServer(handler = { ex, _ ->
                try {
                    ex.responseHeaders.set("Content-Type", "audio/mpeg")
                    ex.sendResponseHeaders(200, declared)
                    var sent = 0L
                    ex.responseBody.use { out ->
                        while (sent < declared) {
                            out.write(block)
                            sent += block.size
                            Thread.sleep(5)
                        }
                    }
                } catch (e: java.io.IOException) {
                    // The client disconnects when it cancels.
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }) { base ->
                val result = AudioDownloader.download(
                    "$base/large.mp3",
                    dir = dir,
                    onProgress = { if (it >= 5) cancelled.set(true) },
                    isCancelled = { cancelled.get() },
                )
                assertEquals(AudioDownload.Failed("cancelled"), result)
                assertTrue(dir.listFiles().isNullOrEmpty(), "folder must hold no file")
                assertTrue(
                    dir.listFiles()?.none { it.name.endsWith(".part") } ?: true,
                    "no .part file may be left",
                )
            }
        }
    }

    @Test
    fun downloadWithFalseCancelHookStillSucceeds() {
        withTempDir { dir ->
            val body = ByteArray(1234) { (it % 251).toByte() }
            withAudioServer(handler = { ex, _ -> writeAudio(ex, body) }) { base ->
                val ready = assertNotNull(
                    AudioDownloader.download("$base/ok.mp3", dir = dir, isCancelled = { false })
                        as? AudioDownload.Ready,
                )
                assertTrue(body.contentEquals(ready.file.readBytes()))
            }
        }
    }
}
