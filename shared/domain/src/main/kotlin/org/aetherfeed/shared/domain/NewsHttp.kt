package org.aetherfeed.shared.domain

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * News refresh contract (12s timeout, UA `AetherFeed/1`, 12-feed cap).
 *
 * [NewsHttpClient] stays the shared interface; [JdkNewsHttpClient] is the
 * implementation. A Ktor client would require a new dependency (banned by
 * repo task constraints), so the transport is plain `java.net.HttpURLConnection`
 * — JDK-only, keeps every Sprint 56 constant (timeout, UA, cap) honoured.
 */
interface NewsHttpClient {
    /** Fetch a feed as text. Throws [IOException] on transport failure. */
    suspend fun getText(url: String): String
}

const val NEWS_HTTP_TIMEOUT_MS: Long = 12_000
const val NEWS_HTTP_USER_AGENT: String = "AetherFeed/1"
const val NEWS_HTTP_FEED_CAP: Int = 12

/** Result of one refresh window for diagnostics. */
data class NewsFetchReport(
    val fetched: Int,
    val throttled: Int,
    val failures: Int,
)

/**
 * Rate limiter: at most [NEWS_HTTP_FEED_CAP] fetches per [NEWS_HTTP_TIMEOUT_MS]
 * ms window (12 feed / 12s budget), shared by every caller.
 */
class NewsFetchBudget(
    private val capacity: Int = NEWS_HTTP_FEED_CAP,
    private val windowMs: Long = NEWS_HTTP_TIMEOUT_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var windowStart = clock()
    private var used = 0

    @Synchronized
    fun tryAcquire(): Boolean {
        val now = clock()
        if (now - windowStart >= windowMs) {
            windowStart = now
            used = 0
        }
        return used < capacity && recordUse()
    }

    private fun recordUse(): Boolean {
        used += 1
        return true
    }
}

/**
 * JDK-backed news HTTP client: 12s connect/read timeout, `AetherFeed/1` UA,
 * redirect following, and the 12-feed/12s shared fetch budget.
 */
class JdkNewsHttpClient(
    private val budget: NewsFetchBudget = NewsFetchBudget(),
) : NewsHttpClient {

    override suspend fun getText(url: String): String = fetch(url)

    /** Blocking fetch (I/O thread). Throttled by the shared 12s/12-feed budget. */
    fun fetch(url: String): String {
        if (!budget.tryAcquire()) {
            throw IOException("news fetch budget exhausted (12 feeds / 12s): $url")
        }
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = NEWS_HTTP_TIMEOUT_MS.toInt()
            connection.readTimeout = NEWS_HTTP_TIMEOUT_MS.toInt()
            connection.instanceFollowRedirects = true
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", NEWS_HTTP_USER_AGENT)
            connection.setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/feed+json, application/xml, text/xml, */*")
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code for $url")
            }
            return connection.inputStream.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            }
        } finally {
            connection.disconnect()
        }
    }
}