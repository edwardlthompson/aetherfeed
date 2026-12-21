package org.aetherfeed.shared.domain.news

object ReaderDisplay {
    private const val MIN_PAGE_CHARS = 80

    fun build(
        page: String?,
        summary: String?,
        baseUrl: String,
        showPhotos: Boolean,
    ): ReaderArticle {
        val candidates = listOfNotNull(
            page?.takeIf { it.isNotBlank() && it.length >= MIN_PAGE_CHARS },
            summary,
        )
        for (candidate in candidates) {
            val article = ArticleBlocks.extract(candidate, baseUrl)
            if (article.blocks.any { it is ReaderBlock.Heading || it is ReaderBlock.Paragraph || it is ReaderBlock.Quote }) {
                return withoutPhotosIfNeeded(article, showPhotos)
            }
        }

        val plain = HtmlText.toPlainText(summary.orEmpty())
        val blocks = plain.split('\n', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ReaderBlock.Paragraph(it) as ReaderBlock }
        return ReaderArticle(null, blocks)
    }

    private fun withoutPhotosIfNeeded(article: ReaderArticle, showPhotos: Boolean): ReaderArticle {
        if (showPhotos) return article
        return article.copy(blocks = article.blocks.filterNot { it is ReaderBlock.Photo })
    }
}
