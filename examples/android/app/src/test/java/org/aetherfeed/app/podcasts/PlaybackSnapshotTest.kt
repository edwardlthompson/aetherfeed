package org.aetherfeed.app.podcasts

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSnapshotTest {
  @Test
  fun stateNameMapsMedia3States() {
    assertEquals("idle", PlaybackSnapshot.stateName(1))
    assertEquals("buffering", PlaybackSnapshot.stateName(2))
    assertEquals("ready", PlaybackSnapshot.stateName(3))
    assertEquals("ended", PlaybackSnapshot.stateName(4))
  }

  @Test
  fun stateNameFallsBackToIdle() {
    assertEquals("idle", PlaybackSnapshot.stateName(0))
    assertEquals("idle", PlaybackSnapshot.stateName(99))
    assertEquals("idle", PlaybackSnapshot.stateName(-7))
  }

  @Test
  fun normalizeDurationDropsUnknownAndNegativeValues() {
    assertEquals(0L, PlaybackSnapshot.normalizeDuration(Long.MIN_VALUE + 1))
    assertEquals(0L, PlaybackSnapshot.normalizeDuration(-5L))
    assertEquals(0L, PlaybackSnapshot.normalizeDuration(0L))
    assertEquals(90_000L, PlaybackSnapshot.normalizeDuration(90_000L))
  }

  @Test
  fun progressIsClampedBetweenZeroAndOne() {
    assertEquals(0f, PlaybackSnapshot(episodeId = "e", positionMs = 0, durationMs = 100).progress(), 0f)
    assertEquals(0.5f, PlaybackSnapshot(episodeId = "e", positionMs = 50, durationMs = 100).progress(), 0f)
    assertEquals(1f, PlaybackSnapshot(episodeId = "e", positionMs = 150, durationMs = 100).progress(), 0f)
    assertEquals(0f, PlaybackSnapshot(episodeId = "e", positionMs = 50, durationMs = 0).progress(), 0f)
    assertEquals(0f, PlaybackSnapshot(episodeId = "e", positionMs = 50, durationMs = -10).progress(), 0f)
  }

  @Test
  fun toggleActionMapsReadyAndBufferingAndEnded() {
    assertEquals(ToggleAction.Pause, PlaybackSnapshot.toggleAction(true, 3))
    assertEquals(ToggleAction.Play, PlaybackSnapshot.toggleAction(false, 3))
    assertEquals(ToggleAction.Pause, PlaybackSnapshot.toggleAction(true, 2))
    assertEquals(ToggleAction.Play, PlaybackSnapshot.toggleAction(false, 1))
    assertEquals(ToggleAction.Restart, PlaybackSnapshot.toggleAction(true, 4))
    assertEquals(ToggleAction.Restart, PlaybackSnapshot.toggleAction(false, 4))
  }

  @Test
  fun defaultsAreIdle() {
    val snapshot = PlaybackSnapshot()
    assertEquals("", snapshot.episodeId)
    assertEquals("idle", snapshot.state)
    assertEquals(false, snapshot.playing)
    assertEquals(0L, snapshot.positionMs)
    assertEquals(0L, snapshot.durationMs)
  }
}
