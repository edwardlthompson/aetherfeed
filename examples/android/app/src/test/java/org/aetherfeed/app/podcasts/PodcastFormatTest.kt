package org.aetherfeed.app.podcasts

import org.junit.Assert.assertEquals
import org.junit.Test

class PodcastFormatTest {
    @Test
    fun durationTable() {
        val cases =
            listOf(
                null to "",
                -1L to "",
                0L to "",
                1L to "0:00",
                999L to "0:00",
                59_999L to "0:59",
                280_000L to "4:40",
                2_101_000L to "35:01",
                3_599_000L to "59:59",
                3_600_000L to "1:00:00",
                3_886_000L to "1:04:46",
                7_321_000L to "2:02:01",
            )
        cases.forEach { (input, expected) ->
            assertEquals("duration for $input", expected, formatDuration(input))
        }
    }

    @Test
    fun dateTable() {
        assertEquals("", formatEpisodeDate(null))
        assertEquals("1970-01-01", formatEpisodeDate(0L))
        // 2024-01-01T00:00:00Z -- the very start of a UTC day.
        assertEquals("2024-01-01", formatEpisodeDate(1_704_067_200_000L))
        // One millisecond before midnight UTC still belongs to the previous day.
        assertEquals("2023-12-31", formatEpisodeDate(1_704_067_199_999L))
        assertEquals("2024-02-29", formatEpisodeDate(1_709_164_800_000L))
    }
}
