package org.aetherfeed.desktop.audio

/** A local-file audio player driven over a line protocol. Implementations are thread-safe. */
interface AudioEngine {
    fun start(onEvent: (AudioEvent) -> Unit): Boolean
    fun open(path: String)
    fun play()
    fun pause()
    fun seek(positionMs: Long)
    fun setVolume(percent: Int)
    fun close()
}
