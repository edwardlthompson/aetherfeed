package org.aetherfeed.shared.domain.media

data class ImageStatsSnapshot(
    val loaded: Int,
    val failed: Int,
    val inFlight: Int,
    val lastFailure: String = "",
)

object ImageStats {
    private val lock = Any()
    private var loaded = 0
    private var failed = 0
    private var inFlight = 0
    private var lastFailure = ""

    fun started() {
        synchronized(lock) {
            inFlight++
        }
    }

    fun finished(ok: Boolean, reason: String? = null) {
        synchronized(lock) {
            inFlight = (inFlight - 1).coerceAtLeast(0)
            if (ok) {
                loaded++
            } else {
                failed++
                if (!reason.isNullOrBlank()) {
                    lastFailure = reason.trim().take(80)
                }
            }
        }
    }

    fun snapshot(): ImageStatsSnapshot = synchronized(lock) {
        ImageStatsSnapshot(loaded, failed, inFlight, lastFailure)
    }

    fun reset() {
        synchronized(lock) {
            loaded = 0
            failed = 0
            inFlight = 0
            lastFailure = ""
        }
    }
}
