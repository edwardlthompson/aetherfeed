package org.aetherfeed.desktop.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.aetherfeed.desktop.podcast.DesktopEpisodeLoad
import org.aetherfeed.desktop.podcast.DesktopNowPlayingBar
import org.aetherfeed.desktop.podcast.DesktopPodcastsScreen
import org.aetherfeed.shared.domain.Episode
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.podcast.PodcastEpisodeList
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat

class DesktopPodcastsRenderTest {

    private fun show(n: Int) = Feed(
        id = "show$n",
        title = if (n == 1) "Show One" else "Show Number $n With A Longer Name",
        url = "https://x.test/show$n.xml",
        kind = ModuleKind.Podcast,
        updatedAt = 0,
    )

    private fun episode(n: Int) = Episode(
        id = "show1#ep-$n",
        showId = "show1",
        title = "Episode $n: a deliberately long episode title for the row layout $n",
        enclosureUrl = "https://x.test/ep$n.mp3",
        durationMs = 1_200_000L + n * 61_000L,
        publishedAt = 1_700_000_000_000L + n * 86_400_000L,
        localPath = null,
    )

    private fun loaded() = DesktopEpisodeLoad.Loaded(
        PodcastEpisodeList(showTitle = "Show One", author = null, episodes = (1..3).map(::episode))
    )

    private fun pixels(image: org.jetbrains.skia.Image): ByteArray {
        val bitmap = Bitmap()
        bitmap.allocPixels(image.imageInfo)
        assertTrue(image.readPixels(bitmap), "expected pixels read back")
        return bitmap.readPixels() ?: ByteArray(0)
    }

    private fun drawn(pixels: ByteArray, width: Int, height: Int, lastRow: Int = height): Int {
        var count = 0
        for (y in 0 until lastRow) {
            for (x in 0 until width) {
                val i = (y * width + x) * 4
                if (i + 3 < pixels.size && (pixels[i + 3].toInt() and 0xFF) != 0) count++
            }
        }
        return count
    }

    private fun differing(a: ByteArray, b: ByteArray): Int {
        var count = 0
        for (i in 0 until minOf(a.size, b.size) step 4) {
            if (a[i] != b[i] || a[i + 1] != b[i + 1] || a[i + 2] != b[i + 2] || a[i + 3] != b[i + 3]) {
                count++
            }
        }
        return count
    }

    /** Renders in a 1x-density MaterialTheme scene, optionally writes the WEBP frame, always closes. */
    private fun render(
        width: Int,
        height: Int,
        fileName: String? = null,
        minBytes: Long = 1500,
        content: @Composable () -> Unit,
    ): ByteArray {
        val scene = ImageComposeScene(width = width, height = height, density = Density(1f)) {
            MaterialTheme { content() }
        }
        try {
            val image = scene.render()
            if (fileName != null) {
                val bytes = requireNotNull(image.encodeToData(EncodedImageFormat.WEBP)) {
                    "expected encoded frame"
                }.bytes
                val dir = File("build/reports/podcasts-check")
                dir.mkdirs()
                val file = File(dir, fileName)
                file.writeBytes(bytes)
                assertTrue(file.length() > minBytes, "frame too small: ${file.length()}")
            }
            return pixels(image)
        } finally {
            scene.close()
        }
    }

    private fun screen(
        shows: List<Feed>,
        openShow: Feed?,
        load: DesktopEpisodeLoad?,
        playingEpisodeId: String,
        fileName: String,
    ): ByteArray = render(900, 600, fileName) {
        DesktopPodcastsScreen(
            shows = shows,
            openShow = openShow,
            load = load,
            playingEpisodeId = playingEpisodeId,
            emptyLabel = "No podcasts yet",
            onOpenShow = {},
            onCloseShow = {},
            onPlayEpisode = {},
        )
    }

    private fun bar(
        playing: Boolean = true,
        canPrev: Boolean = true,
        canNext: Boolean = true,
        positionMs: Long = 30_000,
        durationMs: Long = 60_000,
        statusText: String = "",
        title: String = "Up First",
        fileName: String? = null,
    ): ByteArray = render(900, 100, fileName, minBytes = 1000) {
        DesktopNowPlayingBar(
            title = title,
            statusText = statusText,
            playing = playing,
            positionMs = positionMs,
            durationMs = durationMs,
            canPrev = canPrev,
            canNext = canNext,
            onPrev = {},
            onPlayPause = {},
            onNext = {},
            onSeek = {},
        )
    }

    @Test
    fun showListDrawsThreeShowsNearTheTop() {
        val pixels = screen((1..3).map(::show), null, null, "", "shows.webp")
        assertTrue(drawn(pixels, 900, 600) > 3000, "too few drawn pixels")
        assertTrue(drawn(pixels, 900, 600, 120) > 0, "nothing drawn in the top fifth")
    }

    @Test
    fun emptyShowListStillDrawsTheEmptyLabel() {
        val pixels = screen(emptyList(), null, null, "", "shows-empty.webp")
        assertTrue(drawn(pixels, 900, 600) > 0, "nothing drawn")
    }

    @Test
    fun loadedEpisodeRowsDrawAndThePlayingMarkerChangesTheFrame() {
        val withMarker = screen(
            (1..3).map(::show), show(1), loaded(), "show1#ep-2", "episodes-playing.webp"
        )
        val withoutMarker = screen(
            (1..3).map(::show), show(1), loaded(), "", "episodes-idle.webp"
        )
        assertTrue(drawn(withMarker, 900, 600) > 5000, "too few drawn pixels")
        assertTrue(
            differing(withMarker, withoutMarker) >= 20,
            "playing marker changed fewer than 20 pixels",
        )
    }

    @Test
    fun loadingStateDraws() {
        val pixels = screen((1..3).map(::show), show(1), null, "", "episodes-loading.webp")
        assertTrue(drawn(pixels, 900, 600) > 0, "nothing drawn")
    }

    @Test
    fun failedLoadDraws() {
        val pixels = screen(
            (1..3).map(::show),
            show(1),
            DesktopEpisodeLoad.Failed("No playable episodes in this feed"),
            "",
            "episodes-failed.webp",
        )
        assertTrue(drawn(pixels, 900, 600) > 0, "nothing drawn")
    }

    @Test
    fun barFramesDifferForPlayingIconsDisabledButtonsAndZeroDuration() {
        val allEnabled = bar()
        assertTrue(differing(allEnabled, bar(playing = false)) >= 20, "play/pause icon did not change")
        assertTrue(differing(allEnabled, bar(canPrev = false)) >= 20, "disabled prev did not change")
        assertTrue(differing(allEnabled, bar(canNext = false)) >= 20, "disabled next did not change")
        assertTrue(
            differing(bar(durationMs = 0, positionMs = 0), bar(positionMs = 30_000, durationMs = 60_000)) >= 20,
            "zero-duration slider did not change",
        )
    }

    @Test
    fun barFramesAreWrittenWithAndWithoutDownloadStatus() {
        bar(
            positionMs = 83_000,
            durationMs = 725_000,
            fileName = "now-playing.webp",
        )
        bar(
            positionMs = 83_000,
            durationMs = 725_000,
            statusText = "Downloading 40%",
            fileName = "now-playing-downloading.webp",
        )
        assertTrue(differing(bar(statusText = ""), bar(statusText = "Downloading 40%")) >= 20, "status text did not change")
    }
}
