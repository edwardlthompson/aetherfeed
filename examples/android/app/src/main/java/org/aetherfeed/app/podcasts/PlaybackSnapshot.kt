package org.aetherfeed.app.podcasts

/** What a play/pause tap should do, derived from player intent plus Media3 state. */
enum class ToggleAction { Pause, Play, Restart }

/** Plain state of the playback engine. No Android or Media3 imports. */
data class PlaybackSnapshot(
    val episodeId: String = "",
    val title: String = "",
    val show: String = "",
    val state: String = "idle",
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val error: String = "",
    val speed: Float = 1f,
    val artworkUrl: String = "",
) {
    fun progress(): Float {
        if (durationMs <= 0L) return 0f
        return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        fun stateName(media3State: Int): String =
            when (media3State) {
                1 -> "idle"
                2 -> "buffering"
                3 -> "ready"
                4 -> "ended"
                else -> "idle"
            }

        /** Media3 uses C.TIME_UNSET (Long.MIN_VALUE + 1) for an unknown duration. */
        fun normalizeDuration(raw: Long): Long = if (raw < 0L) 0L else raw

        /** State 4 (ended) always restarts; otherwise playWhenReady decides. */
        fun toggleAction(playWhenReady: Boolean, media3State: Int): ToggleAction =
            if (media3State == 4) {
                ToggleAction.Restart
            } else if (playWhenReady) {
                ToggleAction.Pause
            } else {
                ToggleAction.Play
            }
    }
}
