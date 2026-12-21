package org.aetherfeed.shared.domain.media

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

sealed interface ImageFetch {
    class Ok(val bytes: ByteArray, val contentType: String?) : ImageFetch
    data class Failed(val reason: String) : ImageFetch
}

object ImageFetcher {
    const val MAX_BYTES = 12_000_000
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    fun fetch(
        url: String,
        referer: String? = null,
        maxBytes: Int = MAX_BYTES,
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): ImageFetch {
        var current = ImageUrls.resolve(url) ?: return ImageFetch.Failed("bad url")
        var redirects = 0
        while (true) {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(current).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = false
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept", "*/*")
                if (!referer.isNullOrBlank()) {
                    connection.setRequestProperty("Referer", referer)
                }

                val status = connection.responseCode
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    if (redirects >= 5) return ImageFetch.Failed("too many redirects")
                    val location = connection.getHeaderField("Location")
                    val next = ImageUrls.resolve(location, current)
                        ?: return ImageFetch.Failed("bad url")
                    redirects++
                    current = next
                    continue
                }
                if (status !in 200..299) return ImageFetch.Failed("HTTP $status")

                val declared = connection.contentLengthLong
                if (declared > maxBytes.toLong()) return ImageFetch.Failed("too large")

                val type = connection.contentType
                if (type != null) {
                    val lower = type.lowercase()
                    if (lower.startsWith("text/") || lower.contains("json") || lower.contains("xml")) {
                        return ImageFetch.Failed("wrong content type: $type")
                    }
                }

                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                connection.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        if (out.size() > maxBytes) return ImageFetch.Failed("too large")
                    }
                }
                return ImageFetch.Ok(out.toByteArray(), type)
            } catch (_: SocketTimeoutException) {
                return ImageFetch.Failed("timeout")
            } catch (e: Exception) {
                return ImageFetch.Failed("error: ${e.javaClass.simpleName}")
            } finally {
                connection?.disconnect()
            }
        }
    }
}
