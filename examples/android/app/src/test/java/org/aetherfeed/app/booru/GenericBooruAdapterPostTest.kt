package org.aetherfeed.app.booru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Post-level mapping tests for [GenericBooruAdapter]: preview/sample/file addresses and nulls. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26])
class GenericBooruAdapterPostTest {

    private val adapter = GenericBooruAdapter()

    @Test
    fun `gelbooru post keeps preview sample and file addresses`() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","sample_url":"https://img.example.test/samples/610/sample_aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo","width":2591,"height":3624}]"""

        val posts = adapter.mapPosts(json, "gelbooru")

        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/thumbnails/610/thumbnail_aa.jpg", posts[0].previewUrl)
        assertEquals("https://img.example.test/samples/610/sample_aa.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/images/610/aa.jpg", posts[0].fileUrl)
    }

    @Test
    fun `gelbooru post without preview gives null preview`() {
        val json = """[{"sample_url":"https://img.example.test/samples/610/sample_aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""

        val posts = adapter.mapPosts(json, "gelbooru")

        assertEquals(1, posts.size)
        assertNull(posts[0].previewUrl)
    }

    @Test
    fun `gelbooru post with sample equal to file gives null sample`() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","sample_url":"https://img.example.test/images/610/aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""

        val posts = adapter.mapPosts(json, "gelbooru")

        assertEquals(1, posts.size)
        assertNull(posts[0].sampleUrl)
    }

    @Test
    fun `gelbooru protocol relative file url becomes https`() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","file_url":"//img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""

        val posts = adapter.mapPosts(json, "gelbooru")

        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/images/610/aa.jpg", posts[0].fileUrl)
    }

    @Test
    fun `moebooru post keeps preview sample and file addresses`() {
        val json = """[{"id":202,"tags":"cat solo","file_url":"https://img.example.test/files/bb/bb.jpg","preview_url":"https://img.example.test/data/preview/bb/bb.jpg","sample_url":"https://img.example.test/sample/bb/bb.jpg","jpeg_url":"https://img.example.test/jpeg/bb/bb.jpg"}]"""

        val posts = adapter.mapPosts(json, "moebooru")

        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/data/preview/bb/bb.jpg", posts[0].previewUrl)
        assertEquals("https://img.example.test/sample/bb/bb.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/files/bb/bb.jpg", posts[0].fileUrl)
    }
}
