package org.aetherfeed.shared.domain.booru

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.BooruPost

/** Test-first port of the two Android adapter tests plus the new shared-parser cases. */
class BooruParsersTest {

    private fun gelbooruUrl(
        base: String = "https://safebooru.org",
        tags: List<String> = emptyList(),
        page: Int = 1,
        limit: Int = 20,
    ) = BooruParsers.searchUrl(
        BooruSource("safebooru", base, BooruSourceKind.Gelbooru),
        BooruSearchQuery(tags, page, limit),
    )

    private fun genericUrl(
        base: String = "https://konachan.net",
        tags: List<String> = emptyList(),
        page: Int = 1,
        limit: Int = 20,
        defaultTags: List<String> = emptyList(),
    ) = BooruParsers.searchUrl(
        BooruSource("konachan", base, BooruSourceKind.Generic, defaultTags),
        BooruSearchQuery(tags, page, limit),
    )

    private fun danbooruUrl(
        base: String = "https://danbooru.example",
        tags: List<String> = emptyList(),
        page: Int = 1,
        limit: Int = 20,
        defaultTags: List<String> = emptyList(),
    ) = BooruParsers.searchUrl(
        BooruSource("danbooru", base, BooruSourceKind.Danbooru, defaultTags),
        BooruSearchQuery(tags, page, limit),
    )

    // ---- ported GenericBooruAdapterTest cases ----

    @Test
    fun mapsSafebooruJsonToPostsWithIdFileUrlPreviewUrlTags() {
        val json = """[{"preview_url":"https:\/\/safebooru.org\/thumbnails\/610\/thumbnail_7a3d.jpg","file_url":"https:\/\/safebooru.org\/images\/610\/7a3d.jpg","id":7427668,"tags":"1girl blush smile snow tree","rating":"general"}]"""
        val posts = BooruParsers.parseGeneric(json, "safebooru")
        assertEquals(1, posts.size)
        assertEquals("safebooru:7427668", posts[0].id)
        assertEquals("https://safebooru.org/images/610/7a3d.jpg", posts[0].fileUrl)
        assertEquals("https://safebooru.org/thumbnails/610/thumbnail_7a3d.jpg", posts[0].previewUrl)
        assertEquals(listOf("1girl", "blush", "smile", "snow", "tree"), posts[0].tags)
    }

    @Test
    fun mapsKonachanJsonToPosts() {
        val json = """[{"id":411990,"tags":"tagme","file_url":"https://konachan.net/sample/Konachan.com_-_411990_tagme.jpg","preview_url":"https://konachan.net/data/preview/79/da/79da1234.jpg"}]"""
        val posts = BooruParsers.parseGeneric(json, "konachan")
        assertEquals(1, posts.size)
        assertEquals("konachan:411990", posts[0].id)
        assertEquals("https://konachan.net/sample/Konachan.com_-_411990_tagme.jpg", posts[0].fileUrl)
        assertEquals("https://konachan.net/data/preview/79/da/79da1234.jpg", posts[0].previewUrl)
        assertEquals(listOf("tagme"), posts[0].tags)
    }

    @Test
    fun emptyBodyReturnsEmptyList() {
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric("", "any"))
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseDanbooru("", "any"))
    }

    @Test
    fun gelbooruSearchUrlBuildsSafebooruUrlWithPage1() {
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0&tags=cat+safe",
            gelbooruUrl(tags = listOf("cat", "safe")),
        )
    }

    @Test
    fun gelbooruSearchUrlBuildsSafebooruUrlWithPage2GivingPid1() {
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=1&tags=cat",
            gelbooruUrl(tags = listOf("cat"), page = 2),
        )
    }

    @Test
    fun gelbooruSearchUrlOmitsTagsParamWhenEmpty() {
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0",
            gelbooruUrl(),
        )
    }

    @Test
    fun moebooruSearchUrlBuildsKonachanUrlWithTags() {
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=1&tags=rating:safe",
            genericUrl(tags = listOf("rating:safe")),
        )
    }

    @Test
    fun moebooruSearchUrlBuildsUrlWithPage2() {
        assertEquals(
            "https://konachan.net/post.json?limit=50&page=2&tags=test",
            genericUrl(tags = listOf("test"), page = 2, limit = 50),
        )
    }

    @Test
    fun gelbooruPostKeepsPreviewSampleAndFileAddresses() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","sample_url":"https://img.example.test/samples/610/sample_aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo","width":2591,"height":3624}]"""
        val posts = BooruParsers.parseGeneric(json, "gelbooru")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/thumbnails/610/thumbnail_aa.jpg", posts[0].previewUrl)
        assertEquals("https://img.example.test/samples/610/sample_aa.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/images/610/aa.jpg", posts[0].fileUrl)
    }

    @Test
    fun gelbooruPostWithoutPreviewGivesNullPreview() {
        val json = """[{"sample_url":"https://img.example.test/samples/610/sample_aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""
        val posts = BooruParsers.parseGeneric(json, "gelbooru")
        assertEquals(1, posts.size)
        assertNull(posts[0].previewUrl)
    }

    @Test
    fun gelbooruPostWithSampleEqualToFileGivesNullSample() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","sample_url":"https://img.example.test/images/610/aa.jpg","file_url":"https://img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""
        val posts = BooruParsers.parseGeneric(json, "gelbooru")
        assertEquals(1, posts.size)
        assertNull(posts[0].sampleUrl)
    }

    @Test
    fun gelbooruProtocolRelativeFileUrlBecomesHttps() {
        val json = """[{"preview_url":"https://img.example.test/thumbnails/610/thumbnail_aa.jpg","file_url":"//img.example.test/images/610/aa.jpg","id":101,"tags":"cat solo"}]"""
        val posts = BooruParsers.parseGeneric(json, "gelbooru")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/images/610/aa.jpg", posts[0].fileUrl)
    }

    @Test
    fun moebooruPostKeepsPreviewSampleAndFileAddresses() {
        val json = """[{"id":202,"tags":"cat solo","file_url":"https://img.example.test/files/bb/bb.jpg","preview_url":"https://img.example.test/data/preview/bb/bb.jpg","sample_url":"https://img.example.test/sample/bb/bb.jpg","jpeg_url":"https://img.example.test/jpeg/bb/bb.jpg"}]"""
        val posts = BooruParsers.parseGeneric(json, "moebooru")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/data/preview/bb/bb.jpg", posts[0].previewUrl)
        assertEquals("https://img.example.test/sample/bb/bb.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/files/bb/bb.jpg", posts[0].fileUrl)
    }

    // ---- ported DanbooruAdapterTest cases ----

    @Test
    fun mapsFixturePostsAndTags() {
        // Hand-written inline equivalent of the Android resource fixture
        // /danbooru_posts.json (shared tests have no Android resources).
        val json = """[{"id":42,"tag_string":"scenery sky","file_url":"https://example.test/files/42.png","preview_file_url":"https://example.test/previews/42.jpg"},{"id":43,"tag_string":"abstract pattern","file_url":"https://example.test/files/43.png"}]"""
        val posts = BooruParsers.parseDanbooru(json, sourceId = "fixture")
        assertEquals(2, posts.size)
        assertEquals("fixture:42", posts[0].id)
        assertEquals("42", posts[0].remoteId)
        assertTrue(posts[0].tags.contains("scenery"))
        assertEquals("https://example.test/previews/42.jpg", posts[0].previewUrl)
        assertEquals("https://example.test/files/43.png", posts[1].fileUrl)
        assertTrue(posts[1].tags.contains("abstract"))
    }

    @Test
    fun mapsLargeFileUrlAsSampleWhenDifferentFromFile() {
        val json = """[{"id":42,"tag_string":"cat solo","file_url":"https://img.example.test/originals/42.jpg","large_file_url":"https://img.example.test/samples/42.jpg","preview_file_url":"https://img.example.test/previews/42.jpg"}]"""
        val posts = BooruParsers.parseDanbooru(json, sourceId = "danbooru")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/originals/42.jpg", posts[0].fileUrl)
        assertEquals("https://img.example.test/samples/42.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/previews/42.jpg", posts[0].previewUrl)
    }

    @Test
    fun givesNullSampleWhenLargeFileUrlEqualsFile() {
        val json = """[{"id":42,"tag_string":"cat solo","file_url":"https://img.example.test/files/42.jpg","large_file_url":"https://img.example.test/files/42.jpg"}]"""
        val posts = BooruParsers.parseDanbooru(json, sourceId = "danbooru")
        assertEquals(1, posts.size)
        assertNull(posts[0].sampleUrl)
    }

    @Test
    fun resolvesProtocolRelativeAddressesToHttps() {
        val json = """[{"id":42,"tag_string":"cat solo","file_url":"//img.example.test/originals/42.jpg","large_file_url":"//img.example.test/samples/42.jpg","preview_file_url":"//img.example.test/previews/42.jpg"}]"""
        val posts = BooruParsers.parseDanbooru(json, sourceId = "danbooru")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/originals/42.jpg", posts[0].fileUrl)
        assertEquals("https://img.example.test/samples/42.jpg", posts[0].sampleUrl)
        assertEquals("https://img.example.test/previews/42.jpg", posts[0].previewUrl)
    }

    @Test
    fun buildsTagSearchUrlForDanbooru() {
        assertEquals(
            "https://danbooru.example/posts.json?tags=landscape+safe&page=2&limit=20",
            danbooruUrl(tags = listOf("landscape", "safe"), page = 2),
        )
    }

    // ---- new shared-parser cases ----

    @Test
    fun objectWithPostsArrayIsParsed() {
        val json = """{"posts":[{"id":1,"file_url":"https://a.test/1.jpg","tags":"cat"}]}"""
        assertEquals(1, BooruParsers.parseGeneric(json, "s").size)
        assertEquals(1, BooruParsers.parseDanbooru(json, "s").size)
    }

    @Test
    fun objectWithPostArrayIsParsed() {
        val json = """{"post":[{"id":2,"file_url":"https://a.test/2.jpg","tags":"cat"},{"id":3,"file_url":"https://a.test/3.jpg","tags":"dog"}]}"""
        val generic = BooruParsers.parseGeneric(json, "s")
        assertEquals(2, generic.size)
        assertEquals("s:2", generic[0].id)
        val danbooru = BooruParsers.parseDanbooru(json, "s")
        assertEquals(2, danbooru.size)
        assertEquals("s:3", danbooru[1].id)
    }

    @Test
    fun anyOtherObjectIsOnePost() {
        val json = """{"id":9,"file_url":"https://a.test/9.jpg","tags":"solo"}"""
        val posts = BooruParsers.parseGeneric(json, "s")
        assertEquals(1, posts.size)
        assertEquals("s:9", posts[0].id)
    }

    @Test
    fun malformedJsonBlankAndPlainTextGiveNoPosts() {
        for (bad in listOf("""[{"id":1,""", "   ", "just some text", "null", "\"hello\"")) {
            assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric(bad, "s"), bad)
            assertEquals(emptyList<BooruPost>(), BooruParsers.parseDanbooru(bad, "s"), bad)
        }
    }

    @Test
    fun entriesThatAreNotObjectsGiveNoPosts() {
        val json = """[1,"x",null,true,{},[],{"id":5}]"""
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric(json, "s"))
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseDanbooru(json, "s"))
    }

    @Test
    fun numericLongDoubleAndStringIds() {
        val json = """[{"id":100,"file_url":"https://a.test/a.jpg","tags":"a"},{"id":7.0,"file_url":"https://a.test/b.jpg","tags":"b"},{"id":" 99 ","file_url":"https://a.test/c.jpg","tags":"c"}]"""
        val posts = BooruParsers.parseGeneric(json, "s")
        assertEquals(3, posts.size)
        assertEquals(listOf("s:100", "s:7", "s:99"), posts.map { it.id })
        assertEquals(listOf("100", "7", "99"), posts.map { it.remoteId })
    }

    @Test
    fun doubleIdWithFractionSkipsThePost() {
        val json = """[{"id":7.5,"file_url":"https://a.test/a.jpg","tags":"a"}]"""
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric(json, "s"))
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseDanbooru(json, "s"))
    }

    @Test
    fun jsonNullPreviewGivesNullNotTheTextNull() {
        val json = """[{"id":1,"file_url":"https://a.test/a.jpg","preview_url":null,"tags":"cat"}]"""
        val posts = BooruParsers.parseGeneric(json, "s")
        assertEquals(1, posts.size)
        assertNull(posts[0].previewUrl)
    }

    @Test
    fun numberOrObjectWhereTextIsExpectedCountsAsMissing() {
        val json = """[{"id":1,"file_url":"https://a.test/a.jpg","preview_url":42,"sample_url":{"x":1},"tags":99}]"""
        val posts = BooruParsers.parseGeneric(json, "s")
        assertEquals(1, posts.size)
        assertNull(posts[0].previewUrl)
        assertNull(posts[0].sampleUrl)
        assertEquals(emptyList(), posts[0].tags)
    }

    @Test
    fun numericFileUrlSkipsThePost() {
        val json = """[{"id":1,"file_url":123,"tags":"cat"}]"""
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric(json, "s"))
    }

    @Test
    fun postWithoutFileUrlIsSkipped() {
        val json = """[{"id":1,"preview_url":"https://a.test/p.jpg","tags":"cat"}]"""
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseGeneric(json, "s"))
        assertEquals(emptyList<BooruPost>(), BooruParsers.parseDanbooru(json, "s"))
    }

    @Test
    fun sampleEqualToResolvedFileUrlIsDropped() {
        val json = """[{"id":1,"file_url":"//img.example.test/images/aa.jpg","sample_url":"https://img.example.test/images/aa.jpg","tags":"cat"}]"""
        val posts = BooruParsers.parseGeneric(json, "s")
        assertEquals(1, posts.size)
        assertEquals("https://img.example.test/images/aa.jpg", posts[0].fileUrl)
        assertNull(posts[0].sampleUrl)
    }

    @Test
    fun danbooruFallsBackToLargeFileUrlAndPreviewUrl() {
        val json = """[{"id":1,"large_file_url":"https://a.test/large.jpg","preview_url":"https://a.test/p.jpg","tags":"cat solo"}]"""
        val posts = BooruParsers.parseDanbooru(json, "d")
        assertEquals(1, posts.size)
        assertEquals("https://a.test/large.jpg", posts[0].fileUrl)
        assertNull(posts[0].sampleUrl)
        assertEquals("https://a.test/p.jpg", posts[0].previewUrl)
        assertEquals(listOf("cat", "solo"), posts[0].tags)
    }

    @Test
    fun searchUrlMergesDefaultTagsDistinctly() {
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=2&tags=rating:safe+cat",
            genericUrl(tags = listOf("cat"), page = 2, defaultTags = listOf("rating:safe")),
        )
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=2&tags=rating:safe+cat",
            genericUrl(tags = listOf("rating:safe", "cat"), page = 2, defaultTags = listOf("rating:safe")),
        )
        assertEquals(
            "https://konachan.net/post.json?limit=20&page=1",
            genericUrl(defaultTags = emptyList()),
        )
        assertEquals(
            "https://danbooru.example/posts.json?page=3&limit=10",
            danbooruUrl(page = 3, limit = 10),
        )
        assertEquals(
            "https://danbooru.example/posts.json?tags=rating:safe+cat&page=1&limit=20",
            danbooruUrl(tags = listOf("cat", " ", ""), defaultTags = listOf("rating:safe")),
        )
        assertEquals(
            "https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=5&pid=0&tags=rating:safe+cat",
            BooruParsers.searchUrl(
                BooruSource("safebooru", "https://safebooru.org", BooruSourceKind.Gelbooru, listOf("rating:safe")),
                BooruSearchQuery(listOf("cat"), 1, 5),
            ),
        )
    }

    @Test
    fun booruSourcesAllHasTheTwoEntries() {
        assertEquals(listOf("safebooru", "konachan"), BooruSources.ALL.map { it.id })
        assertEquals(BooruSourceKind.Gelbooru, BooruSources.ALL[0].kind)
        assertEquals(BooruSourceKind.Generic, BooruSources.ALL[1].kind)
        assertEquals(emptyList(), BooruSources.ALL[0].defaultTags)
        assertEquals(listOf("rating:safe"), BooruSources.ALL[1].defaultTags)
        assertEquals("https://safebooru.org", BooruSources.ALL[0].baseUrl)
        assertEquals("https://konachan.net", BooruSources.ALL[1].baseUrl)
    }
}
