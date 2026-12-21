package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.desktop.images.DesktopImageLoader
import org.aetherfeed.desktop.images.DesktopRemoteImage
import org.aetherfeed.shared.domain.BooruPost
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface

class DesktopBooruRenderTest {
    private fun post(n: Int): BooruPost = BooruPost(
        id = "t:$n",
        sourceId = "t",
        remoteId = "$n",
        fileUrl = "https://x.test/f$n.jpg",
        previewUrl = "https://x.test/p$n.jpg",
        tags = listOf("sky", "cloud", "blue"),
        localPath = null,
        sampleUrl = "https://x.test/s$n.jpg",
    )

    private fun solid(color: Int, width: Int, height: Int) =
        Surface.makeRasterN32Premul(width, height).let { surface ->
            surface.canvas.clear(color)
            surface.makeImageSnapshot().toComposeImageBitmap()
        }

    private fun read(image: org.jetbrains.skia.Image): ByteArray {
        val bitmap = Bitmap()
        bitmap.allocPixels(image.imageInfo)
        assertTrue(image.readPixels(bitmap), "expected pixels read back")
        return bitmap.readPixels() ?: ByteArray(0)
    }

    private fun writeFrame(image: org.jetbrains.skia.Image, name: String): File {
        val bytes = requireNotNull(image.encodeToData(EncodedImageFormat.WEBP)) {
            "expected encoded frame"
        }.bytes
        val dir = File("build/reports/booru-check")
        dir.mkdirs()
        val file = File(dir, name)
        file.writeBytes(bytes)
        assertTrue(file.length() > 2000, "frame too small: ${file.length()}")
        return file
    }

    private fun scene(
        width: Int,
        height: Int,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) = ImageComposeScene(width = width, height = height, density = Density(1f)) {
        MaterialTheme { content() }
    }

    @Test
    fun gridShowsAtLeastSixSeparateMagentaCells() {
        DesktopImageLoader.cacheClear()
        val posts = (1..8).map { post(it) }
        for (n in 1..8) {
            DesktopImageLoader.cachePut(
                DesktopImageLoader.keyFor("https://x.test/p$n.jpg", 480),
                solid(0xFFFF00FF.toInt(), 300, 375),
            )
        }
        val scene = scene(1280, 900) {
            DesktopBooruScreen(
                posts = posts,
                loading = false,
                failure = "",
                starredIds = setOf("t:1"),
                selected = null,
                saveStatus = "",
                onSelect = {},
                onToggleStar = {},
                onSave = {},
                onOpenOriginal = {},
            )
        }
        try {
            val image = scene.render()
            writeFrame(image, "desktop-booru-grid.webp")
            val pixels = read(image)
            fun magentaAt(x: Int, y: Int): Boolean {
                val i = (y * 1280 + x) * 4
                if (i + 3 >= pixels.size) return false
                return (pixels[i + 3].toInt() and 0xFF) > 200 &&
                    (pixels[i].toInt() and 0xFF) > 200 &&
                    (pixels[i + 1].toInt() and 0xFF) < 80 &&
                    (pixels[i + 2].toInt() and 0xFF) > 200
            }
            var runs = 0
            var inRun = false
            var gap = 0
            val sampleY = 120
            for (x in 0 until 1280) {
                if (magentaAt(x, sampleY)) {
                    if (!inRun) {
                        runs++
                        inRun = true
                    }
                    gap = 0
                } else {
                    gap++
                    if (gap >= 4) inRun = false
                }
            }
            assertTrue(runs >= 6, "only $runs separate magenta runs at y=$sampleY")
            var magenta = 0
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    if (magentaAt(x, y)) magenta++
                }
            }
            assertTrue(magenta > 60000, "only $magenta magenta pixels in the frame")
        } finally {
            scene.close()
        }
    }

    @Test
    fun loadingAndFailureFramesDrawSomething() {
        val spinner = scene(1280, 900) {
            DesktopBooruScreen(
                posts = emptyList(),
                loading = true,
                failure = "",
                starredIds = emptySet(),
                selected = null,
                saveStatus = "",
                onSelect = {},
                onToggleStar = {},
                onSave = {},
                onOpenOriginal = {},
            )
        }
        try {
            val pixels = read(spinner.render())
            var drawn = 0
            var i = 0
            while (i + 3 < pixels.size) {
                if ((pixels[i + 3].toInt() and 0xFF) != 0) drawn++
                i += 4
            }
            assertTrue(drawn > 0, "loading spinner drew nothing")
        } finally {
            spinner.close()
        }

        val failure = scene(1280, 900) {
            DesktopBooruScreen(
                posts = emptyList(),
                loading = false,
                failure = "safebooru: HTTP 500",
                starredIds = emptySet(),
                selected = null,
                saveStatus = "",
                onSelect = {},
                onToggleStar = {},
                onSave = {},
                onOpenOriginal = {},
            )
        }
        try {
            val pixels = read(failure.render())
            var drawn = 0
            var i = 0
            while (i + 3 < pixels.size) {
                if ((pixels[i + 3].toInt() and 0xFF) != 0) drawn++
                i += 4
            }
            assertTrue(drawn > 0, "failure text drew nothing")
        } finally {
            failure.close()
        }
    }

    @Test
    fun detailShowsTheSamplePhotoAndLowerControls() {
        DesktopImageLoader.cacheClear()
        val first = post(1)
        DesktopImageLoader.cachePut(
            DesktopImageLoader.keyFor("https://x.test/s1.jpg", 2048),
            solid(0xFF00FFFF.toInt(), 1600, 900),
        )
        val scene = scene(1280, 900) {
            DesktopBooruScreen(
                posts = listOf(first),
                loading = false,
                failure = "",
                starredIds = emptySet(),
                selected = first,
                saveStatus = "",
                onSelect = {},
                onToggleStar = {},
                onSave = {},
                onOpenOriginal = {},
            )
        }
        try {
            val image = scene.render()
            writeFrame(image, "desktop-booru-detail.webp")
            val pixels = read(image)
            fun cyanAt(x: Int, y: Int): Boolean {
                val i = (y * 1280 + x) * 4
                if (i + 3 >= pixels.size) return false
                return (pixels[i + 3].toInt() and 0xFF) > 200 &&
                    (pixels[i].toInt() and 0xFF) > 200 &&
                    (pixels[i + 1].toInt() and 0xFF) > 200 &&
                    (pixels[i + 2].toInt() and 0xFF) < 80
            }
            var cyan = 0
            var lowerDrawn = 0
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    if (cyanAt(x, y)) cyan++
                    val i = (y * 1280 + x) * 4
                    if (y >= 600 && (pixels[i + 3].toInt() and 0xFF) != 0) lowerDrawn++
                }
            }
            assertTrue(cyan > 100000, "only $cyan cyan pixels")
            assertTrue(lowerDrawn > 0, "nothing drawn in the lower third")
        } finally {
            scene.close()
        }
    }

    @Test
    fun fillTrueCoversTheWholeFixedBox() {
        DesktopImageLoader.cacheClear()
        val url = "https://x.test/wide.jpg"
        DesktopImageLoader.cachePut(
            DesktopImageLoader.keyFor(url, 480),
            solid(0xFFFF00FF.toInt(), 600, 100),
        )
        val scene = scene(100, 125) {
            Box(Modifier.fillMaxSize()) {
                DesktopRemoteImage(
                    url = url,
                    referer = null,
                    maxEdge = 480,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fill = true,
                )
            }
        }
        try {
            val pixels = read(scene.render())
            var transparent = 0
            var i = 0
            while (i + 3 < pixels.size) {
                if ((pixels[i + 3].toInt() and 0xFF) == 0) transparent++
                i += 4
            }
            assertEquals(0, transparent, "$transparent transparent pixels inside the box")
        } finally {
            scene.close()
        }
    }
}
