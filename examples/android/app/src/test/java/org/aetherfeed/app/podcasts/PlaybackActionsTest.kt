package org.aetherfeed.app.podcasts

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.aetherfeed.shared.domain.Episode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackActionsTest {
  private class FakeController : PodcastPlaybackController {
    val calls = mutableListOf<String>()
    override val snapshot: StateFlow<PlaybackSnapshot> = MutableStateFlow(PlaybackSnapshot())

    override fun play(episode: Episode, showTitle: String) {
      calls += "play"
    }

    override fun togglePlayPause() {
      calls += "togglePlayPause"
    }

    override fun seekTo(positionMs: Long) {
      calls += "seekTo"
    }

    override fun seekForward() {
      calls += "seekForward"
    }

    override fun seekBack() {
      calls += "seekBack"
    }

    override fun release() {
      calls += "release"
    }
  }

  @Test
  fun playPauseToggles() {
    val controller = FakeController()
    assertTrue(applyRemoteAction("play_pause", controller))
    assertEquals(listOf("togglePlayPause"), controller.calls)
  }

  @Test
  fun nextSeeksForward() {
    val controller = FakeController()
    assertTrue(applyRemoteAction("next", controller))
    assertEquals(listOf("seekForward"), controller.calls)
  }

  @Test
  fun prevSeeksBack() {
    val controller = FakeController()
    assertTrue(applyRemoteAction("prev", controller))
    assertEquals(listOf("seekBack"), controller.calls)
  }

  @Test
  fun unrelatedCommandsAreIgnored() {
    for (cmd in listOf("reload", "back", "flibbertigibbet")) {
      val controller = FakeController()
      assertFalse(applyRemoteAction(cmd, controller))
      assertEquals(emptyList<String>(), controller.calls)
    }
  }

  @Test
  fun emptyCommandIsIgnored() {
    val controller = FakeController()
    assertFalse(applyRemoteAction("", controller))
    assertEquals(emptyList<String>(), controller.calls)
  }
}
