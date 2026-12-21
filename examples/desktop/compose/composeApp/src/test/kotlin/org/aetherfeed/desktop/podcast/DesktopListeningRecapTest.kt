package org.aetherfeed.desktop.podcast

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import org.aetherfeed.shared.domain.podcast.ListeningEvent

class DesktopListeningRecapTest {
    @Test
    fun roundTripsListeningEventsThroughLocalTsvLog() {
        val dir = Files.createTempDirectory("aetherfeed-recap-test").toFile()
        val file = dir.resolve("listening-log.tsv")
        try {
            val e1 = ListeningEvent("ep1", "Show\tOne", "Episode\nA", "https://ex/1.mp3", 90_000L, 1_767_312_000_000L)
            val e2 = ListeningEvent("ep2", "Show Two", "Episode B", "https://ex/2.mp3", 120_000L, 1_767_400_000_000L)
            DesktopListeningLog.append(e1, file)
            DesktopListeningLog.append(e2, file)
            val loaded = DesktopListeningLog.load(file)
            assertEquals(2, loaded.size)
            assertEquals("Show One", loaded[0].showTitle)
            assertEquals("Episode A", loaded[0].episodeTitle)
            assertEquals(90_000L, loaded[0].listenedMs)
            assertEquals("ep2", loaded[1].episodeId)
        } finally {
            file.delete()
            dir.delete()
        }
    }
}
