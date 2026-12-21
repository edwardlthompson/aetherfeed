package org.aetherfeed.shared.domain.podcast

import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ListeningRecapTest {
    private fun ts(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun aggregatesTopShowsTotalTimeAndJumpBackEpisodesForRequestedYear() {
        val events = listOf(
            ListeningEvent("e1", "Darknet Diaries", "Ep 1", "https://a/1.mp3", 3_600_000L, ts(2026, 2, 1)),
            ListeningEvent("e2", "Darknet Diaries", "Ep 2", "https://a/2.mp3", 1_800_000L, ts(2026, 6, 15)),
            ListeningEvent("e3", "NPR News Now", "Morning", "https://b/1.mp3", 600_000L, ts(2026, 12, 1)),
            ListeningEvent("e1", "Darknet Diaries", "Ep 1", "https://a/1.mp3", 600_000L, ts(2026, 12, 10)),
            ListeningEvent("old", "Old Show", "Old Ep", "https://c/1.mp3", 9_000_000L, ts(2025, 11, 1)),
            ListeningEvent("zero", "Zero Show", "Zero", "https://d/1.mp3", 0L, ts(2026, 3, 1)),
        )
        val recap = ListeningRecapCalculator.build(events, year = 2026)
        assertEquals(2026, recap.year)
        assertEquals(6_600_000L, recap.totalListenedMs)
        assertEquals(3, recap.episodeCount)
        assertEquals(listOf("Darknet Diaries", "NPR News Now"), recap.topShows.map { it.showTitle })
        assertEquals(6_000_000L, recap.topShows[0].totalMs)
        assertEquals(2, recap.topShows[0].episodeCount)
        assertEquals(listOf("e1", "e3", "e2"), recap.episodes.map { it.episodeId })
        assertEquals("https://a/1.mp3", recap.episodes[0].enclosureUrl)
    }

    @Test
    fun emptyEventsProduceEmptyRecap() {
        val recap = ListeningRecapCalculator.build(emptyList(), year = 2026)
        assertEquals(0L, recap.totalListenedMs)
        assertEquals(0, recap.episodeCount)
        assertTrue(recap.topShows.isEmpty())
        assertTrue(recap.episodes.isEmpty())
    }

    @Test
    fun formatTotalTimeFormatsHoursMinutesAndSubMinute() {
        assertEquals("0m", ListeningRecapCalculator.formatTotalTime(0L))
        assertEquals("<1m", ListeningRecapCalculator.formatTotalTime(30_000L))
        assertEquals("45m", ListeningRecapCalculator.formatTotalTime(45 * 60_000L))
        assertEquals("2h", ListeningRecapCalculator.formatTotalTime(120 * 60_000L))
        assertEquals("1h 50m", ListeningRecapCalculator.formatTotalTime(110 * 60_000L))
    }
}
