package org.aetherfeed.desktop.audio

import java.io.File
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Result of caching an episode file on disk. */
sealed interface AudioDownload {
    class Ready(val file: File) : AudioDownload
    data class Failed(val reason: String) : AudioDownload
}

/**
 * Downloads podcast episodes into a small on-disk cache. The Windows media helper
 * cannot open https addresses, so the program hands it a local file instead.
 */
object AudioDownloader {
    const val MAX_BYTES = 400L * 1024L * 1024L

    private val ALLOWED_EXTENSIONS = setOf(
        "mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "mp4",
    )
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private val CACHE_NAME = Regex("[0-9a-f]{16}\\.[a-z0-9]{2,4}(\\.part)?")
    private const val PART_MAX_AGE_MS = 3_600_000L
    private const val BLOCK_SIZE = 64 * 1024

    fun cacheDir(): File = File(System.getProperty("java.io.tmpdir"), "aetherfeed-audio")

    fun fileFor(url: String, dir: File = cacheDir()): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        val hash = digest.take(8).joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return File(dir, "$hash.${extensionFor(url)}")
    }

    fun download(
        url: String,
        dir: File = cacheDir(),
        maxBytes: Long = MAX_BYTES,
        onProgress: (Int) -> Unit = {},
        isCancelled: () -> Boolean = { false },
        readTimeoutMs: Int = 30_000,
    ): AudioDownload = try {
        downloadInner(url, dir, maxBytes, onProgress, isCancelled, readTimeoutMs)
    } catch (e: SocketTimeoutException) {
        AudioDownload.Failed("timeout")
    } catch (e: Exception) {
        AudioDownload.Failed("error: ${e.javaClass.simpleName}")
    }

    fun prune(
        dir: File = cacheDir(),
        maxTotalBytes: Long = 1_000_000_000L,
        keep: Set<File> = emptySet(),
        now: Long = System.currentTimeMillis(),
    ): Int = try {
        val files = dir.listFiles()?.filter { it.isFile && CACHE_NAME.matches(it.name) } ?: emptyList()
        val parts = files.filter { it.name.endsWith(".part") }
        val cached = files.filterNot { it.name.endsWith(".part") }
        var deleted = 0

        for (part in parts) {
            if (now - part.lastModified() > PART_MAX_AGE_MS &&
                runCatching { part.delete() }.getOrDefault(false)
            ) {
                deleted++
            }
        }

        var total = cached.sumOf { it.length() }
        if (total > maxTotalBytes) {
            val kept = keep.mapTo(HashSet()) { it.absolutePath }
            for (file in cached.sortedBy { it.lastModified() }) {
                if (total <= maxTotalBytes) break
                if (file.absolutePath in kept) continue
                val size = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    total -= size
                    deleted++
                }
            }
        }
        deleted
    } catch (e: Exception) {
        0
    }

    private fun extensionFor(url: String): String {
        val cut = url.substringBefore('?').substringBefore('#')
        val segment = cut.substringAfterLast('/', "")
        val dot = segment.lastIndexOf('.')
        val ext = if (dot in 0 until segment.length - 1) {
            segment.substring(dot + 1).lowercase()
        } else {
            ""
        }
        return if (ext in ALLOWED_EXTENSIONS) ext else "mp3"
    }

    private fun downloadInner(
        url: String,
        dir: File,
        maxBytes: Long,
        onProgress: (Int) -> Unit,
        isCancelled: () -> Boolean,
        readTimeoutMs: Int,
    ): AudioDownload {
        val finalFile = fileFor(url, dir)
        if (finalFile.isFile && finalFile.length() > 0) {
            onProgress(100)
            return AudioDownload.Ready(finalFile)
        }
        dir.mkdirs()
        val partFile = File(dir, finalFile.name + ".part")
        var ready = false
        try {
            val result = perform(url, finalFile, partFile, maxBytes, onProgress, isCancelled, readTimeoutMs)
            ready = result is AudioDownload.Ready
            return result
        } finally {
            if (!ready) runCatching { partFile.delete() }
        }
    }

    private fun perform(
        startUrl: String,
        finalFile: File,
        partFile: File,
        maxBytes: Long,
        onProgress: (Int) -> Unit,
        isCancelled: () -> Boolean,
        readTimeoutMs: Int,
    ): AudioDownload {
        var address = startUrl
        var redirects = 0
        while (true) {
            if (isCancelled()) return AudioDownload.Failed("cancelled")
            val uri = try {
                URI(address)
            } catch (e: Exception) {
                return AudioDownload.Failed("bad url")
            }
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return AudioDownload.Failed("bad url")
            }
            val connection = try {
                URL(address).openConnection() as HttpURLConnection
            } catch (e: Exception) {
                return AudioDownload.Failed("bad url")
            }
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 15_000
                connection.readTimeout = readTimeoutMs
                connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                connection.setRequestProperty("Accept", "audio/*,*/*;q=0.8")
                val code = connection.responseCode
                if (code in REDIRECT_CODES) {
                    if (redirects >= 8) return AudioDownload.Failed("too many redirects")
                    val location = connection.getHeaderField("Location")
                        ?: return AudioDownload.Failed("bad url")
                    address = try {
                        uri.resolve(location).toString()
                    } catch (e: Exception) {
                        return AudioDownload.Failed("bad url")
                    }
                    redirects++
                    continue
                }
                if (code !in 200..299) return AudioDownload.Failed("HTTP $code")

                val contentType = connection.contentType
                if (contentType != null) {
                    val lower = contentType.lowercase()
                    if (lower.startsWith("text/") ||
                        lower.contains("json") ||
                        lower.contains("xml") ||
                        lower.contains("html")
                    ) {
                        return AudioDownload.Failed("wrong content type: $contentType")
                    }
                }
                val declared = connection.getHeaderFieldLong("Content-Length", -1L)
                if (declared > maxBytes) return AudioDownload.Failed("too large")

                val buffer = ByteArray(BLOCK_SIZE)
                var total = 0L
                var lastPercent = -1
                partFile.outputStream().use { out ->
                    connection.inputStream.use { input ->
                        while (true) {
                            val read = try {
                                input.read(buffer)
                            } catch (e: SocketTimeoutException) {
                                throw e
                            } catch (e: java.io.IOException) {
                                if (declared > 0 && total < declared) {
                                    return AudioDownload.Failed("incomplete")
                                }
                                throw e
                            }
                            if (read < 0) break
                            total += read
                            if (total > maxBytes) return AudioDownload.Failed("too large")
                            out.write(buffer, 0, read)
                            if (declared > 0) {
                                val percent = ((total * 100L / declared).toInt()).coerceIn(0, 100)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                            if (isCancelled()) return AudioDownload.Failed("cancelled")
                        }
                    }
                }
                if (declared > 0 && total < declared) {
                    return AudioDownload.Failed("incomplete")
                }
                onProgress(100)

                try {
                    Files.move(
                        partFile.toPath(),
                        finalFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                } catch (e: java.nio.file.AtomicMoveNotSupportedException) {
                    Files.move(
                        partFile.toPath(),
                        finalFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }
                return AudioDownload.Ready(finalFile)
            } finally {
                connection.disconnect()
            }
        }
    }
}
