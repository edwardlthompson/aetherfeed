package org.aetherfeed.app.podcasts

import org.junit.Assert.assertEquals
import org.junit.Test

class NowPlayingLabelTest {
    @Test
    fun blankEpisodeIdGivesEmpty() {
        assertEquals("", nowPlayingLabel(PlaybackSnapshot()))
        assertEquals(
            "",
            nowPlayingLabel(PlaybackSnapshot(episodeId = "  ", title = "Title", show = "Show")),
        )
    }

    @Test
    fun blankShowGivesTitleAlone() {
        assertEquals(
            "Episode 12",
            nowPlayingLabel(PlaybackSnapshot(episodeId = "e1", title = "Episode 12")),
        )
    }

    @Test
    fun bothGivenGiveTitleDotShow() {
        assertEquals(
            "Title \u00b7 Show",
            nowPlayingLabel(PlaybackSnapshot(episodeId = "e1", title = "Title", show = "Show")),
        )
    }
}
