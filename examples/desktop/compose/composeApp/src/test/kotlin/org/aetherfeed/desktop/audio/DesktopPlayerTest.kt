package org.aetherfeed.desktop.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.CompletableDeferred
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The player model is tested with a fake engine and a fake download function. */
class DesktopPlayerTest {

    private val episodeA = PlayerEpisode("a", "Episode A", "https://example.org/a.mp3", "Show")
    private val episodeB = PlayerEpisode("b", "Episode B", "https://example.org/b.mp3", "Show")

    @Test
    fun startingAnotherEpisodeWhilePlayingPausesTheEngineFirst() {
        val ctx = Context()
        try {
            ctx.player.play(listOf(episodeA), 0)
            ctx.downloads[0].complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
            ctx.engine.emit(AudioEvent.Opened(3000))
            assertEquals(PlayerStatus.Playing, ctx.state.status)
            val before = ctx.engine.commands.size
            ctx.player.play(listOf(episodeB), 0)
            assertEquals(listOf("pause"), ctx.engine.commands.drop(before))
            assertEquals(PlayerStatus.Downloading, ctx.state.status)
            assertEquals(episodeB, ctx.state.episode)
        } finally {
            ctx.player.close()
            ctx.cleanup()
        }
    }

    @Test
    fun nextAndPreviousWhilePlayingPauseTheEngineFirst() {
        val ctx = Context()
        try {
            val queue = listOf(episodeA, episodeB, episodeA)
            ctx.player.play(queue, 1)
            ctx.downloads[0].complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
            ctx.engine.emit(AudioEvent.Opened(3000))
            ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))
            val beforeNext = ctx.engine.commands.size
            ctx.player.next()
            assertEquals(listOf("pause"), ctx.engine.commands.drop(beforeNext))
            assertEquals(2, ctx.downloads.size, "next() must start a download")
            ctx.downloads[1].complete(AudioDownload.Ready(ctx.tempFile("b.mp3")))
            ctx.engine.emit(AudioEvent.Opened(3000))
            ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))
            val beforePrevious = ctx.engine.commands.size
            ctx.player.previous()
            assertEquals(listOf("pause"), ctx.engine.commands.drop(beforePrevious))
            assertEquals(3, ctx.downloads.size, "previous() must start a download")
        } finally {
            ctx.player.close()
            ctx.cleanup()
        }
    }

    @Test
    fun switchingWhileNotPlayingSendsNoPause() {
        val ctx = Context()
        try {
            ctx.player.play(listOf(episodeA), 0)
            assertEquals(PlayerStatus.Downloading, ctx.state.status)
            ctx.player.play(listOf(episodeB), 0)
            assertTrue(ctx.engine.commands.isEmpty(), "no command while downloading: ${ctx.engine.commands}")
            val file = ctx.tempFile("b.mp3")
            ctx.downloads.last().complete(AudioDownload.Ready(file))
            assertEquals(PlayerStatus.Loading, ctx.state.status)
            assertEquals(listOf("open ${file.absolutePath}"), ctx.engine.commands)
            ctx.player.play(listOf(episodeA), 0)
            assertFalse(ctx.engine.commands.contains("pause"), "no pause while downloading")
            ctx.downloads.last().complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
            ctx.engine.emit(AudioEvent.Opened(3000))
            ctx.player.togglePlayPause()
            assertEquals(PlayerStatus.Paused, ctx.state.status)
            val pauses = ctx.engine.commands.count { it == "pause" }
            assertEquals(1, pauses, "only the explicit toggle may pause")
            ctx.player.play(listOf(episodeB), 0)
            assertEquals(pauses, ctx.engine.commands.count { it == "pause" })
        } finally {
            ctx.player.close()
            ctx.cleanup()
        }
    }

    @Test
    fun endedWhileSwitchingIsIgnored() {
        val ctx = Context()
        try {
            val queue = listOf(episodeA, episodeB, episodeA)
            ctx.player.play(queue, 0)
            ctx.downloads[0].complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
            ctx.engine.emit(AudioEvent.Opened(3000))
            ctx.player.next()
            assertEquals(PlayerStatus.Downloading, ctx.state.status)
            assertEquals(episodeB, ctx.state.episode)
            assertEquals(2, ctx.downloads.size)
            ctx.engine.emit(AudioEvent.Ended)
            assertEquals(PlayerStatus.Downloading, ctx.state.status)
            assertEquals(episodeB, ctx.state.episode)
            assertEquals(2, ctx.downloads.size, "a stale Ended must not start a download")
        } finally {
            ctx.player.close()
            ctx.cleanup()
        }
        val pausedCtx = Context()
        try {
            pausedCtx.player.play(listOf(episodeA), 0)
            pausedCtx.downloads[0].complete(AudioDownload.Ready(pausedCtx.tempFile("a.mp3")))
            pausedCtx.engine.emit(AudioEvent.Opened(3000))
            pausedCtx.player.togglePlayPause()
            assertEquals(PlayerStatus.Paused, pausedCtx.state.status)
            pausedCtx.engine.emit(AudioEvent.Ended)
            assertEquals(PlayerStatus.Paused, pausedCtx.state.status)
        } finally {
            pausedCtx.player.close()
            pausedCtx.cleanup()
        }
    }

    @Test
    fun playDownloadsOpensAndFollowsEvents() {
        val ctx = Context()
        ctx.player.play(listOf(episodeA), 0)
        with(ctx.state) {
            assertEquals(PlayerStatus.Downloading, status)
            assertEquals(episodeA, episode)
            assertEquals(0, downloadPercent)
            assertEquals(0, queueIndex)
            assertEquals(1, queueSize)
        }

        ctx.downloads[0].progress(50)
        assertEquals(50, ctx.state.downloadPercent)
        ctx.downloads[0].progress(100)
        assertEquals(100, ctx.state.downloadPercent)

        val file = ctx.tempFile("a.mp3")
        ctx.downloads[0].complete(AudioDownload.Ready(file))
        assertEquals(PlayerStatus.Loading, ctx.state.status)
        assertEquals("open ${file.absolutePath}", ctx.engine.commands.last())

        ctx.engine.emit(AudioEvent.Opened(3000))
        assertEquals("play", ctx.engine.commands.last())
        assertEquals(PlayerStatus.Playing, ctx.state.status)
        assertEquals(3000L, ctx.state.durationMs)

        ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))
        assertEquals(1000L, ctx.state.positionMs)

        ctx.player.togglePlayPause()
        assertEquals("pause", ctx.engine.commands.last())
        assertEquals(PlayerStatus.Paused, ctx.state.status)
        ctx.player.togglePlayPause()
        assertEquals("play", ctx.engine.commands.last())
        assertEquals(PlayerStatus.Playing, ctx.state.status)

        ctx.player.togglePlayPause() // Paused again
        ctx.engine.emit(AudioEvent.State(1500, 3000, false, 100))
        assertEquals(PlayerStatus.Paused, ctx.state.status)
        assertEquals(1500L, ctx.state.positionMs)

        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun endedAutoAdvancesAndLastEndedReplays() {
        val ctx = Context()
        val fileA = ctx.tempFile("a.mp3")
        val fileB = ctx.tempFile("b.mp3")
        ctx.player.play(listOf(episodeA, episodeB), 0)
        ctx.downloads[0].complete(AudioDownload.Ready(fileA))
        ctx.engine.emit(AudioEvent.Opened(3000))
        ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))

        ctx.engine.emit(AudioEvent.Ended)
        assertEquals(PlayerStatus.Downloading, ctx.state.status)
        assertEquals(1, ctx.state.queueIndex)
        assertEquals(episodeB, ctx.state.episode)

        ctx.downloads[1].complete(AudioDownload.Ready(fileB))
        assertEquals("open ${fileB.absolutePath}", ctx.engine.commands.last())
        ctx.engine.emit(AudioEvent.Opened(4000))
        ctx.engine.emit(AudioEvent.State(1000, 4000, true, 100))
        ctx.engine.emit(AudioEvent.Ended)
        assertEquals(PlayerStatus.Ended, ctx.state.status)
        assertEquals(4000L, ctx.state.positionMs)

        ctx.player.togglePlayPause()
        assertEquals("seek 0", ctx.engine.commands[ctx.engine.commands.size - 2])
        assertEquals("play", ctx.engine.commands.last())
        assertEquals(PlayerStatus.Playing, ctx.state.status)
        assertEquals(0L, ctx.state.positionMs)

        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun downloadFailureAndRetry() {
        val ctx = Context()
        ctx.player.play(listOf(episodeA), 0)
        ctx.downloads[0].complete(AudioDownload.Failed("HTTP 404"))
        assertEquals(PlayerStatus.Failed, ctx.state.status)
        assertEquals("Download failed: HTTP 404", ctx.state.error)

        ctx.player.togglePlayPause()
        assertEquals(2, ctx.downloads.size)
        assertEquals(PlayerStatus.Downloading, ctx.state.status)
        assertEquals("", ctx.state.error)
        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun unsupportedStartFailsWithNoDownloadAndRetriesNextPlay() {
        val ctx = Context(startResult = false)
        ctx.player.play(listOf(episodeA), 0)
        assertEquals(PlayerStatus.Failed, ctx.state.status)
        assertEquals("Audio is not supported on this system.", ctx.state.error)
        assertEquals(0, ctx.downloads.size)

        ctx.engine.startResult = true
        ctx.player.play(listOf(episodeA), 0)
        assertEquals(1, ctx.downloads.size)
        assertEquals(PlayerStatus.Downloading, ctx.state.status)
        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun seekAndPreviousAndNextRules() {
        val ctx = Context()
        val fileA = ctx.tempFile("a.mp3")
        ctx.player.seekTo(500)
        assertTrue(ctx.engine.commands.isEmpty())

        ctx.player.play(listOf(episodeA, episodeB), 1)
        ctx.downloads[0].complete(AudioDownload.Ready(fileA))
        ctx.engine.emit(AudioEvent.Opened(3000))
        ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))

        ctx.player.seekTo(99999)
        assertEquals("seek 3000", ctx.engine.commands.last())
        assertEquals(3000L, ctx.state.positionMs)

        // position 5000, index 1 -> seek 0, stay on index 1
        ctx.engine.emit(AudioEvent.State(5000, 5000, true, 100))
        ctx.player.previous()
        assertEquals("seek 0", ctx.engine.commands.last())
        assertEquals(0L, ctx.state.positionMs)
        assertEquals(1, ctx.state.queueIndex)

        // position 1000, index 1 -> play index 0
        ctx.engine.emit(AudioEvent.State(1000, 5000, true, 100))
        ctx.player.previous()
        assertEquals(2, ctx.downloads.size)
        ctx.downloads[1].complete(AudioDownload.Ready(ctx.tempFile("b.mp3")))
        assertEquals(0, ctx.state.queueIndex)

        // index 0 and position 1000 -> seek 0, no new download
        ctx.engine.emit(AudioEvent.Opened(3000))
        ctx.engine.emit(AudioEvent.State(1000, 3000, true, 100))
        val downloadsBefore = ctx.downloads.size
        ctx.player.previous()
        assertEquals("seek 0", ctx.engine.commands.last())
        assertEquals(downloadsBefore, ctx.downloads.size)

        ctx.player.next()
        assertEquals(1, ctx.state.queueIndex)
        ctx.downloads.last().complete(AudioDownload.Ready(ctx.tempFile("c.mp3")))
        ctx.player.next() // last -> nothing
        assertEquals(1, ctx.state.queueIndex)

        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun eventsBeforeOpenedAreIgnored() {
        val ctx = Context()
        ctx.player.play(listOf(episodeA), 0)
        ctx.downloads[0].complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
        assertEquals(PlayerStatus.Loading, ctx.state.status)
        ctx.engine.emit(AudioEvent.State(999, 5000, true, 100))
        ctx.engine.emit(AudioEvent.Ended)
        assertEquals(PlayerStatus.Loading, ctx.state.status)
        assertEquals(0L, ctx.state.positionMs)
        assertEquals(0L, ctx.state.durationMs)

        ctx.engine.emit(AudioEvent.Opened(-1))
        assertEquals(PlayerStatus.Playing, ctx.state.status)
        assertEquals(0L, ctx.state.durationMs)
        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun failedEventAndEmptyOrOutOfRangeQueue() {
        val ctx = Context()
        ctx.player.play(emptyList(), 0)
        assertEquals(PlayerStatus.Idle, ctx.state.status)
        ctx.player.play(listOf(episodeA), 5)
        assertEquals(PlayerStatus.Idle, ctx.state.status)
        assertEquals(0, ctx.downloads.size)

        ctx.player.play(listOf(episodeA), 0)
        ctx.downloads[0].complete(AudioDownload.Ready(ctx.tempFile("a.mp3")))
        ctx.engine.emit(AudioEvent.Failed("codec missing"))
        assertEquals(PlayerStatus.Failed, ctx.state.status)
        assertEquals("codec missing", ctx.state.error)
        ctx.player.close()
        ctx.cleanup()
    }

    @Test
    fun staleDownloadIsIgnoredAndCloseStopsEverything() {
        val executor = Executors.newSingleThreadExecutor()
        val dispatcher = executor.asCoroutineDispatcher()
        val ctx = Context(
            scope = CoroutineScope(dispatcher),
            ioDispatcher = dispatcher,
            holdDownloads = true,
        )
        ctx.player.play(listOf(episodeA), 0)
        // Wait until the fake has registered A's download on the executor thread.
        assertTrue(ctx.firstDownload.await(5, TimeUnit.SECONDS), "A's download did not start")
        val a = ctx.downloads[0]
        assertFalse(a.isCancelled())

        ctx.player.play(listOf(episodeB), 0)
        assertTrue(ctx.secondDownload.await(5, TimeUnit.SECONDS), "B's download did not start")
        val b = ctx.downloads[1]
        assertFalse(b.isCancelled())
        assertTrue(a.isCancelled(), "A's cancel hook should see the new generation")

        val fileA = ctx.tempFile("a.mp3")
        a.complete(AudioDownload.Ready(fileA))
        assertTrue(ctx.aDelivered.await(5, TimeUnit.SECONDS), "A's late result was not processed")
        // Barrier: the latch counts down before the player has handled A's late result.
        executor.submit {}.get(5, TimeUnit.SECONDS)
        assertFalse(
            ctx.engine.commands.any { it == "open ${fileA.absolutePath}" },
            "stale A file must never be opened",
        )

        ctx.player.close()
        assertEquals("close", ctx.engine.commands.last())
        assertEquals(PlayerStatus.Idle, ctx.state.status)
        assertTrue(b.isCancelled(), "B's cancel hook should see close()")

        val stateAfter = ctx.state
        ctx.engine.emit(AudioEvent.Opened(9999))
        ctx.player.play(listOf(episodeA), 0)
        ctx.player.togglePlayPause()
        ctx.player.seekTo(100)
        ctx.player.next()
        ctx.player.previous()
        assertEquals(stateAfter, ctx.state)
        assertEquals("close", ctx.engine.commands.last())

        b.complete(AudioDownload.Ready(ctx.tempFile("b.mp3")))
        assertEquals(stateAfter, ctx.state)

        ctx.cleanup()
        executor.shutdownNow()
    }

    private class FakeEngine : AudioEngine {
        val commands = mutableListOf<String>()
        @Volatile var startResult = true
        var listener: ((AudioEvent) -> Unit)? = null
        var starts = 0

        override fun start(onEvent: (AudioEvent) -> Unit): Boolean {
            starts++
            if (!startResult) return false
            listener = onEvent
            return true
        }

        override fun open(path: String) = record("open $path")
        override fun play() = record("play")
        override fun pause() = record("pause")
        override fun seek(positionMs: Long) = record("seek $positionMs")
        override fun setVolume(percent: Int) = record("volume $percent")
        override fun close() = record("close")

        fun emit(event: AudioEvent) {
            listener?.invoke(event)
        }

        private fun record(command: String) {
            synchronized(commands) { commands.add(command) }
        }
    }

    /** A pending download whose result the test supplies with [complete]. */
    private class FakeDownload {
        @Volatile var onProgress: (Int) -> Unit = {}
        @Volatile private var cancelHook: () -> Boolean = { false }

        fun isCancelled(): Boolean = cancelHook()
        fun setCancelHook(hook: () -> Boolean) { cancelHook = hook }
        private val answer = CompletableDeferred<AudioDownload>()

        fun progress(percent: Int) = onProgress(percent)

        fun complete(value: AudioDownload) {
            answer.complete(value)
        }

        suspend fun awaitResult(): AudioDownload {
            @Suppress("UNUSED_VARIABLE")
            val delivered = answer.await()
            return delivered
        }
    }

    private inner class Context(
        startResult: Boolean = true,
        scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
        ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
        private val holdDownloads: Boolean = false,
    ) {
        val engine = FakeEngine().also { it.startResult = startResult }
        val downloads = mutableListOf<FakeDownload>()
        val firstDownload = CountDownLatch(1)
        val secondDownload = CountDownLatch(1)
        val aDelivered = CountDownLatch(1)
        val dir: File = Files.createTempDirectory("aetherfeed-player-test-").toFile()
        val player: DesktopPlayer = DesktopPlayer(
            engine = engine,
            scope = scope,
            ioDispatcher = ioDispatcher,
            download = { _: String, progress: (Int) -> Unit, isCancelled: () -> Boolean ->
                val fake = FakeDownload()
                fake.onProgress = progress
                fake.setCancelHook(isCancelled)
                synchronized(downloads) {
                    downloads.add(fake)
                    if (downloads.size == 1) firstDownload.countDown()
                    if (downloads.size == 2) secondDownload.countDown()
                }
                val value = fake.awaitResult()
                if (downloads.indexOf(fake) == 0) aDelivered.countDown()
                value
            },
        )

        val state: PlayerState get() = player.state.value

        fun tempFile(name: String): File = File(dir, name).also { it.writeBytes(ByteArray(4)) }

        fun cleanup() {
            runCatching { dir.deleteRecursively() }
        }
    }

}
