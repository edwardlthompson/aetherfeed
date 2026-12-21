package org.aetherfeed.desktop.audio

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Drives the PowerShell/WPF media helper in a child process. Commands are written to
 * its stdin; events are read from stdout on daemon threads. The helper only exists on
 * Windows, so [start] reports false elsewhere.
 */
class PowerShellAudioEngine(
    private val volumePercent: Int? = null,
    private val workDir: File = AudioDownloader.cacheDir(),
) : AudioEngine {

    val isRunning: Boolean
        get() = synchronized(lock) { process?.isAlive == true }

    private val lock = Any()
    private var process: Process? = null
    private var writer: OutputStreamWriter? = null
    private var listener: ((AudioEvent) -> Unit)? = null
    private var closed = false

    override fun start(onEvent: (AudioEvent) -> Unit): Boolean {
        if (!isSupported()) return false
        synchronized(lock) {
            if (closed) return false
            listener = onEvent
            if (process?.isAlive == true) return true
            return startLocked(onEvent)
        }
    }

    private fun startLocked(onEvent: (AudioEvent) -> Unit): Boolean {
        val script = try {
            val stream = PowerShellAudioEngine::class.java.getResourceAsStream("/audio/engine.ps1")
                ?: return false
            workDir.mkdirs()
            val target = File(workDir, "engine.ps1")
            stream.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
            target
        } catch (e: Exception) {
            return false
        }

        val command = listOf(
            "powershell.exe",
            "-NoProfile",
            "-NonInteractive",
            "-STA",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            script.absolutePath,
        )
        val child = try {
            val builder = ProcessBuilder(command)
            if (volumePercent != null) {
                builder.environment()["AETHERFEED_AUDIO_VOLUME"] = volumePercent.toString()
            }
            builder.start()
        } catch (e: Exception) {
            return false
        }

        process = child
        writer = OutputStreamWriter(child.outputStream, StandardCharsets.UTF_8)

        val outputThread = Thread {
            try {
                BufferedReader(
                    InputStreamReader(child.inputStream, StandardCharsets.UTF_8),
                ).useLines { lines ->
                    for (line in lines) {
                        val event = AudioProtocol.parseEvent(line) ?: continue
                        try {
                            onEvent(event)
                        } catch (ignored: Exception) {
                            // A listener must never kill the reader thread.
                        }
                    }
                }
            } catch (ignored: Exception) {
                // Process exited or its stdout was closed.
            } finally {
                synchronized(lock) {
                    if (process === child) {
                        process = null
                        writer = null
                    }
                }
            }
        }
        outputThread.name = "aetherfeed-audio-out"
        outputThread.isDaemon = true
        outputThread.start()

        val errorThread = Thread {
            try {
                BufferedReader(
                    InputStreamReader(child.errorStream, StandardCharsets.UTF_8),
                ).useLines { lines ->
                    for (ignoredLine in lines) {
                        // Discard stderr.
                    }
                }
            } catch (ignored: Exception) {
                // Discard stderr.
            }
        }
        errorThread.name = "aetherfeed-audio-err"
        errorThread.isDaemon = true
        errorThread.start()

        return true
    }

    override fun open(path: String) = send(AudioProtocol.openCommand(path))

    override fun play() = send(AudioProtocol.PLAY)

    override fun pause() = send(AudioProtocol.PAUSE)

    override fun seek(positionMs: Long) = send(AudioProtocol.seekCommand(positionMs))

    override fun setVolume(percent: Int) = send(AudioProtocol.volumeCommand(percent))

    /** Writes a command, restarting the helper first when it died and a listener is known. */
    private fun send(command: String) {
        synchronized(lock) {
            if (closed) return@synchronized
            if (process?.isAlive != true) {
                val known = listener ?: return@synchronized
                if (!startLocked(known)) return@synchronized
                // A freshly started helper has not read its first command yet; still send.
            }
            val out = writer ?: return@synchronized
            try {
                out.write(command)
                out.write("\n")
                out.flush()
            } catch (ignored: java.io.IOException) {
                // The helper exited; a later command can restart it.
            }
        }
    }

    override fun close() {
        val child: Process?
        synchronized(lock) {
            if (closed) return
            closed = true
            child = process
            process = null
            writer = null
            listener = null
        }
        if (child == null) return
        try {
            OutputStreamWriter(child.outputStream, StandardCharsets.UTF_8).use { out ->
                out.write(AudioProtocol.QUIT)
                out.write("\n")
                out.flush()
            }
        } catch (ignored: Exception) {
            // Already gone.
        }
        try {
            if (!child.waitFor(1500, TimeUnit.MILLISECONDS)) {
                child.destroyForcibly()
            }
        } catch (ignored: InterruptedException) {
            child.destroyForcibly()
            Thread.currentThread().interrupt()
        } catch (ignored: Exception) {
            child.destroyForcibly()
        }
    }

    companion object {
        fun isSupported(): Boolean =
            (System.getProperty("os.name") ?: "").startsWith("Windows", ignoreCase = true)
    }
}
