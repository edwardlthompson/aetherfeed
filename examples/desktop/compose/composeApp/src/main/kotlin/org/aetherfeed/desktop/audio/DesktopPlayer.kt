package org.aetherfeed.desktop.audio

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PlayerStatus { Idle, Downloading, Loading, Playing, Paused, Ended, Failed }

data class PlayerEpisode(
    val id: String,
    val title: String,
    val url: String,
    val showTitle: String,
)

data class PlayerState(
    val status: PlayerStatus = PlayerStatus.Idle,
    val episode: PlayerEpisode? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val downloadPercent: Int = 0,
    val error: String = "",
    val queueIndex: Int = -1,
    val queueSize: Int = 0,
)

/**
 * The player model: downloads an episode, hands the local file to [engine] and follows
 * the engine's events. All mutable state lives behind one lock because events arrive
 * on the helper's reader thread while commands come from the UI thread.
 */
class DesktopPlayer(
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val download: suspend (
        url: String,
        onProgress: (Int) -> Unit,
        isCancelled: () -> Boolean,
    ) -> AudioDownload = { url, progress, cancelled ->
        AudioDownloader.download(url, onProgress = progress, isCancelled = cancelled)
    },
) {
    private val mutableState = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> get() = mutableState

    private val lock = Any()
    private var queue: List<PlayerEpisode> = emptyList()
    private var generation = 0L
    private var closed = false
    private var started = false
    private var awaitingOpen = false

    private val listener: (AudioEvent) -> Unit = { event -> onEngineEvent(event) }

    /** Stop old audio before a switch, but only when it is actually sounding. */
    private fun pausePlayingEngine() {
        if (mutableState.value.status == PlayerStatus.Playing) engine.pause()
    }

    fun play(queue: List<PlayerEpisode>, index: Int) {
        if (queue.isEmpty() || index !in queue.indices) return
        synchronized(lock) {
            if (closed) return
            if (!started) {
                if (!engine.start(listener)) {
                    mutableState.update {
                        it.copy(status = PlayerStatus.Failed, error = UNSUPPORTED)
                    }
                    return
                }
                started = true
            }
            pausePlayingEngine()
            generation++
            val myGeneration = generation
            this.queue = queue
            awaitingOpen = false
            mutableState.update {
                PlayerState(
                    status = PlayerStatus.Downloading,
                    episode = queue[index],
                    queueIndex = index,
                    queueSize = queue.size,
                )
            }
            val url = queue[index].url
            scope.launch(ioDispatcher) {
                val result = download(
                    url,
                    { percent -> onProgress(myGeneration, percent) },
                    { isStale(myGeneration) },
                )
                onResult(myGeneration, result)
            }
        }
    }

    private fun onProgress(forGeneration: Long, percent: Int) {
        synchronized(lock) {
            if (closed || forGeneration != generation) return
            if (mutableState.value.status != PlayerStatus.Downloading) return
            mutableState.update { it.copy(downloadPercent = percent) }
        }
    }

    private fun isStale(forGeneration: Long): Boolean = synchronized(lock) {
        closed || forGeneration != generation
    }

    private fun onResult(forGeneration: Long, result: AudioDownload) {
        synchronized(lock) {
            if (closed || forGeneration != generation) return
            when (result) {
                is AudioDownload.Failed -> mutableState.update {
                    it.copy(status = PlayerStatus.Failed, error = "Download failed: ${result.reason}")
                }
                is AudioDownload.Ready -> {
                    awaitingOpen = true
                    mutableState.update { it.copy(status = PlayerStatus.Loading) }
                    engine.open(result.file.absolutePath)
                }
            }
        }
    }

    private fun onEngineEvent(event: AudioEvent) {
        synchronized(lock) {
            if (closed) return
            when (event) {
                is AudioEvent.Ready -> Unit
                is AudioEvent.Opened -> {
                    awaitingOpen = false
                    mutableState.update {
                        it.copy(
                            durationMs = if (event.durationMs > 0) event.durationMs else 0L,
                            status = PlayerStatus.Playing,
                        )
                    }
                    engine.play()
                }
                is AudioEvent.State -> {
                    if (awaitingOpen) return
                    val current = mutableState.value
                    if (current.status != PlayerStatus.Playing && current.status != PlayerStatus.Paused) {
                        return
                    }
                    mutableState.update {
                        it.copy(
                            positionMs = event.positionMs,
                            durationMs = if (event.durationMs > 0) event.durationMs else it.durationMs,
                        )
                    }
                }
                is AudioEvent.Ended -> {
                    if (awaitingOpen || mutableState.value.status != PlayerStatus.Playing) return
                    val next = mutableState.value.queueIndex + 1
                    if (next in queue.indices) {
                        // Recursive play under the same (reentrant) lock is fine.
                        playInternal(queue, next)
                    } else {
                        mutableState.update {
                            it.copy(status = PlayerStatus.Ended, positionMs = it.durationMs)
                        }
                    }
                }
                is AudioEvent.Failed -> {
                    awaitingOpen = false
                    mutableState.update {
                        it.copy(status = PlayerStatus.Failed, error = event.message)
                    }
                }
            }
        }
    }

    /** Same as [play] but called from inside [lock]; skips the queue/closed checks. */
    private fun playInternal(queue: List<PlayerEpisode>, index: Int) {
        generation++
        val myGeneration = generation
        this.queue = queue
        awaitingOpen = false
        mutableState.update {
            PlayerState(
                status = PlayerStatus.Downloading,
                episode = queue[index],
                queueIndex = index,
                queueSize = queue.size,
            )
        }
        val url = queue[index].url
        scope.launch(ioDispatcher) {
            val result = download(
                url,
                { percent -> onProgress(myGeneration, percent) },
                { isStale(myGeneration) },
            )
            onResult(myGeneration, result)
        }
    }

    fun togglePlayPause() {
        synchronized(lock) {
            if (closed) return
            when (mutableState.value.status) {
                PlayerStatus.Playing -> {
                    mutableState.update { it.copy(status = PlayerStatus.Paused) }
                    engine.pause()
                }
                PlayerStatus.Paused -> {
                    mutableState.update { it.copy(status = PlayerStatus.Playing) }
                    engine.play()
                }
                PlayerStatus.Ended -> {
                    mutableState.update {
                        it.copy(status = PlayerStatus.Playing, positionMs = 0L)
                    }
                    engine.seek(0)
                    engine.play()
                }
                PlayerStatus.Failed -> {
                    val index = mutableState.value.queueIndex
                    if (index in queue.indices) playInternal(queue, index)
                }
                else -> Unit
            }
        }
    }

    fun next() {
        synchronized(lock) {
            if (closed) return
            val index = mutableState.value.queueIndex + 1
            if (index in queue.indices) {
                pausePlayingEngine()
                playInternal(queue, index)
            }
        }
    }

    fun previous() {
        synchronized(lock) {
            if (closed) return
            val current = mutableState.value
            val seekOnly = current.status in setOf(
                PlayerStatus.Playing, PlayerStatus.Paused, PlayerStatus.Ended,
            ) && (current.positionMs > 3000 || current.queueIndex == 0)
            if (seekOnly) {
                val newStatus = if (current.status == PlayerStatus.Ended) {
                    PlayerStatus.Paused
                } else {
                    current.status
                }
                mutableState.update { it.copy(status = newStatus, positionMs = 0L) }
                engine.seek(0)
            } else if (current.queueIndex > 0) {
                pausePlayingEngine()
                playInternal(queue, current.queueIndex - 1)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        synchronized(lock) {
            if (closed) return
            val current = mutableState.value
            if (current.status !in setOf(
                    PlayerStatus.Playing, PlayerStatus.Paused, PlayerStatus.Ended,
                )
            ) return
            val value = if (current.durationMs > 0) {
                positionMs.coerceIn(0L, current.durationMs)
            } else {
                maxOf(0L, positionMs)
            }
            val newStatus = if (current.status == PlayerStatus.Ended) {
                PlayerStatus.Paused
            } else {
                current.status
            }
            mutableState.update { it.copy(status = newStatus, positionMs = value) }
            engine.seek(value)
        }
    }

    fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            generation++
            queue = emptyList()
            awaitingOpen = false
            mutableState.value = PlayerState()
        }
        engine.close()
    }

    private companion object {
        const val UNSUPPORTED = "Audio is not supported on this system."
    }
}
