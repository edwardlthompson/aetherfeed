package org.aetherfeed.app.booru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26])
class GenericBooruAdapterTest {
    private val adapter = GenericBooruAdapter()

    @Test
    fun mapsSafebooruFixture() {
        val json = """
            [
                {
                    "preview_url": "https:\/\/safebooru.org\/thumbnails\/610\/thumbnail_7a3d.jpg",
                    "file_url": "https:\/\/safebooru.org\/images\/610\/7a3d.jpg",
                    "id": 7427668,
                    "tags": "1girl blush smile snow tree",
                    "rating": "general",
                    "pid": 0
                },
                {
                    "preview_url": "https:\/\/safebooru.org\/thumbnails\/611\/thumbnail_8b4e.jpg",
                    "file_url": "https:\/\/safebooru.org\/images\/611\/8b4e.jpg",
                    "id": 7427669,
                    "tags": "cat animal",
                    "rating": "safe",
                    "pid": 1
                }
            ]
        """.trimIndent()
        val posts = adapter.mapPosts(json, sourceId = "safebooru")
        assertEquals(2, posts.size)
        val first = posts[0]
        assertEquals("safebooru:7427668", first.id)
        assertEquals("7427668", first.remoteId)
        assertEquals("https://safebooru.org/images/610/7a3d.jpg", first.fileUrl)
        assertEquals("https://safebooru.org/thumbnails/610/thumbnail_7a3d.jpg", first.previewUrl)
        assertTrue(first.tags.contains("1girl"))
        assertTrue(first.tags.contains("blush"))
        assertTrue(first.tags.contains("smile"))
        assertEquals(listOf("1girl", "blush", "smile", "snow", "tree"), first.tags)
        val second = posts[1]
        assertEquals("safebooru:7427669", second.id)
        assertEquals(listOf("cat", "animal"), second.tags)
    }

    @Test
    fun mapsKonachanFixture() {
        val json = """
            [
                {
                    "id": 411990,
                    "tags": "tagme",
                    "file_url": "https://konachan.net/image/411990/Konachan.com%20-%20411990%20tagme.jpg",
                    "preview_url": "https://konachan.net/data/preview/79/da/79daf5a67c4f6b6d9c8b2a1e.jpg",
                    "rating": "safe",
                    "width": 1920,
                    "height": 1080
                },
                {
                    "id": 411991,
                    "tags": "landscape scenery",
                    "file_url": "https://konachan.net/image/411991/Konachan.com%20-%20411991%20landscape.jpg",
                    "preview_url": "https://konachan.net/data/preview/80/da/80daf5a67c4f6b6d9c8b2a1e.jpg",
                    "rating": "safe",
                    "width": 1920,
                    "height": 1080
                }
            ]
        """.trimIndent()
        val posts = adapter.mapPosts(json, sourceId = "konachan")
        assertEquals(2, posts.size)
        val first = posts[0]
        assertEquals("konachan:411990", first.id)
        assertEquals("411990", first.remoteId)
        assertEquals("https://konachan.net/image/411990/Konachan.com%20-%20411990%20tagme.jpg", first.fileUrl)
        assertEquals("https://konachan.net/data/preview/79/da/79daf5a67c4f6b6d9c8b2a1e.jpg", first.previewUrl)
        assertEquals(listOf("tagme"), first.tags)
        val second = posts[1]
        assertEquals("konachan:411991", second.id)
        assertEquals(listOf("landscape", "scenery"), second.tags)
    }

    @Test
    fun emptyBodyReturnsEmptyList() {
        assertEquals(0, adapter.mapPosts("", sourceId = "test").size)
        assertEquals(0, adapter.mapPosts("  ", sourceId = "test").size)
        assertEquals(0, adapter.mapPosts("{}", sourceId = "test").size)
        assertEquals(0, adapter.mapPosts("[]", sourceId = "test").size)
    }

    @Test
    fun buildsGelbooruSearchUrl() {
        // Using companion object function
        val url = GenericBooruAdapter.gelbooruSearchUrl(
            baseUrl = "https://safebooru.org",
            query = BooruSearchQuery(tags = listOf("cat", "safe"), page = 1, limit = 20)
        )
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0&tags=cat+safe",
            url
        )
        val page2 = GenericBooruAdapter.gelbooruSearchUrl(
            baseUrl = "https://safebooru.org",
            query = BooruSearchQuery(tags = listOf("cat", "safe"), page = 2, limit = 10)
        )
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=10&pid=1&tags=cat+safe",
            page2
        )
        val noTags = GenericBooruAdapter.gelbooruSearchUrl(
            baseUrl = "https://safebooru.org",
            query = BooruSearchQuery(tags = emptyList(), page = 1, limit = 20)
        )
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0",
            noTags
        )
    }

    @Test
    fun buildsMoebooruSearchUrl() {
        val url = GenericBooruAdapter.moebooruSearchUrl(
            baseUrl = "https://konachan.net",
            query = BooruSearchQuery(tags = listOf("rating:safe"), page = 1, limit = 20)
        )
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=1&tags=rating:safe",
            url
        )
        val page2 = GenericBooruAdapter.moebooruSearchUrl(
            baseUrl = "https://konachan.net",
            query = BooruSearchQuery(tags = listOf("rating:safe", "landscape"), page = 2, limit = 10)
        )
        assertEquals(
            "https://konachan.net/post.json?limit=10&page=2&tags=rating:safe+landscape",
            page2
        )
        val noTags = GenericBooruAdapter.moebooruSearchUrl(
            baseUrl = "https://konachan.net",
            query = BooruSearchQuery(tags = emptyList(), page = 1, limit = 20)
        )
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=1",
            noTags
        )
    }
}