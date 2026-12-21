package org.aetherfeed.desktop.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/** Drives the real PowerShell/WPF helper on Windows; no-op elsewhere. */
class PowerShellAudioEngineTest {

    @Test
    fun startOpenPlayEndsAndClose() {
        if (!PowerShellAudioEngine.isSupported()) return
        val dir = newTempDir()
        val engine = PowerShellAudioEngine(volumePercent = 0, workDir = dir)
        val events = LinkedBlockingQueue<AudioEvent>()
        try {
            val wav = writeSilentWav(dir)
            assertTrue(engine.start { events.put(it) }, "start returned false")
            awaitEvent(events, 20_000) { it is AudioEvent.Ready }

            engine.open(wav.absolutePath)
            val opened = awaitEvent(events, 20_000) { it is AudioEvent.Opened } as AudioEvent.Opened
            assertTrue(
                opened.durationMs in 2900L..3100L,
                "duration was ${opened.durationMs} ms, expected 2900..3100",
            )

            engine.play()
            awaitEvent(events, 10_000) {
                it is AudioEvent.State && it.playing && it.positionMs > 0
            }
            awaitEvent(events, 10_000) { it is AudioEvent.Ended }

            engine.close()
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
            while (engine.isRunning && System.nanoTime() < deadline) Thread.sleep(20)
            assertFalse(engine.isRunning, "engine still running after close")
        } finally {
            runCatching { engine.close() }
            runCatching { dir.deleteRecursively() }
        }
    }

    @Test
    fun pauseAndSeek() {
        if (!PowerShellAudioEngine.isSupported()) return
        val dir = newTempDir()
        val engine = PowerShellAudioEngine(volumePercent = 0, workDir = dir)
        val events = LinkedBlockingQueue<AudioEvent>()
        try {
            val wav = writeSilentWav(dir)
            assertTrue(engine.start { events.put(it) })
            awaitEvent(events, 20_000) { it is AudioEvent.Ready }
            engine.open(wav.absolutePath)
            awaitEvent(events, 20_000) { it is AudioEvent.Opened }

            engine.play()
            awaitEvent(events, 10_000) {
                it is AudioEvent.State && it.playing && it.positionMs > 0
            }
            engine.pause()
            awaitEvent(events, 5_000) { it is AudioEvent.State && !it.playing }

            engine.seek(2000)
            engine.play()
            awaitEvent(events, 6_000) { it is AudioEvent.Ended }
        } finally {
            runCatching { engine.close() }
            runCatching { dir.deleteRecursively() }
        }
    }

    @Test
    fun openMissingFileReportsFailure() {
        if (!PowerShellAudioEngine.isSupported()) return
        val dir = newTempDir()
        val engine = PowerShellAudioEngine(volumePercent = 0, workDir = dir)
        val events = LinkedBlockingQueue<AudioEvent>()
        try {
            assertTrue(engine.start { events.put(it) })
            awaitEvent(events, 20_000) { it is AudioEvent.Ready }
            engine.open(File(dir, "does-not-exist.wav").absolutePath)
            val failure = awaitEvent(events, 25_000) { it is AudioEvent.Failed }
            assertTrue((failure as AudioEvent.Failed).message.isNotBlank())
        } finally {
            runCatching { engine.close() }
            runCatching { dir.deleteRecursively() }
        }
    }

    @Test
    fun startTwiceCloseTwiceAndRestartOnNewInstance() {
        if (!PowerShellAudioEngine.isSupported()) return
        val dir = newTempDir()
        val first = PowerShellAudioEngine(volumePercent = 0, workDir = dir)
        val events = LinkedBlockingQueue<AudioEvent>()
        var second: PowerShellAudioEngine? = null
        try {
            assertTrue(first.start { events.put(it) })
            assertTrue(first.start { events.put(it) }, "second start should reuse the process")
            awaitEvent(events, 20_000) { it is AudioEvent.Ready }
            assertTrue(first.isRunning)

            first.close()
            first.close() // must not throw
            assertFalse(first.isRunning)

            val wav = writeSilentWav(dir)
            second = PowerShellAudioEngine(volumePercent = 0, workDir = File(dir, "second"))
            val secondEvents = LinkedBlockingQueue<AudioEvent>()
            assertTrue(second.start { secondEvents.put(it) })
            awaitEvent(secondEvents, 20_000) { it is AudioEvent.Ready }
            second.open(wav.absolutePath)
            val opened = awaitEvent(secondEvents, 20_000) { it is AudioEvent.Opened }
            assertTrue(opened is AudioEvent.Opened)
            second.play()
        } finally {
            runCatching { first.close() }
            runCatching { second?.close() }
            runCatching { dir.deleteRecursively() }
        }
    }

    private fun newTempDir(): File =
        Files.createTempDirectory("aetherfeed-engine-test-").toFile()

    /** 44-byte PCM header, mono, 8000 Hz, 16 bits, 3 seconds of silence. */
    private fun writeSilentWav(dir: File): File {
        val data = ByteArray(48_000)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + data.size)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // fmt chunk size
        header.putShort(1) // PCM
        header.putShort(1) // mono
        header.putInt(8_000) // sample rate
        header.putInt(16_000) // byte rate
        header.putShort(2) // block align
        header.putShort(16) // bits per sample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(data.size)
        val file = File(dir, "silent.wav")
        file.outputStream().use { out ->
            out.write(header.array())
            out.write(data)
        }
        return file
    }

    private fun awaitEvent(
        events: LinkedBlockingQueue<AudioEvent>,
        timeoutMs: Long,
        predicate: (AudioEvent) -> Boolean,
    ): AudioEvent {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        val seen = mutableListOf<AudioEvent>()
        while (System.nanoTime() < deadline) {
            val event = events.poll(50, TimeUnit.MILLISECONDS) ?: continue
            seen.add(event)
            if (predicate(event)) return event
        }
        fail("timed out after ${timeoutMs}ms; events seen: $seen")
    }
}
