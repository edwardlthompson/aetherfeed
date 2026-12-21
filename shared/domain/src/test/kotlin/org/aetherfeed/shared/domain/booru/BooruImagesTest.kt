package org.aetherfeed.shared.domain.booru

import org.aetherfeed.shared.domain.BooruPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun post(preview: String?, sample: String?, file: String) =
    BooruPost(
        id = "id",
        sourceId = "safebooru",
        remoteId = "101",
        fileUrl = file,
        previewUrl = preview,
        sampleUrl = sample,
        tags = emptyList(),
    )

class BooruImagesTest {
    @Test
    fun thumbPrefersPreview() {
        val p = post("p", "s", "f")
        assertEquals("p", p.imageUrl(BooruImageSize.Thumb))
        assertEquals("s", p.imageUrl(BooruImageSize.Detail))
    }

    @Test
    fun thumbFallsBackToSample() {
        assertEquals("s", post(null, "s", "f").imageUrl(BooruImageSize.Thumb))
    }

    @Test
    fun thumbFallsBackToFile() {
        assertEquals("f", post("", null, "f").imageUrl(BooruImageSize.Thumb))
    }

    @Test
    fun detailFallsBackToFile() {
        assertEquals("f", post("p", null, "f").imageUrl(BooruImageSize.Detail))
    }

    @Test
    fun detailFallsBackToPreview() {
        assertEquals("p", post("p", null, "").imageUrl(BooruImageSize.Detail))
    }

    @Test
    fun allBlankGivesNull() {
        assertNull(post("  ", "", "  ").imageUrl(BooruImageSize.Thumb))
        assertNull(post("  ", "", "  ").imageUrl(BooruImageSize.Detail))
        assertNull(post(null, null, " ").imageUrl(BooruImageSize.Thumb))
    }

    @Test
    fun saveFileNameWithQuery() {
        assertEquals(
            "safebooru-101.jpg",
            saveFileName(post(null, null, "https://x.test/a/b.JPG?x=1")),
        )
    }

    @Test
    fun saveFileNameGif() {
        assertEquals(
            "konachan-202.gif",
            saveFileName(
                BooruPost(
                    id = "id",
                    sourceId = "konachan",
                    remoteId = "202",
                    fileUrl = "https://x.test/a/b.gif",
                    tags = emptyList(),
                ),
            ),
        )
    }

    @Test
    fun saveFileNameSanitizesAndNoExtension() {
        assertEquals(
            "s_b-1_2.jpg",
            saveFileName(
                BooruPost(
                    id = "id",
                    sourceId = "s b",
                    remoteId = "1:2",
                    fileUrl = "https://x.test/noext",
                    tags = emptyList(),
                ),
            ),
        )
    }

    @Test
    fun saveFileNameWebmWithFragment() {
        assertEquals(
            "a-1.webm",
            saveFileName(
                BooruPost(
                    id = "id",
                    sourceId = "a",
                    remoteId = "1",
                    fileUrl = "https://x.test/a.webm#t",
                    tags = emptyList(),
                ),
            ),
        )
    }

    @Test
    fun saveFileNameTooLongExtension() {
        assertEquals(
            "a-1.jpg",
            saveFileName(
                BooruPost(
                    id = "id",
                    sourceId = "a",
                    remoteId = "1",
                    fileUrl = "https://x.test/a.toolongext",
                    tags = emptyList(),
                ),
            ),
        )
    }

    @Test
    fun saveFileNameDirectoryDotIgnored() {
        assertEquals(
            "a-1.jpg",
            saveFileName(
                BooruPost(
                    id = "id",
                    sourceId = "a",
                    remoteId = "1",
                    fileUrl = "https://x.test/dir.v2/file",
                    tags = emptyList(),
                ),
            ),
        )
    }
}
