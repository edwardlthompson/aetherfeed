package org.aetherfeed.shared.domain.net

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.Charset
import java.nio.charset.IllegalCharsetNameException
import java.nio.charset.StandardCharsets
import org.aetherfeed.shared.domain.media.ImageFetcher
import org.aetherfeed.shared.domain.media.ImageUrls

sealed interface TextFetch {
    class Ok(val text: String, val contentType: String?) : TextFetch
    data class Failed(val reason: String) : TextFetch
}

object TextFetcher {
    const val MAX_BYTES = 3_000_000
    private const val ACCEPT =
        "text/html,application/xhtml+xml,application/xml,application/json;q=0.9,*/*;q=0.8"
    private val HEADER_CHARSET = Regex("charset\\s*=\\s*\"?([A-Za-z0-9_.:-]+)\"?", RegexOption.IGNORE_CASE)
    private val META_CHARSET = Regex(
        "<meta[^>]+(?:charset\\s*=\\s*|content\\s*=\\s*[\"'][^\"']*?charset\\s*=\\s*)[\"']?([A-Za-z0-9_.:-]+)[\"']?",
        RegexOption.IGNORE_CASE,
    )

    fun charsetOf(contentType: String?): Charset {
        if (contentType.isNullOrBlank()) return StandardCharsets.UTF_8
        val name = HEADER_CHARSET.find(contentType)?.groupValues?.get(1)?.trim('"', '\'')
            ?: return StandardCharsets.UTF_8
        return try {
            if (Charset.isSupported(name)) Charset.forName(name) else StandardCharsets.UTF_8
        } catch (_: IllegalCharsetNameException) {
            StandardCharsets.UTF_8
        } catch (_: IllegalArgumentException) {
            StandardCharsets.UTF_8
        } catch (_: Exception) {
            StandardCharsets.UTF_8
        }
    }

    fun fetch(
        url: String,
        referer: String? = null,
        maxBytes: Int = MAX_BYTES,
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): TextFetch {
        var current = ImageUrls.resolve(url) ?: return TextFetch.Failed("bad url")
        var redirects = 0
        while (true) {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(current).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = false
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", ImageFetcher.USER_AGENT)
                connection.setRequestProperty("Accept", ACCEPT)
                if (!referer.isNullOrBlank()) {
                    connection.setRequestProperty("Referer", referer)
                }

                val status = connection.responseCode
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    if (redirects >= 5) return TextFetch.Failed("too many redirects")
                    val location = connection.getHeaderField("Location")
                    val next = ImageUrls.resolve(location, current)
                        ?: return TextFetch.Failed("bad url")
                    redirects++
                    current = next
                    continue
                }
                if (status !in 200..299) return TextFetch.Failed("HTTP $status")

                val declared = connection.contentLengthLong
                if (declared > maxBytes.toLong()) return TextFetch.Failed("too large")

                val type = connection.contentType
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                connection.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (out.size().toLong() + read > maxBytes.toLong()) {
                            return TextFetch.Failed("too large")
                        }
                        out.write(buffer, 0, read)
                    }
                }
                val bytes = out.toByteArray()
                val headerCharset = HEADER_CHARSET.find(type ?: "")?.groupValues?.get(1)
                val charset = if (headerCharset != null) {
                    charsetOf(type)
                } else {
                    val head = String(bytes, StandardCharsets.ISO_8859_1)
                        .substring(0, minOf(2048, bytes.size))
                    val metaName = META_CHARSET.find(head)?.groupValues?.get(1)
                    if (metaName == null) StandardCharsets.UTF_8 else charsetOf("charset=$metaName")
                }
                return TextFetch.Ok(String(bytes, charset), type)
            } catch (_: SocketTimeoutException) {
                return TextFetch.Failed("timeout")
            } catch (e: Exception) {
                return TextFetch.Failed("error: ${e.javaClass.simpleName}")
            } finally {
                connection?.disconnect()
            }
        }
    }
}
