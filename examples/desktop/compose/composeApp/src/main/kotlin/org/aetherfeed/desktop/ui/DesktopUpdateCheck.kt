package org.aetherfeed.desktop.ui

import java.awt.Desktop
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

/** Release metadata returned by the GitHub releases API (Sprint: GitHub-only distribution). */
data class DesktopRelease(
    val tag: String,
    val body: String,
)

/**
 * Real update check for the desktop shell. Distribution is GitHub Releases only
 * (no Play Store / no Google registration), so About talks to the public GitHub API.
 * Zero new dependencies: java.net.HttpURLConnection + minimal tag-name extraction.
 */
object DesktopUpdateCheck {
    const val RELEASE_REPO = "edwardlthompson/aetherfeed"
    const val RELEASES_URL = "https://github.com/$RELEASE_REPO/releases"
    const val LATEST_URL = "https://api.github.com/repos/$RELEASE_REPO/releases/latest"
    const val REQUEST_TIMEOUT_MS = 10_000

    /** Extracts `tag_name` and `body` from a GitHub releases/latest JSON payload. */
    fun parseRelease(json: String): DesktopRelease? {
        val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1) ?: return null
        val body = Regex("\"body\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(json)?.groupValues?.get(1) ?: ""
        return DesktopRelease(unescapeJson(body), tag)
    }

    private fun unescapeJson(raw: String): String =
        raw
            .replace("\\r\\n", "\n")
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")

    /** Drops a leading prefix such as `v` before comparing numeric segments. */
    fun normalizeVersion(tag: String): String = tag.trim().removePrefix("v")

    /** True when [latest] is a strictly newer dotted version than [current]. */
    fun isNewer(current: String, latest: String): Boolean {
        val c = normalizeVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
        val l = normalizeVersion(latest).split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(c.size, l.size)) {
            val cv = c.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (lv != cv) return lv > cv
        }
        return false
    }

    /** Fetches the latest GitHub release. Returns null on network/parse failure. */
    fun fetchLatest(): DesktopRelease? {
        val conn = (URI(LATEST_URL).toURL().openConnection() as HttpURLConnection)
        return try {
            conn.connectTimeout = REQUEST_TIMEOUT_MS
            conn.readTimeout = REQUEST_TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "AetherFeed/1")
            if (conn.responseCode != 200) return null
            parseRelease(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (_: IOException) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Human-readable status: "Up to date." / "Update available: vX" / "Update check failed." */
    fun statusFor(currentVersion: String, enabled: Boolean, release: DesktopRelease?): String =
        when {
            !enabled -> "Update check off."
            release == null -> "Update check failed (check network or GitHub)."
            !isNewer(currentVersion, release.tag) -> "You are on the latest version ($currentVersion)."
            else -> "Update available: ${release.tag}"
        }

    /** Opens the GitHub releases & changelog page in the system browser. */
    fun openReleasesInBrowser() {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(RELEASES_URL))
            }
        } catch (_: Exception) {
            // Best effort; the caller may fall back to showing the URL.
        }
    }
}