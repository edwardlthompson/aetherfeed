package org.aetherfeed.shared.domain.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageUrlsTest {

    @Test
    fun absoluteHttpsIsReturnedAsIs() {
        assertEquals("https://a.test/x.jpg", ImageUrls.resolve("https://a.test/x.jpg", null))
    }

    @Test
    fun protocolRelativeGetsHttps() {
        assertEquals("https://a.test/x.jpg", ImageUrls.resolve("//a.test/x.jpg", null))
    }

    @Test
    fun absoluteHttpAnyCaseIsReturnedTrimmed() {
        assertEquals("HTTP://a.test/x.jpg", ImageUrls.resolve("  HTTP://a.test/x.jpg ", null))
    }

    @Test
    fun absoluteRootRelativeUsesBaseHost() {
        assertEquals(
            "https://a.test/img/x.jpg",
            ImageUrls.resolve("/img/x.jpg", "https://a.test/news/story.html"),
        )
    }

    @Test
    fun relativeFileUsesBaseDirectory() {
        assertEquals(
            "https://a.test/news/x.jpg",
            ImageUrls.resolve("x.jpg", "https://a.test/news/story.html"),
        )
    }

    @Test
    fun parentRelativeUsesBaseDirectory() {
        assertEquals(
            "https://a.test/news/x.jpg",
            ImageUrls.resolve("../x.jpg", "https://a.test/news/2026/story.html"),
        )
    }

    @Test
    fun dataSchemeIsRejected() {
        assertNull(ImageUrls.resolve("data:text/plain,hi", "https://a.test/"))
    }

    @Test
    fun javascriptSchemeIsRejected() {
        assertNull(ImageUrls.resolve("javascript:void(0)", null))
    }

    @Test
    fun ftpSchemeIsRejected() {
        assertNull(ImageUrls.resolve("ftp://a.test/x", null))
    }

    @Test
    fun relativeWithoutBaseIsRejected() {
        assertNull(ImageUrls.resolve("x.jpg", null))
    }

    @Test
    fun badBaseIsRejected() {
        assertNull(ImageUrls.resolve("/img/x.jpg", "not a url"))
    }

    @Test
    fun blankIsRejected() {
        assertNull(ImageUrls.resolve("   ", null))
    }

    @Test
    fun nullIsRejected() {
        assertNull(ImageUrls.resolve(null, null))
    }
}
