package org.aetherfeed.desktop.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.aetherfeed.desktop.images.DesktopImageLoader
import org.aetherfeed.shared.domain.news.ReaderArticle
import org.aetherfeed.shared.domain.news.ReaderBlock
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface

class DesktopReaderRenderTest {
    private val heroUrl = "https://x.test/hero.jpg"

    private fun paragraph(seed: Int): String {
        val words = listOf(
            "The", "engine", "kept", "the", "article", "blocks", "in", "one",
            "readable", "column", "while", "the", "photo", "stayed", "crisp",
            "and", "the", "caption", "sat", "just", "below", "it", "on", "screen",
        )
        return buildString {
            var i = seed
            while (length < 300) {
                append(words[i % words.size])
                append(' ')
                i++
            }
        }.trim()
    }

    private fun article(): ReaderArticle = ReaderArticle(
        title = "A long readable headline for the desktop reader",
        blocks = listOf(
            ReaderBlock.Heading("Inside the story", 2),
            ReaderBlock.Paragraph(paragraph(0)),
            ReaderBlock.Photo(heroUrl, "A magenta hero photo with a caption", "hero"),
            ReaderBlock.Paragraph(paragraph(3)),
            ReaderBlock.Paragraph(paragraph(6)),
            ReaderBlock.Paragraph(paragraph(9)),
            ReaderBlock.Quote("A short pull quote below the story."),
            ReaderBlock.Paragraph(paragraph(12)),
        ),
    )

    private fun solidMagentaBitmap() = Surface.makeRasterN32Premul(1600, 900).let { surface ->
        surface.canvas.clear(0xFFFF00FF.toInt())
        surface.makeImageSnapshot().toComposeImageBitmap()
    }

    private data class FrameStats(val minX: Int, val maxX: Int, val columns: Int, val magenta: Int)

    private fun analyze(image: org.jetbrains.skia.Image): FrameStats {
        val bitmap = Bitmap()
        bitmap.allocPixels(image.imageInfo)
        assertTrue(image.readPixels(bitmap), "expected pixels read back")
        val pixels = bitmap.readPixels() ?: ByteArray(0)
        var minX = Int.MAX_VALUE
        var maxX = -1
        var magenta = 0
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val i = (y * image.width + x) * 4
                if (i + 3 >= pixels.size) continue
                val p0 = pixels[i].toInt() and 0xFF
                val p1 = pixels[i + 1].toInt() and 0xFF
                val p2 = pixels[i + 2].toInt() and 0xFF
                val alpha = pixels[i + 3].toInt() and 0xFF
                if (alpha != 0) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
                if (alpha > 200 && p0 > 200 && p1 < 80 && p2 > 200) {
                    magenta++
                }
            }
        }
        val columns = if (maxX < 0) 0 else maxX - minX + 1
        return FrameStats(minX, maxX, columns, magenta)
    }

    private fun renderFrame(
        width: Int,
        height: Int,
        fileName: String,
    ): FrameStats {
        val scene = ImageComposeScene(width = width, height = height) {
            DesktopReaderContent(
                title = article().title.orEmpty(),
                article = article(),
                referer = "https://x.test/story",
                bodyScale = 1f,
            )
        }
        try {
            val image = scene.render()
            val stats = analyze(image)
            val bytes = requireNotNull(image.encodeToData(EncodedImageFormat.WEBP)) {
                "expected encoded frame"
            }.bytes
            val dir = File("build/reports/reader-check")
            dir.mkdirs()
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            assertTrue(file.length() > 2000, "frame too small: ${file.length()}")
            return stats
        } finally {
            scene.close()
        }
    }

    @Test
    fun readingColumnIsCenteredAndDrawsThePhoto() {
        DesktopImageLoader.cacheClear()
        DesktopImageLoader.cachePut(
            DesktopImageLoader.keyFor(heroUrl, 1600),
            solidMagentaBitmap(),
        )
        val wide = renderFrame(1280, 900, "desktop-reading-1280.webp")
        assertTrue(wide.minX >= 296, "leftmost content column was ${wide.minX}")
        assertTrue(wide.maxX <= 984, "rightmost content column was ${wide.maxX}")
        assertTrue(wide.columns >= 400, "content spanned ${wide.columns} columns")
        assertTrue(wide.magenta > 50000, "only ${wide.magenta} magenta pixels")

        val narrow = renderFrame(500, 800, "desktop-reading-500.webp")
        assertTrue(narrow.minX >= 0, "narrow leftmost was ${narrow.minX}")
        assertTrue(narrow.maxX <= 500, "narrow rightmost was ${narrow.maxX}")
        assertTrue(narrow.columns >= 300, "narrow content spanned ${narrow.columns} columns")
    }
}
