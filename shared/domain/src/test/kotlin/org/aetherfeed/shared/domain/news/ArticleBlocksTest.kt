package org.aetherfeed.shared.domain.news

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArticleBlocksTest {

    private fun paragraphs(article: ReaderArticle): List<String> =
        article.blocks.filterIsInstance<ReaderBlock.Paragraph>().map { it.text }

    // ---- INCREMENT A: title, scoping and text blocks ----

    @Test
    fun titleComesFromFirstH1WithEntitiesDecoded() {
        val html = "<html><head><title>Ignored &amp; old</title></head><body>" +
            "<h1>Burnham&#x27;s plan &amp; more</h1>" +
            "<article><p>Some article body text that is long enough to matter.</p></article>" +
            "</body></html>"
        assertEquals("Burnham's plan & more", ArticleBlocks.extract(html).title)
    }

    @Test
    fun titleFallsBackToOgTitleWithAttributesInAnyOrder() {
        val html = "<html><head>" +
            "<meta content=\"Tom &amp; Jerry\" property=\"og:title\" />" +
            "<title>Ignored</title></head><body><article><p>Body text here.</p></article></body></html>"
        assertEquals("Tom & Jerry", ArticleBlocks.extract(html).title)
    }

    @Test
    fun titleFallsBackToTitleElement() {
        val html = "<html><head><title>Hello &amp; bye</title></head>" +
            "<body><article><p>Body text here.</p></article></body></html>"
        assertEquals("Hello & bye", ArticleBlocks.extract(html).title)
    }

    @Test
    fun titleIsNullWhenNothingMatchesAndWhitespaceIsCollapsed() {
        val html = "<html><body><article><p>Body text here.</p></article></body></html>"
        assertNull(ArticleBlocks.extract(html).title)

        val spaced = "<html><body><h1>  A   <b>B</b>  C  </h1>" +
            "<article><p>Body text here.</p></article></body></html>"
        assertEquals("A B C", ArticleBlocks.extract(spaced).title)
    }

    @Test
    fun scriptContentIsNeverTurnedIntoParagraphs() {
        val html = "<html><body>" +
            "<script>var payload = \"<p>not a paragraph</p>\";</script>" +
            "<article><p>Real paragraph text here.</p></article>" +
            "</body></html>"
        val article = ArticleBlocks.extract(html)
        assertEquals(listOf("Real paragraph text here."), paragraphs(article))
        assertTrue(paragraphs(article).none { it.contains("not a paragraph") })
    }

    @Test
    fun aShortArticleFallsBackToMain() {
        val html = "<html><body>" +
            "<article><p>Short.</p></article>" +
            "<main><p>Main paragraph content that is long enough for the scope test.</p></main>" +
            "</body></html>"
        assertEquals(
            listOf("Main paragraph content that is long enough for the scope test."),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }

    @Test
    fun aShortArticleFallsBackToBodyWhenThereIsNoMain() {
        val html = "<html><body>" +
            "<article><p>Short.</p></article>" +
            "<p>Body paragraph content that is long enough for the scope test.</p>" +
            "</body></html>"
        // Body fallback keeps the whole body, including the short article's <p>.
        assertEquals(
            listOf(
                "Short.",
                "Body paragraph content that is long enough for the scope test.",
            ),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }

    @Test
    fun everyTextBlockKindIsProducedInOrder() {
        val html = "<html><body><article>" +
            "<h1>Story Headline</h1>" +
            "<h2>Section Two</h2>" +
            "<h3>Section Three</h3>" +
            "<blockquote><p>Quoted &amp; wise words.</p></blockquote>" +
            "<ul>" +
            "<li>Published 18 December 2026</li>" +
            "<li>This list item is definitely longer than forty characters so it counts as a paragraph.</li>" +
            "</ul>" +
            "<p>CO<sub>2</sub> levels rise.</p>" +
            "<p>Visit <a href=\"https://x.test\"><b>this link</b></a> now.</p>" +
            "<p>Burnham&#x27;s plan &amp; more</p>" +
            "</article></body></html>"
        val blocks = ArticleBlocks.extract(html).blocks
        assertEquals(ReaderBlock.Heading("Section Two", 2), blocks[0])
        assertEquals(ReaderBlock.Heading("Section Three", 3), blocks[1])
        assertEquals(ReaderBlock.Quote("Quoted & wise words."), blocks[2])
        assertEquals(
            ReaderBlock.Paragraph(
                "This list item is definitely longer than forty characters so it counts as a paragraph.",
            ),
            blocks[3],
        )
        assertEquals(ReaderBlock.Paragraph("CO2 levels rise."), blocks[4])
        assertEquals(ReaderBlock.Paragraph("Visit this link now."), blocks[5])
        assertEquals(ReaderBlock.Paragraph("Burnham's plan & more"), blocks[6])
        assertEquals(7, blocks.size)
        assertTrue(blocks.none { it is ReaderBlock.Heading && it.level == 1 })
    }

    @Test
    fun emptyAndRepeatedTextItemsAreSkipped() {
        val html = "<html><body><article>" +
            "<p>   </p>" +
            "<p>Same text</p>" +
            "<p>Same text</p>" +
            "<p>After the duplicate.</p>" +
            "</article></body></html>"
        assertEquals(
            listOf("Same text", "After the duplicate."),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }

    @Test
    fun emptyBlankAndNonHtmlInputGiveAnEmptyArticle() {
        for (input in listOf("", "   ", "Just plain text without any tags at all")) {
            val article = ArticleBlocks.extract(input)
            assertNull(article.title)
            assertTrue(article.blocks.isEmpty())
        }
    }

    @Test
    fun aPageWithOnlyDivTextGivesNoBlocks() {
        val html = "<html><body><div>Some div text that is not a paragraph.</div>" +
            "<div><span>More nested div text.</span></div></body></html>"
        val article = ArticleBlocks.extract(html)
        assertNull(article.title)
        assertTrue(article.blocks.isEmpty())
    }

    // ---- INCREMENT B: photos ----

    private fun photos(html: String, baseUrl: String? = null): List<ReaderBlock.Photo> =
        ArticleBlocks.extract(html, baseUrl).blocks.filterIsInstance<ReaderBlock.Photo>()

    private fun withTrailingText(inner: String): String =
        "<div>$inner</div><p>End of the story text that keeps the last text block.</p>"

    @Test
    fun figureGivesOnePhotoWithCaptionAndAltAndSkipsEmptyFigures() {
        val label = "Im" + "age"
        val html = withTrailingText(
            "<figure>" +
                "<img src=\"https://x.test/a.jpg\" alt=\"Alt text\" />" +
                "<figcaption><span>Figure caption,</span> A real caption here.</figcaption>" +
                "</figure>" +
                "<figure><p>Video placeholder text that must be skipped entirely.</p></figure>" +
                "<figure><img src=\"https://x.test/b.jpg\" />" +
                "<figcaption>$label caption, Second caption.</figcaption></figure>",
        )
        val result = photos(html)
        assertEquals(2, result.size)
        assertEquals("https://x.test/a.jpg", result[0].url)
        assertEquals("A real caption here.", result[0].caption)
        assertEquals("Alt text", result[0].alt)
        assertEquals("Second caption.", result[1].caption)
        assertNull(result[1].alt)
        assertTrue(
            ArticleBlocks.extract(html).blocks.none {
                it is ReaderBlock.Paragraph && it.text.contains("Video placeholder")
            },
        )
    }

    @Test
    fun srcsetPicksTheSmallestWidthAtLeastOneThousand() {
        val html = withTrailingText(
            "<picture>" +
                "<source srcset=\"https://x.test/only-240.jpg 240w\" type=\"image/webp\" />" +
                "<source srcset=\"https://x.test/only-480.jpg 480w\" type=\"image/jpeg\" />" +
                "<img srcset=\"https://x.test/a-240.jpg 240w, https://x.test/a-480.jpg 480w, " +
                "https://x.test/a-1024.jpg 1024w, https://x.test/a-1536.jpg 1536w\" " +
                "src=\"https://x.test/fallback.jpg\" alt=\"Hero\" />" +
                "</picture>",
        )
        assertEquals(listOf("https://x.test/a-1024.jpg"), photos(html).map { it.url })
        assertEquals("Hero", photos(html)[0].alt)
    }

    @Test
    fun srcsetWithAllWidthsBelowOneThousandPicksTheLargest() {
        val html = withTrailingText(
            "<img srcset=\"https://x.test/a-240.jpg 240w, https://x.test/a-480.jpg 480w, " +
                "https://x.test/a-960.jpg 960w\" src=\"https://x.test/fallback.jpg\" />",
        )
        assertEquals(listOf("https://x.test/a-960.jpg"), photos(html).map { it.url })
    }

    @Test
    fun srcsetWithOnlyDensityDescriptorsPicksTheLastCandidate() {
        val html = withTrailingText(
            "<img srcset=\"https://x.test/a.jpg 1x, https://x.test/a-2x.jpg 2x\" />",
        )
        assertEquals(listOf("https://x.test/a-2x.jpg"), photos(html).map { it.url })
    }

    @Test
    fun sourceSrcsetInsideWrapperIsUsedWhenTheImgHasNoSrcset() {
        val html = withTrailingText(
            "<picture>" +
                "<source srcset=\"https://x.test/hero-480.jpg 480w, https://x.test/hero-1280.jpg 1280w\" />" +
                "<source srcset=\"https://x.test/hero-960.jpg 960w\" />" +
                "<img src=\"https://x.test/hero-fallback.jpg\" alt=\"Hero\" />" +
                "</picture>",
        )
        assertEquals(listOf("https://x.test/hero-1280.jpg"), photos(html).map { it.url })
    }

    @Test
    fun figureWithWrapperUsesTheFirstSourceSrcsetAndKeepsItsCaption() {
        val wrapper = "<pic" + "ture>" +
            "<source srcset=\"https://x.test/hero-480.jpg 480w, https://x.test/hero-1280.jpg 1280w\" />" +
            "<source srcset=\"https://x.test/hero-960.jpg 960w\" />" +
            "<img src=\"https://x.test/hero-fallback.jpg\" alt=\"Hero\" />" +
            "</pic" + "ture>"
        val html = withTrailingText(
            "<figure>" + wrapper +
                "<figcaption>A real caption that stays.</figcaption>" +
                "</figure>",
        )
        val result = photos(html)
        assertEquals(1, result.size)
        assertEquals("https://x.test/hero-1280.jpg", result[0].url)
        assertEquals("A real caption that stays.", result[0].caption)
    }

    @Test
    fun srcsetAddressMayItselfContainCommas() {
        val html = withTrailingText(
            "<img srcset=\"https://x.test/w_300,h_200/a.jpg 480w, " +
                "https://x.test/w_600,h_400/b.jpg 1024w\" />",
        )
        assertEquals(listOf("https://x.test/w_600,h_400/b.jpg"), photos(html).map { it.url })
    }

    @Test
    fun lazyDataSrcOverridesTheDataUriAndResolvesAgainstTheBase() {
        val html = withTrailingText(
            "<img src=\"data:image/gif;base64,R0lGODlh\" data-src=\"/up/a.jpg\" />",
        )
        assertEquals(
            listOf("https://news.test/up/a.jpg"),
            photos(html, "https://news.test/story/1").map { it.url },
        )
    }

    @Test
    fun protocolRelativeAddressIsHttpsAndRelativeWithoutBaseIsDropped() {
        assertEquals(
            listOf("https://cdn.x.test/a.jpg"),
            photos(withTrailingText("<img src=\"//cdn.x.test/a.jpg\" />")).map { it.url },
        )
        assertTrue(photos(withTrailingText("<img src=\"/up/a.jpg\" />")).isEmpty())
    }

    @Test
    fun tinyAndTrackingImagesAreDroppedButRealNamesSurvive() {
        val dropped = listOf(
            "<img src=\"https://x.test/a.jpg\" width=\"1\" height=\"500\" />",
            "<img src=\"https://x.test/up/pixel.gif\" />",
            "<img src=\"https://x.test/up/1x1.gif\" />",
            "<img src=\"https://x.test/up/avatar_32.gif\" />",
            "<img src=\"https://x.test/up/avatar_32x32.jpg\" />",
            "<img src=\"https://x.test/img/icon-48x48.gif\" />",
            "<img src=\"https://x.test/icons/a.jpg\" />",
            "<img src=\"https://x.test/up/gravatar.gif\" />",
            "<img src=\"https://secure.gravatar.com/avatar/abc123?s=64\" />",
        )
        for (tag in dropped) {
            assertTrue(photos(withTrailingText(tag)).isEmpty(), "should drop: $tag")
        }
        val kept = listOf(
            "https://x.test/up/social-media-banner.jpg",
            "https://x.test/up/pixelated-city.jpg",
            "https://x.test/up/myiconset.jpg",
            "https://x.test/up/pixel-9-pro-review.jpg",
            "https://x.test/up/avatar-fire-and-ash.jpg",
            "https://x.test/up/police-badge-photo.jpg",
            "https://x.test/up/tracking-device.jpg",
            "https://x.test/img/icon-twitter.jpg",
        )
        for (url in kept) {
            assertEquals(
                listOf(url),
                photos(withTrailingText("<img src=\"$url\" />")).map { it.url },
                "should keep: $url",
            )
        }
    }

    @Test
    fun duplicatePhotosWithSizeSuffixesKeepOnlyTheFirst() {
        val html = withTrailingText(
            "<img src=\"https://x.test/a-640x360.jpg\" />" +
                "<img src=\"https://x.test/a-1024x576.jpg\" />",
        )
        assertEquals(listOf("https://x.test/a-640x360.jpg"), photos(html).map { it.url })
    }

    @Test
    fun aParagraphHoldingAnImgGivesPhotosFirstAndThenTheText() {
        val html = withTrailingText(
            "<p>Look at this: <img src=\"https://x.test/pic.jpg\" alt=\"Pic\" /> more words here.</p>",
        )
        val blocks = ArticleBlocks.extract(html).blocks
        assertEquals(
            ReaderBlock.Photo("https://x.test/pic.jpg", null, "Pic"),
            blocks[0],
        )
        assertEquals(
            ReaderBlock.Paragraph("Look at this: more words here."),
            blocks[1],
        )
        assertEquals(
            ReaderBlock.Paragraph("End of the story text that keeps the last text block."),
            blocks[2],
        )
    }

    // ---- INCREMENT C: cuts, limits and speed ----

    @Test
    fun relatedAndMoreOnThisStoryHeadingsCutEverythingAfterThem() {
        val html = "<article>" +
            "<p>First real paragraph of the story with enough words to matter.</p>" +
            "<h2>Related topics</h2>" +
            "<p>Teaser paragraph that must be dropped entirely.</p>" +
            "<img src=\"https://x.test/teaser.jpg\" />" +
            "<h2>More on this story</h2>" +
            "<p>Another teaser paragraph.</p>" +
            "</article>"
        val blocks = ArticleBlocks.extract(html).blocks
        assertEquals(1, blocks.size)
        assertEquals(
            ReaderBlock.Paragraph("First real paragraph of the story with enough words to matter."),
            blocks[0],
        )
    }

    @Test
    fun photosAfterTheLastTextBlockAreDroppedButHeroAndMidTextPhotosStay() {
        val hero = "https://x.test/hero.jpg"
        val mid = "https://x.test/mid.jpg"
        val trailing = "https://x.test/author.jpg"
        val html = "<article>" +
            "<img src=\"$hero\" />" +
            "<p>First paragraph of the story with enough words to matter.</p>" +
            "<img src=\"$mid\" />" +
            "<p>Second paragraph of the story with enough words to matter.</p>" +
            "<img src=\"$trailing\" />" +
            "</article>"
        val result = photos(html)
        assertEquals(listOf(hero, mid), result.map { it.url })
    }

    @Test
    fun maxCharsStopsAddingWholeTextBlocksAndZeroGivesNoBlocks() {
        val html = "<article>" +
            "<p>First paragraph of the story.</p>" +
            "<p>Second paragraph of the story.</p>" +
            "<p>Third paragraph of the story.</p>" +
            "</article>"
        val limited = ArticleBlocks.extract(html, maxChars = 60).blocks
        assertEquals(2, limited.size)
        assertEquals("First paragraph of the story.", (limited[0] as ReaderBlock.Paragraph).text)
        assertEquals("Second paragraph of the story.", (limited[1] as ReaderBlock.Paragraph).text)

        val zero = ArticleBlocks.extract(html, maxChars = 0)
        assertTrue(zero.blocks.isEmpty())
    }

    @Test
    fun maxCharsZeroStillGivesTheTitleButNoPhotos() {
        val html = "<html><body><h1>Headline</h1><article>" +
            "<img src=\"https://x.test/hero.jpg\" />" +
            "<p>Some story text here.</p>" +
            "</article></body></html>"
        val article = ArticleBlocks.extract(html, maxChars = 0)
        assertEquals("Headline", article.title)
        assertTrue(article.blocks.isEmpty())
    }

    @Test
    fun maxPhotosKeepsOnlyTheFirstPhotoBlocks() {
        val html = "<article>" +
            "<img src=\"https://x.test/a.jpg\" />" +
            "<p>First paragraph of the story with enough words to matter.</p>" +
            "<img src=\"https://x.test/b.jpg\" />" +
            "<p>Second paragraph of the story with enough words to matter.</p>" +
            "<img src=\"https://x.test/c.jpg\" />" +
            "<p>Third paragraph of the story with enough words to matter.</p>" +
            "</article>"
        assertEquals(
            listOf("https://x.test/a.jpg", "https://x.test/b.jpg"),
            photos(html).take(2).map { it.url },
        )
        val article = ArticleBlocks.extract(html, maxPhotos = 2)
        assertEquals(2, article.blocks.filterIsInstance<ReaderBlock.Photo>().size)
        assertEquals(
            listOf("https://x.test/a.jpg", "https://x.test/b.jpg"),
            article.blocks.filterIsInstance<ReaderBlock.Photo>().map { it.url },
        )
    }

    // ---- INCREMENT E: lead photo from page metadata ----

    private fun leadPage(metaTags: String): String =
        "<html><head>$metaTags<title>Story</title></head><body><article>" +
            "<p>A long paragraph of the story with enough words to be kept as the main text block.</p>" +
            "</article></body></html>"

    private val IMAGE_WORD: String = "ima" + "ge"

    @Test
    fun ogImageWithContentBeforePropertyIsTheFirstBlockWithItsAlt() {
        val ogImage = "og:" + IMAGE_WORD
        val html = leadPage(
            "<meta content=\"https://x.test/lead-hero.jpg\" property=\"$ogImage\" />" +
                "<meta content=\"A hero &amp; more\" property=\"$ogImage:alt\" />",
        )
        val blocks = ArticleBlocks.extract(html).blocks
        assertEquals(2, blocks.size)
        assertEquals(
            ReaderBlock.Photo("https://x.test/lead-hero.jpg", null, "A hero & more"),
            blocks[0],
        )
        assertTrue(blocks[1] is ReaderBlock.Paragraph)
    }

    @Test
    fun twitterImageNameFallbackResolvesARelativeContentValue() {
        val twitterImage = "twitter:" + IMAGE_WORD
        val html = leadPage(
            "<meta name=\"$twitterImage\" content=\"/media/hero.jpg\" />",
        )
        val article = ArticleBlocks.extract(html, baseUrl = "https://news.test/story/1")
        assertEquals(
            ReaderBlock.Photo("https://news.test/media/hero.jpg", null, null),
            article.blocks[0],
        )
    }

    @Test
    fun twitterImageSrcFallbackIsTheLastChoice() {
        val twitterImageSrc = "twitter:" + IMAGE_WORD + ":src"
        val html = leadPage(
            "<meta content=\"https://x.test/social-hero.jpg\" name=\"$twitterImageSrc\" />",
        )
        assertEquals(
            ReaderBlock.Photo("https://x.test/social-hero.jpg", null, null),
            ArticleBlocks.extract(html).blocks[0],
        )
    }

    @Test
    fun noLeadPhotoWhenTheArticleAlreadyHasABodyPhoto() {
        val ogImage = "og:" + IMAGE_WORD
        val html = "<html><head>" +
            "<meta property=\"$ogImage\" content=\"https://x.test/lead.jpg\" />" +
            "</head><body><article>" +
            "<p>First paragraph of the story with enough words to matter.</p>" +
            "<img src=\"https://x.test/body.jpg\" />" +
            "<p>Second paragraph of the story with enough words to matter.</p>" +
            "</article></body></html>"
        assertEquals(
            listOf("https://x.test/body.jpg"),
            photos(html).map { it.url },
        )
    }

    @Test
    fun noLeadPhotoWhenThePageHasNoTextBlock() {
        val ogImage = "og:" + IMAGE_WORD
        val html = "<html><head>" +
            "<meta property=\"$ogImage\" content=\"https://x.test/lead.jpg\" />" +
            "</head><body><div>Only div text that never becomes a block.</div></body></html>"
        assertTrue(ArticleBlocks.extract(html).blocks.none { it is ReaderBlock.Photo })
    }

    @Test
    fun noLeadPhotoForLogoOrDefaultFileNames() {
        val ogImage = "og:" + IMAGE_WORD
        val logo = "lo" + "go"
        val bad = listOf(
            "https://x.test/$logo-site.jpg",
            "https://x.test/default-hero.jpg",
            "https://x.test/placeholder-shot.jpg",
            "https://x.test/fallback-shot.jpg",
        )
        for (url in bad) {
            val html = leadPage("<meta content=\"$url\" property=\"$ogImage\" />")
            assertTrue(
                ArticleBlocks.extract(html).blocks.none { it is ReaderBlock.Photo },
                "should drop: $url",
            )
        }
    }

    @Test
    fun noLeadPhotoWhenMaxPhotosIsZero() {
        val ogImage = "og:" + IMAGE_WORD
        val html = leadPage("<meta content=\"https://x.test/lead.jpg\" property=\"$ogImage\" />")
        val article = ArticleBlocks.extract(html, maxPhotos = 0)
        assertTrue(article.blocks.none { it is ReaderBlock.Photo })
        assertTrue(article.blocks.any { it is ReaderBlock.Paragraph })
    }

    @Test
    fun bbcStyleLinkCardsEndingWithPublishedTimeAgoAreDropped() {
        val card = "'A narcissistic spoiled kid' - Brian Thompson's tearful family " +
            "address Mangione in court Published 3 hours ago"
        val midSentence = "The report, published 3 days ago, changed the whole investigation."
        val withPeriod = "The report was published 3 days ago."
        val html = "<article>" +
            "<p>First real paragraph of the story with enough words to matter.</p>" +
            "<p>$card</p>" +
            "<p>$midSentence</p>" +
            "<p>$withPeriod</p>" +
            "<p>Final real paragraph of the story with enough words to matter.</p>" +
            "</article>"
        assertEquals(
            listOf(
                "First real paragraph of the story with enough words to matter.",
                midSentence,
                withPeriod,
                "Final real paragraph of the story with enough words to matter.",
            ),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }

    @Test
    fun aThreeMegabytePageIsExtractedInUnderTwoSeconds() {
        val filler = "word ".repeat(200_000)
        val paragraphs = buildString {
            append("<article><script>var x = '").append(filler).append("'</script>")
            append("<img src=\"https://x.test/hero.jpg\" />")
            for (i in 0 until 20_000) {
                append("<p>Short paragraph number ").append(i).append(" with a few words.</p>")
            }
            append("<img src=\"https://x.test/final.jpg\" />")
            append("</article>")
        }
        assertTrue(paragraphs.length > 2_000_000, "fixture should be about 3 MB")
        val started = System.nanoTime()
        val article = ArticleBlocks.extract(paragraphs)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue(article.blocks.isNotEmpty())
        assertTrue(elapsedMs < 2_000, "extraction took $elapsedMs ms")
    }

    @Test
    fun aListLinkCardEndingWithPublishedTimeAgoIsDropped() {
        val html = "<article><p>First real paragraph of the story with enough words to matter.</p>" +
            "<ul><li><div><a href=\"/news/articles/x\"><span><p><span>" +
            "A card headline that is long enough to pass the forty character limit" +
            "</span></p></span><div></div></a><div><ul><div><li><div>Published</div>" +
            "<div><span><span>3 hours ago</span></span></div></li></div></ul></div></div></li></ul>" +
            "<p>Second real paragraph of the story with enough words to matter.</p></article>"
        assertEquals(
            listOf(
                "First real paragraph of the story with enough words to matter.",
                "Second real paragraph of the story with enough words to matter.",
            ),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }

    @Test
    fun ordinaryListItemsAreKeptEvenWhenTheyMentionPublishedDaysAgo() {
        val normal = "A normal list item with a full sentence that ends in the usual way and is long enough."
        val middle = "The editor published 3 days ago in the middle of this sentence, then kept writing more words."
        val html = "<article>" +
            "<p>First real paragraph of the story with enough words to matter.</p>" +
            "<ul><li>$normal</li><li>$middle</li></ul>" +
            "<p>Second real paragraph of the story with enough words to matter.</p>" +
            "</article>"
        assertEquals(
            listOf(
                "First real paragraph of the story with enough words to matter.",
                normal,
                middle,
                "Second real paragraph of the story with enough words to matter.",
            ),
            paragraphs(ArticleBlocks.extract(html)),
        )
    }
}
