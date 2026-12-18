package org.aetherfeed.app.booru

import kotlinx.coroutines.runBlocking
import org.aetherfeed.app.data.InMemoryLibrary
import org.aetherfeed.app.domain.ModuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26])
class LibraryBooruRepositoryTest {
    private val source =
        BooruSource(
            id = "test-dan",
            baseUrl = "https://booru.example",
            kind = BooruSourceKind.Danbooru,
        )

    private val fixture =
        """
        [
          {
            "id": 7,
            "tag_string": "cat safe",
            "file_url": "https://example.test/7.jpg"
          }
        ]
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

    @Test
    fun searchParsesFixtureWithoutNetwork() =
        runBlocking {
            val query = BooruSearchQuery(tags = listOf("cat"), page = 1, limit = 5)
            val url = DanbooruAdapter.searchUrl(source.baseUrl, query)
            val library = InMemoryLibrary()
            val repo =
                LibraryBooruRepository(
                    library = library,
                    httpClient = MapBooruHttpClient(mapOf(url to fixture)),
                    sources = mapOf(source.id to source),
                )
            val posts = repo.search(source.id, query)
            assertEquals(1, posts.size)
            assertEquals("test-dan:7", posts[0].id)
            assertEquals(listOf("cat", "safe"), posts[0].tags)
        }

    @Test
    fun searchGelbooruSource() = runBlocking {
        val gelbooruSource = BooruSource(
            id = "gelbooru-test",
            baseUrl = "https://safebooru.org",
            kind = BooruSourceKind.Gelbooru,
        )
        val query = BooruSearchQuery(tags = listOf("cat", "safe"), page = 1, limit = 5)
        val url = GenericBooruAdapter.gelbooruSearchUrl(gelbooruSource.baseUrl, query)
        val fixture = """
            [
                {
                    "preview_url": "https://safebooru.org/thumbnails/610/thumbnail_7a3d.jpg",
                    "file_url": "https://safebooru.org/images/610/7a3d.jpg",
                    "id": 7427668,
                    "tags": "cat safe"
                }
            ]
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        val library = InMemoryLibrary()
        val repo = LibraryBooruRepository(
            library = library,
            httpClient = MapBooruHttpClient(mapOf(url to fixture)),
            sources = mapOf(gelbooruSource.id to gelbooruSource),
        )
        val posts = repo.search(gelbooruSource.id, query)
        assertEquals(1, posts.size)
        assertEquals("gelbooru-test:7427668", posts[0].id)
        assertEquals(listOf("cat", "safe"), posts[0].tags)
    }

    @Test
    fun searchGenericSource() = runBlocking {
        val genericSource = BooruSource(
            id = "konachan",
            baseUrl = "https://konachan.net",
            kind = BooruSourceKind.Generic,
            defaultTags = listOf("rating:safe")
        )
        val query = BooruSearchQuery(tags = emptyList(), page = 1, limit = 5)
        // The repository will merge default tags, so we need to pre-merge for the mock
        val mergedTags = (genericSource.defaultTags + query.tags).distinct()
        val mergedQuery = query.copy(tags = mergedTags)
        val url = GenericBooruAdapter.moebooruSearchUrl(genericSource.baseUrl, mergedQuery)
        val fixture = """
            [
                {
                    "id": 411990,
                    "tags": "tagme",
                    "file_url": "https://konachan.net/image/411990/Konachan.com%20-%20411990%20tagme.jpg",
                    "preview_url": "https://konachan.net/data/preview/79/da/79daf5a67c4f6b6d9c8b2a1e.jpg"
                }
            ]
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        val library = InMemoryLibrary()
        val repo = LibraryBooruRepository(
            library = library,
            httpClient = MapBooruHttpClient(mapOf(url to fixture)),
            sources = mapOf(genericSource.id to genericSource),
        )
        val posts = repo.search(genericSource.id, query)
        assertEquals(1, posts.size)
        assertEquals("konachan:411990", posts[0].id)
        assertEquals(listOf("tagme"), posts[0].tags)
        // Ensure default tags were merged into URL building
        // The URL should contain tags=rating:safe even though query.tags is empty
        assertTrue(url.contains("tags=rating:safe"))
    }

    @Test
    fun favoritePersistsInLibrary() =
        runBlocking {
            val library = InMemoryLibrary()
            val repo =
                LibraryBooruRepository(
                    library = library,
                    httpClient = MapBooruHttpClient(emptyMap()),
                    sources = emptyMap(),
                )
            val post =
                checkNotNull(
                    DanbooruAdapter().mapPosts(fixture.decodeToString(), source.id).single(),
                )
            repo.favorite(post)
            val stars = repo.listFavorites()
            assertEquals(1, stars.size)
            assertEquals(ModuleKind.Booru, stars[0].module)
            assertEquals(post.id, stars[0].targetId)
        }

    @Test
    fun blacklistFiltersTagMatches() =
        runBlocking {
            val query = BooruSearchQuery(tags = listOf("cat"), page = 1, limit = 5)
            val url = DanbooruAdapter.searchUrl(source.baseUrl, query)
            val library = InMemoryLibrary()
            val repo =
                LibraryBooruRepository(
                    library = library,
                    httpClient = MapBooruHttpClient(mapOf(url to fixture)),
                    sources = mapOf(source.id to source),
                )
            repo.blacklist("cat")
            val posts = repo.search(source.id, query)
            assertTrue(posts.isEmpty())
        }
}
