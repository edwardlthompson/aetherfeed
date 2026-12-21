package org.aetherfeed.app.booru

import org.robolectric.RobolectricTestRunner
import org.aetherfeed.app.domain.BooruPost
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Test-first for GenericBooruAdapter (Gelbooru/Moebooru style boards).
 * Inline fixtures matching live responses from Safebooru and Konachan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26])
class GenericBooruAdapterTest {

    private val adapter = GenericBooruAdapter()

    @Test
    fun `maps Safebooru JSON to posts with id, fileUrl, previewUrl, tags`() {
        // Safebooru style response (escaped slashes as in actual API)
        val json = """[{"preview_url":"https:\/\/safebooru.org\/thumbnails\/610\/thumbnail_7a3d.jpg","file_url":"https:\/\/safebooru.org\/images\/610\/7a3d.jpg","id":7427668,"tags":"1girl blush smile snow tree","rating":"general"}]"""

        val posts = adapter.mapPosts(json, "safebooru")
        
        assertEquals(1, posts.size)
        assertEquals("safebooru:7427668", posts[0].id)
        assertEquals("https://safebooru.org/images/610/7a3d.jpg", posts[0].fileUrl)
        assertEquals("https://safebooru.org/thumbnails/610/thumbnail_7a3d.jpg", posts[0].previewUrl)
        assertEquals(listOf("1girl", "blush", "smile", "snow", "tree"), posts[0].tags)
    }

    @Test
    fun `maps Konachan JSON to posts`() {
        // Konachan/Moebooru style response
        val json = """[{"id":411990,"tags":"tagme","file_url":"https://konachan.net/sample/Konachan.com_-_411990_tagme.jpg","preview_url":"https://konachan.net/data/preview/79/da/79da1234.jpg"}]"""

        val posts = adapter.mapPosts(json, "konachan")
        
        assertEquals(1, posts.size)
        assertEquals("konachan:411990", posts[0].id)
        assertEquals("https://konachan.net/sample/Konachan.com_-_411990_tagme.jpg", posts[0].fileUrl)
        assertEquals("https://konachan.net/data/preview/79/da/79da1234.jpg", posts[0].previewUrl)
        assertEquals(listOf("tagme"), posts[0].tags)
    }

    @Test
    fun `empty body returns empty list`() {
        val posts = adapter.mapPosts("", "any")
        assertEquals(emptyList<BooruPost>(), posts)
    }

    @Test
    fun `gelbooruSearchUrl builds Safebooru URL with page 1`() {
        val url = GenericBooruAdapter.gelbooruSearchUrl(
            "https://safebooru.org",
            BooruSearchQuery(tags = listOf("cat", "safe"), page = 1, limit = 20)
        )
        assertEquals("https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0&tags=cat+safe", url)
    }

    @Test
    fun `gelbooruSearchUrl builds Safebooru URL with page 2 giving pid=1`() {
        val url = GenericBooruAdapter.gelbooruSearchUrl(
            "https://safebooru.org",
            BooruSearchQuery(tags = listOf("cat"), page = 2, limit = 20)
        )
        assertEquals("https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=1&tags=cat", url)
    }

    @Test
    fun `gelbooruSearchUrl omits tags param when empty`() {
        val url = GenericBooruAdapter.gelbooruSearchUrl(
            "https://safebooru.org",
            BooruSearchQuery(tags = emptyList(), page = 1, limit = 20)
        )
        assertEquals("https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0", url)
    }

    @Test
    fun `moebooruSearchUrl builds Konachan URL with tags`() {
        val url = GenericBooruAdapter.moebooruSearchUrl(
            "https://konachan.net",
            BooruSearchQuery(tags = listOf("rating:safe"), page = 1, limit = 20)
        )
        assertEquals("https://konachan.net/post.json?limit=20&page=1&tags=rating:safe", url)
    }

    @Test
    fun `moebooruSearchUrl builds URL with page 2`() {
        val url = GenericBooruAdapter.moebooruSearchUrl(
            "https://konachan.net",
            BooruSearchQuery(tags = listOf("test"), page = 2, limit = 50)
        )
        assertEquals("https://konachan.net/post.json?limit=50&page=2&tags=test", url)
    }
}
