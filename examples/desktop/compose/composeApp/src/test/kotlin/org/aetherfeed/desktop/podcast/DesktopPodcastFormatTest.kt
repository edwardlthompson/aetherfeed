package org.aetherfeed.desktop.podcast

import kotlin.test.Test
import kotlin.test.assertEquals
import org.aetherfeed.desktop.audio.PlayerState
import org.aetherfeed.desktop.audio.PlayerStatus

class DesktopPodcastFormatTest {
    @Test
    fun formatDuration() {
        assertEquals("", formatDuration(null))
        assertEquals("", formatDuration(0))
        assertEquals("", formatDuration(-5))
        assertEquals("0:59", formatDuration(59_000))
        assertEquals("1:01", formatDuration(61_000))
        assertEquals("10:00", formatDuration(600_000))
        assertEquals("1:00:00", formatDuration(3_600_000))
        assertEquals("1:01:01", formatDuration(3_661_000))
        assertEquals("12:34:56", formatDuration(45_296_000))
    }

    @Test
    fun formatClock() {
        assertEquals("0:00", formatClock(0))
        assertEquals("0:00", formatClock(-1))
        assertEquals("1:30", formatClock(90_000))
        assertEquals("1:01:01", formatClock(3_661_000))
    }

    @Test
    fun formatEpisodeDate() {
        assertEquals("", formatEpisodeDate(null))
        assertEquals("1970-01-01", formatEpisodeDate(0))
        assertEquals("2023-11-14", formatEpisodeDate(1_700_000_000_000))
    }

    @Test
    fun playerStatusTextReportsDownloadingLoadingFailedAndEnded() {
        assertEquals("", playerStatusText(PlayerState(status = PlayerStatus.Idle)))
        assertEquals("", playerStatusText(PlayerState(status = PlayerStatus.Playing)))
        assertEquals("", playerStatusText(PlayerState(status = PlayerStatus.Paused)))
        assertEquals(
            "Downloading 42%",
            playerStatusText(PlayerState(status = PlayerStatus.Downloading, downloadPercent = 42)),
        )
        assertEquals("Loading...", playerStatusText(PlayerState(status = PlayerStatus.Loading)))
        assertEquals("Ended", playerStatusText(PlayerState(status = PlayerStatus.Ended)))
    }

    @Test
    fun playerStatusTextForFailedUsesErrorUnlessBlank() {
        assertEquals("Failed: network", playerStatusText(PlayerState(status = PlayerStatus.Failed, error = "network")))
        assertEquals("Failed", playerStatusText(PlayerState(status = PlayerStatus.Failed, error = "  ")))
        assertEquals("Failed", playerStatusText(PlayerState(status = PlayerStatus.Failed)))
    }
}