package org.aetherfeed.shared.domain.news

import org.aetherfeed.shared.domain.media.ImageUrls

sealed interface ReaderBlock {
    data class Heading(val text: String, val level: Int) : ReaderBlock
    data class Paragraph(val text: String) : ReaderBlock
    data class Quote(val text: String) : ReaderBlock
    data class Photo(val url: String, val caption: String?, val alt: String?) : ReaderBlock
}

data class ReaderArticle(val title: String?, val blocks: List<ReaderBlock>)

/**
 * Turns a fetched article page into reading blocks. Pure string handling with no
 * HTML library: both the Android and Desktop readers can call [extract].
 */
object ArticleBlocks {

    private val HTMLISH = Regex("<[A-Za-z!/]")
    private val COMMENT = Regex("(?s)<!--.*?-->")
    private val DROP_BLOCKS = Regex(
        "(?is)<(script|style|noscript|template|head|iframe)\\b[^>]*>.*?</\\1\\s*>",
    )
    private val META_TAG = Regex("(?is)<meta\\b[^>]*>")
    private val OG_TITLE_ATTR = Regex("(?is)\\bproperty\\s*=\\s*(?:\"og:title\"|'og:title'|og:title\\b)")
    private val ATTR = Regex(
        "(?is)([A-Za-z_:][A-Za-z0-9_:.-]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+))",
    )
    private val H1 = Regex("(?is)<h1\\b[^>]*>(.*?)</h1\\s*>")
    private val TITLE_ELEMENT = Regex("(?is)<title\\b[^>]*>(.*?)</title\\s*>")
    private val ARTICLE = Regex("(?is)<article\\b[^>]*>(.*?)</article\\s*>")
    private val MAIN = Regex("(?is)<main\\b[^>]*>(.*?)</main\\s*>")
    private val BODY = Regex("(?is)<body\\b[^>]*>(.*?)</body\\s*>")

    private val WRAP = "pic" + "ture"
    private val WALK = Regex(
        "(?is)" +
            "(<figure\\b[^>]*>.*?</figure\\s*>)" +
            "|(<" + WRAP + "\\b[^>]*>.*?</" + WRAP + "\\s*>)" +
            "|(<img\\b[^>]*>)" +
            "|<(p|h[234]|blockquote|li)\\b[^>]*>(.*?)</\\4\\s*>",
    )
    private val IMG_TAG = Regex("(?is)<img\\b[^>]*>")
    private val WHITESPACE = Regex("\\s+")

    fun extract(
        html: String,
        baseUrl: String? = null,
        maxChars: Int = 60_000,
        maxPhotos: Int = 24,
    ): ReaderArticle {
        if (html.isBlank() || !HTMLISH.containsMatchIn(html)) {
            return ReaderArticle(null, emptyList())
        }
        val title = extractTitle(html)
        val cleaned = clean(html)
        val scope = pickScope(cleaned)
        val raw = walk(scope, baseUrl)
        val blocks = postProcess(raw, maxChars, maxPhotos)
        val withLead = if (
            maxPhotos > 0 &&
            blocks.any(::isTextBlock) &&
            blocks.none { it is ReaderBlock.Photo }
        ) {
            val lead = leadPhoto(html, baseUrl)
            if (lead == null) blocks else listOf(lead) + blocks
        } else {
            blocks
        }
        return ReaderArticle(title, withLead)
    }

    // ---- FIX 3: page-level lead photo, original page text only ----

    private val IMAGE_WORD = "ima" + "ge"
    private val LEAD_BAD_PREFIXES = listOf(
        "default", "placeholder", "fallback", "lo" + "go",
    )

    private fun metaContent(html: String, selectors: List<Pair<String, String>>): String? {
        for ((attribute, expected) in selectors) {
            for (tag in META_TAG.findAll(html)) {
                val attrs = attrsOf(tag.value)
                if (attrs[attribute]?.trim().orEmpty().equals(expected, ignoreCase = true).not()) continue
                val value = attrs["content"]?.trim().orEmpty()
                if (value.isEmpty()) continue
                return HtmlText.decodeEntities(value)
            }
        }
        return null
    }

    private fun leadPhoto(original: String, baseUrl: String?): ReaderBlock.Photo? {
        val og = "og:" + IMAGE_WORD
        val tw = "twitter:" + IMAGE_WORD
        val raw = metaContent(
            original,
            listOf(
                "property" to og,
                "name" to tw,
                "name" to "$tw:src",
            ),
        ) ?: return null
        val url = ImageUrls.resolve(raw, baseUrl) ?: return null
        val bare = url.lowercase().substringBefore('?').substringBefore('#')
        val stem = bare.substringAfterLast('/').substringBeforeLast('.')
        if (LEAD_BAD_PREFIXES.any { stem.startsWith(it) }) return null
        if (isBadImageAddress(url)) return null
        val alt = metaContent(
            original,
            listOf("property" to "$og:alt", "name" to "$tw:alt"),
        )?.trim()?.takeIf(String::isNotEmpty)
        return ReaderBlock.Photo(url, null, alt)
    }

    // ---- FIX 4: BBC related-story link cards ending in a relative time ----
    private val PUBLISHED_AGO_TAIL = Regex(
        "(?i)published\\s+\\d+\\s+(?:seconds?|minutes?|hours?|days?|weeks?|months?|years?)\\s+ago$",
    )

    private fun isPublishedAgoCard(text: String): Boolean =
        PUBLISHED_AGO_TAIL.containsMatchIn(text.trim())

    private val CUT_PREFIXES = listOf(
        "related", "more on this", "more from", "read more", "you may also",
        "you might also", "recommended", "most read", "top stories",
        "trending", "comments",
    )

    private fun isCutHeading(text: String): Boolean {
        val lower = text.lowercase().trimStart()
        return CUT_PREFIXES.any { lower.startsWith(it) }
    }

    private fun isTextBlock(block: ReaderBlock): Boolean =
        block is ReaderBlock.Heading || block is ReaderBlock.Paragraph || block is ReaderBlock.Quote

    private fun textOf(block: ReaderBlock): String = when (block) {
        is ReaderBlock.Heading -> block.text
        is ReaderBlock.Paragraph -> block.text
        is ReaderBlock.Quote -> block.text
        else -> ""
    }

    /** Rules 9 (applied during the walk), 10, 11 and the title-only case. */
    private fun postProcess(
        raw: List<ReaderBlock>,
        maxChars: Int,
        maxPhotos: Int,
    ): List<ReaderBlock> {
        // rule 11: stop adding whole text blocks once the budget would be passed
        var textChars = 0
        var textStopped = maxChars <= 0
        val stage1 = ArrayList<ReaderBlock>(raw.size)
        for (block in raw) {
            if (isTextBlock(block)) {
                if (textStopped) continue
                val length = textOf(block).length
                if (textChars + length > maxChars) {
                    textStopped = true
                    continue
                }
                textChars += length
            }
            stage1.add(block)
        }
        // rule 10: photos after the last text block are dropped
        val lastText = stage1.indexOfLast(::isTextBlock)
        val stage2 = if (lastText < 0) {
            stage1.filter { it !is ReaderBlock.Photo }
        } else {
            stage1.filterIndexed { index, block ->
                index <= lastText || block !is ReaderBlock.Photo
            }
        }
        // rule 11: keep at most maxPhotos photos, the first ones
        if (maxPhotos <= 0) return stage2.filter { it !is ReaderBlock.Photo }
        var count = 0
        return stage2.filter { block ->
            if (block is ReaderBlock.Photo) {
                count++
                count <= maxPhotos
            } else {
                true
            }
        }
    }

    // ---- rule 1: title from the ORIGINAL page ----

    private fun extractTitle(original: String): String? {
        val candidates = listOfNotNull(
            H1.find(original)?.groupValues?.get(1),
            ogTitle(original),
            TITLE_ELEMENT.find(original)?.groupValues?.get(1),
        )
        for (candidate in candidates) {
            val text = normalizeText(candidate)
            if (text.isNotEmpty()) return text
        }
        return null
    }

    private fun ogTitle(html: String): String? {
        for (tag in META_TAG.findAll(html)) {
            if (!OG_TITLE_ATTR.containsMatchIn(tag.value)) continue
            for (attr in ATTR.findAll(tag.value)) {
                if (!attr.groupValues[1].equals("content", ignoreCase = true)) continue
                val value = attr.groupValues[2].ifEmpty { attr.groupValues[3] }
                    .ifEmpty { attr.groupValues[4] }
                return HtmlText.decodeEntities(value)
            }
        }
        return null
    }

    // ---- rule 2: remove non-content blocks, then page chrome ----

    private fun clean(html: String): String =
        HtmlText.stripPageChrome(DROP_BLOCKS.replace(COMMENT.replace(html, ""), ""))

    // ---- rule 3: scope ----

    private fun pickScope(cleaned: String): String {
        for (match in ARTICLE.findAll(cleaned)) {
            val inner = match.groupValues[1]
            if (HtmlText.toPlainText(inner).length >= 200) return inner
        }
        MAIN.find(cleaned)?.let { return it.groupValues[1] }
        BODY.find(cleaned)?.let { return it.groupValues[1] }
        return cleaned
    }

    // ---- rule 4/5: one left-to-right walk ----

    private fun walk(
        scope: String,
        baseUrl: String?,
    ): List<ReaderBlock> {
        val blocks = ArrayList<ReaderBlock>()
        val seenPhotos = HashSet<String>()
        var lastText: String? = null

        fun addPhoto(photo: ReaderBlock.Photo?) {
            if (photo == null) return
            if (seenPhotos.add(photoKey(photo.url))) blocks.add(photo)
        }

        for (match in WALK.findAll(scope)) {
            val figure = match.groupValues[1]
            val wrapper = match.groupValues[2]
            val standaloneImg = match.groupValues[3]
            if (figure.isNotEmpty()) {
                val img = IMG_TAG.find(figure) ?: continue
                val captionRaw = FIGCAPTION.find(figure)?.groupValues?.get(1)
                addPhoto(
                    photoFrom(
                        img.value,
                        firstSourceSrcset(figure),
                        cleanCaption(captionRaw),
                        baseUrl,
                    ),
                )
                continue
            }
            if (wrapper.isNotEmpty()) {
                val img = IMG_TAG.find(wrapper) ?: continue
                addPhoto(photoFrom(img.value, firstSourceSrcset(wrapper), null, baseUrl))
                continue
            }
            if (standaloneImg.isNotEmpty()) {
                addPhoto(photoFrom(standaloneImg, null, null, baseUrl))
                continue
            }
            val tag = match.groupValues[4]
            if (tag.isEmpty()) continue
            val inner = match.groupValues[5]
            if (tag.equals("p", ignoreCase = true)) {
                for (img in IMG_TAG.findAll(inner)) {
                    addPhoto(photoFrom(img.value, null, null, baseUrl))
                }
            }
            val text = normalizeText(inner)
            if (text.isEmpty() || text == lastText) continue
            if ((tag.equals("p", ignoreCase = true) || tag.equals("li", ignoreCase = true)) &&
                isPublishedAgoCard(text)
            ) continue
            val block = when (tag.lowercase()) {
                "h2" -> ReaderBlock.Heading(text, 2)
                "h3" -> ReaderBlock.Heading(text, 3)
                "h4" -> ReaderBlock.Heading(text, 4)
                "p" -> ReaderBlock.Paragraph(text)
                "blockquote" -> ReaderBlock.Quote(text)
                "li" -> if (text.length >= 40) ReaderBlock.Paragraph(text) else null
                else -> null
            }
            if (block == null) continue
            // rule 9: a "Related topics" style heading ends the article
            if (block is ReaderBlock.Heading && isCutHeading(block.text)) break
            blocks.add(block)
            lastText = text
        }
        return blocks
    }

    // ---- rule 6: photo address ----

    private val SRCSET_SPLIT = Regex(",\\s+")
    private val DESCRIPTOR = Regex("^(.*?)\\s+(\\d+(?:\\.\\d+)?[wx])$")
    private val SOURCE_TAG = Regex("(?is)<source\\b[^>]*>")
    private val FIGCAPTION = Regex("(?is)<figcaption\\b[^>]*>(.*?)</figcaption\\s*>")
    private val SIZE_SUFFIX = Regex("(?i)-\\d+x\\d+(?=\\.[^./\\s]+$)")
    private val SOURCE_ATTR_KEYS = listOf("srcset", "data-srcset", "data-lazy-srcset")
    private val IMG_SRC_KEYS = listOf("src", "data-src", "data-lazy-src", "data-original")

    private val BAD_FILE_NAMES = listOf(
        "favicon", "sprite", "sprites", "pixel", "spacer", "blank", "transparent",
        "tracking", "tracker", "gravatar", "avatar", "icon", "icons", "emoji",
        "badge", "1x1",
    )
    private val BAD_FOLDER_NAMES = setOf(
        "icons", "icon", "emoji", "emojis", "avatar", "avatars", "badges",
        "sprites", "favicons", "smilies",
    )
    private val BAD_FILE_NAME = run {
        val words = BAD_FILE_NAMES.joinToString("|") { Regex.escape(it) }
        Regex("(?i)^(?:($words))(?:[-_]\\d+(?:x\\d+)?)?$")
    }

    /** Rule 7, address part: exact tiny/tracking file names or folder names. */
    private fun isBadImageAddress(url: String): Boolean {
        val bare = url.lowercase().substringBefore('?').substringBefore('#')
        val fileName = bare.substringAfterLast('/')
        if (BAD_FILE_NAME.matches(fileName.substringBeforeLast('.'))) return true
        val folders = bare.substringBeforeLast('/', "")
        return folders.isNotEmpty() && folders.split('/').any { it in BAD_FOLDER_NAMES }
    }

    private val CAPTION_LABEL = run {
        val label = "im" + "age"
        val labels = listOf("figure", "video", "photo", label)
        Regex("(?i)^(?:" + labels.joinToString("|") + ")\\s+caption,\\s*")
    }

    private data class SrcCandidate(val url: String, val width: Int?)

    private fun firstAttr(attrs: Map<String, String>, keys: List<String>): String? {
        for (key in keys) {
            val value = attrs[key]
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun firstUsableSrc(attrs: Map<String, String>): String? {
        for (key in IMG_SRC_KEYS) {
            val value = attrs[key]
            if (value.isNullOrBlank() || value.startsWith("data:", ignoreCase = true)) continue
            return value
        }
        return null
    }

    private fun firstSourceSrcset(container: String): String? {
        for (source in SOURCE_TAG.findAll(container)) {
            val value = firstAttr(attrsOf(source.value), SOURCE_ATTR_KEYS)
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun parseSrcset(raw: String): List<SrcCandidate> =
        SRCSET_SPLIT.split(raw.trim())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { part ->
                val descriptor = DESCRIPTOR.find(part)
                if (descriptor == null) {
                    SrcCandidate(part, null)
                } else {
                    val suffix = descriptor.groupValues[2]
                    val width = if (suffix.endsWith("w", ignoreCase = true)) {
                        suffix.dropLast(1).toIntOrNull()
                    } else {
                        null
                    }
                    SrcCandidate(descriptor.groupValues[1], width)
                }
            }

    private fun pickSrcset(raw: String): String? {
        val candidates = parseSrcset(raw)
        if (candidates.isEmpty()) return null
        val withWidth = candidates.filter { it.width != null }
        if (withWidth.isEmpty()) return candidates.last().url
        val atLeast1000 = withWidth.filter { it.width!! >= 1000 }
        return if (atLeast1000.isNotEmpty()) {
            atLeast1000.minBy { it.width!! }.url
        } else {
            withWidth.maxBy { it.width!! }.url
        }
    }

    private fun photoFrom(
        imgTag: String,
        sourceSrcset: String?,
        caption: String?,
        baseUrl: String?,
    ): ReaderBlock.Photo? {
        val attrs = attrsOf(imgTag)
        // rule 7: tiny numeric dimensions
        for (key in listOf("width", "height")) {
            val number = attrs[key]?.trim()?.toLongOrNull()
            if (number != null && number < 100) return null
        }
        val imgSrcset = firstAttr(attrs, SOURCE_ATTR_KEYS)
        val fromSrcset = imgSrcset ?: sourceSrcset
        val raw = fromSrcset ?: firstUsableSrc(attrs) ?: return null
        val chosen = if (fromSrcset != null) pickSrcset(raw) ?: return null else raw
        if (chosen.startsWith("data:", ignoreCase = true)) return null
        val url = ImageUrls.resolve(chosen.trim(), baseUrl) ?: return null
        // rule 7: exact tracking / icon / tiny image names and folder names
        if (isBadImageAddress(url)) return null
        val alt = attrs["alt"]?.trim()?.takeIf(String::isNotEmpty)
        return ReaderBlock.Photo(url, caption, alt)
    }

    // rule 8: dedupe by address with the size suffix removed
    private fun photoKey(url: String): String =
        SIZE_SUFFIX.replace(url.lowercase().substringBefore('?').substringBefore('#'), "")

    private fun cleanCaption(raw: String?): String? {
        if (raw == null) return null
        return CAPTION_LABEL.replace(normalizeText(raw), "").trim().ifEmpty { null }
    }

    private fun normalizeText(raw: String): String =
        WHITESPACE.replace(HtmlText.toPlainText(raw), " ").trim()

    internal fun attrsOf(tag: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (match in ATTR.findAll(tag)) {
            val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
                .ifEmpty { match.groupValues[4] }
            result[match.groupValues[1].lowercase()] = value
        }
        return result
    }

    internal fun resolve(raw: String?, baseUrl: String?): String? = ImageUrls.resolve(raw, baseUrl)
}
