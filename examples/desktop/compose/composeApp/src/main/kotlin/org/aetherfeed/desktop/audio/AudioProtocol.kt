package org.aetherfeed.desktop.audio

/** Events sent by the audio helper process to the program, one per line. */
sealed interface AudioEvent {
    data object Ready : AudioEvent
    data class Opened(val durationMs: Long) : AudioEvent
    data class State(
        val positionMs: Long,
        val durationMs: Long,
        val playing: Boolean,
        val bufferingPercent: Int,
    ) : AudioEvent
    data object Ended : AudioEvent
    data class Failed(val message: String) : AudioEvent
}

/** Commands the program writes to the helper process and the parser for its answers. */
object AudioProtocol {
    const val PLAY = "play"
    const val PAUSE = "pause"
    const val QUIT = "quit"

    fun parseEvent(line: String): AudioEvent? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        val head = trimmed.substringBeforeWhitespace()
        return when (head) {
            "ready" -> if (trimmed == "ready") AudioEvent.Ready else null
            "ended" -> if (trimmed == "ended") AudioEvent.Ended else null
            "opened" -> parseOpened(trimmed)
            "state" -> parseState(trimmed)
            "failed" -> AudioEvent.Failed(tailAfterWord(trimmed, "failed").ifEmpty { "unknown error" })
            else -> null
        }
    }

    fun openCommand(path: String): String =
        "open " + path.replace('\r', ' ').replace('\n', ' ')

    fun seekCommand(positionMs: Long): String =
        "seek " + if (positionMs < 0) 0L else positionMs

    fun volumeCommand(percent: Int): String =
        "volume " + percent.coerceIn(0, 100)

    private fun parseOpened(trimmed: String): AudioEvent? {
        val fields = trimmed.split(WHITESPACE)
        if (fields.size != 2) return null
        val duration = fields[1].toLongOrNull() ?: return null
        return AudioEvent.Opened(duration)
    }

    private fun parseState(trimmed: String): AudioEvent? {
        val fields = trimmed.split(WHITESPACE)
        if (fields.size != 5) return null
        val position = fields[1].toLongOrNull() ?: return null
        val duration = fields[2].toLongOrNull() ?: return null
        val playingValue = fields[3].toIntOrNull() ?: return null
        val buffering = fields[4].toIntOrNull() ?: return null
        return AudioEvent.State(position, duration, playingValue == 1, buffering)
    }

    private fun String.substringBeforeWhitespace(): String {
        val index = indexOfFirst { it.isWhitespace() }
        return if (index < 0) this else substring(0, index)
    }

    private fun tailAfterWord(trimmed: String, word: String): String =
        trimmed.substring(word.length).trim()

    private val WHITESPACE = Regex("\\s+")
}
