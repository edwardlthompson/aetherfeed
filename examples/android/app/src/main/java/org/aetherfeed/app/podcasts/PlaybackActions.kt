package org.aetherfeed.app.podcasts

/** Maps loopback control commands onto the playback engine. Unknown commands are ignored. */
fun applyRemoteAction(cmd: String, controller: PodcastPlaybackController): Boolean =
    when (cmd) {
        "play_pause" -> {
            controller.togglePlayPause()
            true
        }
        "next" -> {
            controller.seekForward()
            true
        }
        "prev" -> {
            controller.seekBack()
            true
        }
        else -> false
    }
