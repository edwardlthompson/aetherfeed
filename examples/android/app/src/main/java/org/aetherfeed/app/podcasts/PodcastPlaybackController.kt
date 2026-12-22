package org.aetherfeed.app.podcasts

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.aetherfeed.shared.domain.Episode

interface PodcastPlaybackController {
    val snapshot: StateFlow<PlaybackSnapshot>

    fun play(episode: Episode, showTitle: String)

    fun togglePlayPause()

    fun seekTo(positionMs: Long)

    fun seekForward()

    fun seekBack()

    /** Skip relative to the current position (negative = back). */
    fun skipBy(deltaMs: Long) {}

    fun setSpeed(speed: Float) {}

    fun release()
}

/** Media3-backed controller. The future is awaited with addListener (no guava coroutines needed). */
class MediaControllerPlayback(
    context: Context,
    private val scope: CoroutineScope,
) : PodcastPlaybackController {
    private val appContext = context.applicationContext
    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private var controller: MediaController? = null
    private var pendingPlay: Pair<Episode, String>? = null
    private var positionJob: Job? = null
    private var released = false

    @Volatile
    private var future: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    private val listener =
        object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                update { it.copy(playing = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                update { it.copy(state = PlaybackSnapshot.stateName(playbackState)) }
                if (playbackState == Player.STATE_READY) refreshPosition()
            }

            override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                update { it.copy(speed = playbackParameters.speed) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val detail = listOf(error.errorCodeName, error.message).filter { !it.isNullOrBlank() }.joinToString(": ")
                update { it.copy(state = "idle", playing = false, error = detail) }
            }
        }

    init {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val built = MediaController.Builder(appContext, token).buildAsync()
        future = built
        // addListener runs on the main executor; state writes are confined to the main thread.
        built.addListener(
            Runnable {
                if (released) return@Runnable
                val connected =
                    try {
                        built.get()
                    } catch (t: Throwable) {
                        null
                    }
                if (connected == null) {
                    update { it.copy(state = "idle", error = "Could not connect to playback service") }
                    return@Runnable
                }
                controller = connected
                connected.addListener(listener)
                update { it.copy(state = PlaybackSnapshot.stateName(connected.playbackState)) }
                refreshPosition()
                startPositionLoop()
                pendingPlay?.let { (episode, show) ->
                    pendingPlay = null
                    playNow(episode, show)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    override fun play(episode: Episode, showTitle: String) {
        // Show the picked episode immediately, before the controller is connected.
        update {
            PlaybackSnapshot(
                episodeId = episode.id,
                title = episode.title,
                show = showTitle,
                state = "buffering",
                playing = false,
                error = "",
                speed = _snapshot.value.speed,
                artworkUrl = episode.imageUrl.orEmpty(),
            )
        }
        val connected = controller
        if (connected == null) {
            pendingPlay = episode to showTitle
        } else {
            playNow(episode, showTitle)
        }
    }

    private fun playNow(episode: Episode, showTitle: String) {
        val connected = controller ?: run {
            pendingPlay = episode to showTitle
            return
        }
        val metadata =
            MediaMetadata.Builder()
                .setTitle(episode.title)
                .setArtist(showTitle)
                .apply {
                    episode.imageUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(android.net.Uri.parse(it)) }
                }
                .build()
        val item =
            MediaItem.Builder()
                .setMediaId(episode.id)
                .setUri(episode.enclosureUrl)
                .setMediaMetadata(metadata)
                .build()
        connected.setMediaItem(item)
        connected.prepare()
        connected.play()
        update {
            it.copy(
                episodeId = episode.id,
                title = episode.title,
                show = showTitle,
                state = "buffering",
                playing = false,
                error = "",
            )
        }
    }

    override fun togglePlayPause() {
        val connected = controller ?: return
        when (PlaybackSnapshot.toggleAction(connected.playWhenReady, connected.playbackState)) {
            ToggleAction.Pause -> connected.pause()
            ToggleAction.Play -> connected.play()
            ToggleAction.Restart -> {
                connected.seekTo(0)
                connected.play()
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    override fun seekForward() {
        controller?.seekForward()
    }

    override fun seekBack() {
        controller?.seekBack()
    }

    override fun skipBy(deltaMs: Long) {
        val c = controller ?: return
        val duration = c.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        c.seekTo((c.currentPosition + deltaMs).coerceIn(0L, duration))
    }

    override fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed.coerceIn(0.5f, 3f))
    }

    override fun release() {
        released = true
        pendingPlay = null
        positionJob?.cancel()
        positionJob = null
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        future?.cancel(false)
        future = null
    }

    private fun startPositionLoop() {
        positionJob?.cancel()
        positionJob =
            scope.launch(Dispatchers.Main.immediate) {
                while (isActive) {
                    refreshPosition()
                    delay(POSITION_REFRESH_MS)
                }
            }
    }

    private fun refreshPosition() {
        val connected = controller ?: return
        val position = connected.currentPosition.coerceAtLeast(0L)
        val duration = PlaybackSnapshot.normalizeDuration(connected.duration)
        update { it.copy(positionMs = position, durationMs = duration) }
    }

    private fun update(transform: (PlaybackSnapshot) -> PlaybackSnapshot) {
        _snapshot.value = transform(_snapshot.value)
    }

    private companion object {
        const val POSITION_REFRESH_MS = 500L
    }
}
