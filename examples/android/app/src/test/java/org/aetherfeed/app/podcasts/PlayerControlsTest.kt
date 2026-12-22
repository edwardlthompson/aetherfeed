package org.aetherfeed.app.podcasts

import androidx.compose.ui.graphics.Color
import org.aetherfeed.app.ui.theme.StarYellow
import org.aetherfeed.shared.ui.podcasts.PLAYBACK_SPEEDS
import org.aetherfeed.shared.ui.podcasts.SKIP_BACK_MS
import org.aetherfeed.shared.ui.podcasts.SKIP_FORWARD_MS
import org.aetherfeed.shared.ui.podcasts.formatSpeed
import org.aetherfeed.shared.ui.podcasts.nextSpeed
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControlsTest {
    @Test
    fun skipConstantsAre10sBackAnd30sForward() {
        assertEquals(10_000L, SKIP_BACK_MS)
        assertEquals(30_000L, SKIP_FORWARD_MS)
    }

    @Test
    fun speedCyclesAndWraps() {
        assertEquals(1.25f, nextSpeed(1f), 0.001f)
        assertEquals(PLAYBACK_SPEEDS.first(), nextSpeed(PLAYBACK_SPEEDS.last()), 0.001f)
        assertEquals(1f, nextSpeed(9f), 0.001f)
        assertEquals("1x", formatSpeed(1f))
        assertEquals("1.5x", formatSpeed(1.5f))
    }

    @Test
    fun snapshotDefaultsToNormalSpeedWithoutArtwork() {
        val s = PlaybackSnapshot()
        assertEquals(1f, s.speed, 0.001f)
        assertEquals("", s.artworkUrl)
    }

    @Test
    fun starIsBrightOpaqueYellow() {
        assertEquals(Color(0xFFFFD600), StarYellow)
        assertEquals(1f, StarYellow.alpha, 0.001f)
    }

    @Test
    fun mainActivityIsSingleTask() {
        val manifest = listOf("src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml")
            .map(::File).first { it.exists() }.readText()
        assertTrue(manifest.contains("android:launchMode=\"singleTask\""))
    }
}
