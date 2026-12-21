package org.aetherfeed.desktop.remote

import java.net.URLDecoder

/**
 * Target definitions for the loopback remote control.
 */
val NAV_TARGETS = setOf("news", "podcasts", "booru", "settings", "about")
val ACTION_COMMANDS = setOf("play_pause", "next", "prev", "back", "reload", "quit", "save", "add_feed")

data class RemoteRoute(
    val kind: String,
    val target: String = "",
    val cmd: String = "",
    val params: Map<String, String> = emptyMap(),
)

/**
 * Parses a request line target such as "/nav?target=news" into a [RemoteRoute].
 *
 * - Method is case-insensitive.
 * - The target is split at the FIRST "?" only.
 * - Query pairs are split at "&"; each pair is split at its FIRST "=".
 * - Both keys and values are percent-decoded (UTF-8, "+" becomes a space).
 * - Pair order does not matter.
 */
fun parseRoute(method: String, target: String): RemoteRoute? {
    val verb = method.uppercase()
    val path = target.substringBefore("?")
    val rawQuery = if (target.contains("?")) target.substringAfter("?") else null
    val params: Map<String, String> = parseQuery(rawQuery) ?: return null

    return when {
        verb == "GET" && path == "/" -> RemoteRoute("index", params = params)
        verb == "GET" && path == "/health" -> RemoteRoute("health", params = params)
        verb == "GET" && path == "/state" -> RemoteRoute("state", params = params)
        verb == "GET" && path == "/feeds" -> RemoteRoute("feeds", params = params)
        verb == "POST" && path == "/nav" -> {
            val nav = params["target"] ?: ""
            if (nav in NAV_TARGETS) RemoteRoute("nav", target = nav, params = params) else null
        }
        verb == "POST" && path == "/action" -> {
            val cmd = params["cmd"] ?: ""
            if (cmd in ACTION_COMMANDS) RemoteRoute("action", cmd = cmd, params = params) else null
        }
        verb == "POST" && path == "/import" -> {
            RemoteRoute("import", target = params["url"] ?: "", params = params)
        }
        verb == "POST" && path == "/add-feed" -> RemoteRoute("action", cmd = "add_feed", params = params)
        verb == "POST" && path == "/open" -> {
            val index = params["index"] ?: ""
            if (index.matches(Regex("\\d+"))) {
                RemoteRoute("open", target = index, params = params)
            } else {
                null
            }
        }
        else -> null
    }
}

/** Returns decoded key/value pairs, or null when the query is malformed (bad percent-encoding). */
private fun parseQuery(rawQuery: String?): Map<String, String>? {
    if (rawQuery.isNullOrEmpty()) return emptyMap()
    return try {
        buildMap {
            for (pair in rawQuery.split("&")) {
                if (pair.isEmpty()) continue
                val key = URLDecoder.decode(pair.substringBefore("="), Charsets.UTF_8)
                val value = URLDecoder.decode(
                    if (pair.contains("=")) pair.substringAfter("=") else "",
                    Charsets.UTF_8,
                )
                put(key, value)
            }
        }
    } catch (_: IllegalArgumentException) {
        null
    }
}
