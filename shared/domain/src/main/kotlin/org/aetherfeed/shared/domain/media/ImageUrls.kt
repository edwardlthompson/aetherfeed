package org.aetherfeed.shared.domain.media

import java.net.URI

object ImageUrls {

    private val scheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun resolve(raw: String?, base: String? = null): String? {
        if (raw == null) return null
        val value = raw.trim()
        if (value.isEmpty()) return null
        if (value.startsWith("//")) return "https:$value"
        if (value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)
        ) {
            return value
        }
        if (scheme.containsMatchIn(value)) return null
        if (base.isNullOrBlank()) return null
        val baseTrimmed = base.trim()
        if (!baseTrimmed.startsWith("http://", ignoreCase = true) &&
            !baseTrimmed.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        return try {
            val resolved = URI(baseTrimmed).resolve(value).toString()
            if (resolved.startsWith("http://", ignoreCase = true) ||
                resolved.startsWith("https://", ignoreCase = true)
            ) {
                resolved
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
