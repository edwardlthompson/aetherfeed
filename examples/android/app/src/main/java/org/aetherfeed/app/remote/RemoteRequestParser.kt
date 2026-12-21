package org.aetherfeed.app.remote

import java.net.URLDecoder

/** Parsed HTTP request line: method, path (without query) and decoded query params. */
data class RemoteRequest(
    val method: String,
    val path: String,
    val query: Map<String, String>,
)

/**
 * Pure request-line/query parsing for the loopback remote control server.
 * No Android imports so it stays JVM-unit-testable.
 */
object RemoteRequestParser {
    val NAV_TARGETS = setOf("news", "podcasts", "booru", "settings", "about")
    val ACTION_CMDS = setOf("play_pause", "next", "prev", "reload", "back")
    val IMPORT_KINDS = setOf("news", "podcast")

    /** Parses e.g. "POST /nav?target=news HTTP/1.1" into a [RemoteRequest], or null. */
    fun parseRequestLine(line: String?): RemoteRequest? {
        if (line.isNullOrBlank()) return null
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 2) return null
        val method = parts[0].uppercase()
        if (method.isEmpty()) return null
        val target = parts[1]
        val queryStart = target.indexOf('?')
        val path = if (queryStart >= 0) target.substring(0, queryStart) else target
        val rawQuery = if (queryStart >= 0) target.substring(queryStart + 1) else ""
        return RemoteRequest(method = method, path = path, query = parseQuery(rawQuery))
    }

    /** Parses "a=1&b=two%20words" into a decoded map. Blank segments are skipped. */
    fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query
            .split('&')
            .filter { it.isNotBlank() }
            .associate { pair ->
                val eq = pair.indexOf('=')
                val key = if (eq >= 0) pair.substring(0, eq) else pair
                val value = if (eq >= 0) pair.substring(eq + 1) else ""
                decode(key) to decode(value)
            }
    }

    /**
     * Import kind for a parsed request. Missing kind defaults to "news"; any
     * value outside [IMPORT_KINDS] is null so the server can answer 400.
     */
    fun importKind(request: RemoteRequest): String? {
        val raw = request.query["kind"] ?: return "news"
        return raw.takeIf { it in IMPORT_KINDS }
    }

    /**
     * Non-negative whole-number index for POST /open. Returns null for a missing,
     * non-numeric, negative or Int-overflowing value so the server can answer 400.
     */
    fun openIndex(request: RemoteRequest): Int? {
        val raw = request.query["index"] ?: return null
        if (raw.isEmpty() || !raw.all { it in '0'..'9' }) return null
        return raw.toIntOrNull()
    }

    private fun decode(value: String): String =
        try {
            URLDecoder.decode(value, Charsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            value
        }
}