package org.aetherfeed.desktop.ui

import androidx.compose.ui.ImageComposeScene
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.ReaderSettings
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat

class DesktopArticleReaderRenderTest {
    @Test
    fun rendersReaderFrameWithDistinctPixels() {
        val article = Article(
            id = "render-1",
            feedId = "feed-1",
            title = "Short title",
            url = "https://example.test/a",
            summary = null,
        )
        val scene = ImageComposeScene(width = 900, height = 600) {
            DesktopArticleReader(
                article = article,
                settings = ReaderSettings(),
                onBack = {},
                onOpenLink = {},
            )
        }
        val image = scene.render()
        val bytes = requireNotNull(image.encodeToData(EncodedImageFormat.WEBP)) { "expected encoded frame" }.bytes
        val dir = File("build/reports/reader-check")
        dir.mkdirs()
        val file = File(dir, "reader.webp")
        file.writeBytes(bytes)
        assertTrue(file.length() > 2000, "frame too small: ${file.length()}")

        val bitmap = Bitmap()
        bitmap.allocPixels(image.imageInfo)
        assertTrue(image.readPixels(bitmap), "expected pixels read back")
        val pixels = bitmap.readPixels() ?: ByteArray(0)
        val colors = HashSet<Int>()
        var i = 0
        while (i + 3 < pixels.size) {
            val argb = (pixels[i].toInt() and 0xFF) or
                ((pixels[i + 1].toInt() and 0xFF) shl 8) or
                ((pixels[i + 2].toInt() and 0xFF) shl 16) or
                ((pixels[i + 3].toInt() and 0xFF) shl 24)
            colors.add(argb)
            i += 4
        }
        assertTrue(colors.size > 3, "expected more than three colours, got ${colors.size}")
        scene.close()
    }
}
