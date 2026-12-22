package org.aetherfeed.shared.domain.news

import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind

/**
 * Shared (JVM, dependency-free) feed parsing: RSS 2.0, Atom, and JSON Feed 1.1.
 *
 * Ported from `examples/android/.../news/FeedParsers.kt` (Sprint 79, items 2+3).
 * Pure string -> model logic — no Android imports, no third-party JSON/XML libraries.
 *
 * Web parity: `examples/web/src/news/parseFeed.ts` implements the same parsing rules
 * in TypeScript (Kotlin cannot be invoked from TS), so the two must stay behaviorally
 * identical. The parity gate is tracked as a separate Sprint 79 row.
 */

/** Parsed feed payload: the feed itself plus its articles. */
data class FeedDocument(
    val feeds: List<Feed>,
    val articles: List<Article>,
)

enum class NewsParseCode { Unsupported, Malformed, Empty }

class NewsParseError(
    val code: NewsParseCode,
    message: String,
) : Exception(message)

/**
 * Entry point: routes by content type / payload sniffing to the JSON or XML parser.
 *
 * @param text raw feed body
 * @param contentType HTTP Content-Type header (may be blank)
 * @param baseUrl feed URL (fallback for missing channel links)
 * @param nowMs timestamp stamped onto the feed's `updatedAt`
 */
fun parseFeed(
    text: String,
    contentType: String,
    baseUrl: String,
    nowMs: Long,
): FeedDocument {
    val trimmed = text.trimStart()
    if (trimmed.isEmpty()) {
        throw NewsParseError(NewsParseCode.Empty, "empty feed body")
    }
    val type = contentType.lowercase()
    return when {
        type.contains("json") || trimmed.startsWith("{") -> parseJsonFeed(trimmed, baseUrl, nowMs)
        type.contains("xml") || trimmed.startsWith("<") -> parseXmlFeed(trimmed, baseUrl, nowMs)
        else -> throw NewsParseError(NewsParseCode.Malformed, "unrecognized feed payload")
    }
}

// ---------------------------------------------------------------------------
// XML (RSS 2.0 / Atom)
// ---------------------------------------------------------------------------

internal fun parseXmlFeed(text: String, baseUrl: String, nowMs: Long): FeedDocument {
    val lower = text.lowercase()
    return when {
        lower.contains("<feed") -> parseAtomFeed(text, baseUrl, nowMs)
        lower.contains("<rss") -> parseRssFeed(text, baseUrl, nowMs)
        else -> throw NewsParseError(NewsParseCode.Malformed, "unrecognized XML feed")
    }
}

private fun parseRssFeed(xml: String, baseUrl: String, nowMs: Long): FeedDocument {
    val channel = channelBlock.find(xml)?.groupValues?.get(1) ?: xml
    val channelTitle = firstTagText(channel, "title") ?: baseUrl
    val channelLink = firstTagText(channel, "link") ?: baseUrl
    val feed =
        Feed(
            id = channelLink,
            title = channelTitle,
            url = baseUrl.ifBlank { channelLink },
            kind = ModuleKind.News,
            siteUrl = channelLink,
            updatedAt = nowMs,
        )
    val articles =
        itemBlock.findAll(channel).mapNotNull { match ->
            val block = match.groupValues[1]
            val title = firstTagText(block, "title") ?: return@mapNotNull null
            val link = firstTagText(block, "link") ?: ""
            val guid = firstTagText(block, "guid") ?: link.ifBlank { title }
            if (guid.isBlank()) return@mapNotNull null
            val url = link.ifBlank { guid }
            Article(
                id = guid,
                feedId = feed.id,
                title = title,
                url = url,
                publishedAt = null,
                summary = firstTagText(block, "description"),
                localPath = null,
                imageUrl = xmlItemImage(block),
            )
        }.toList()
    if (articles.isEmpty()) {
        throw NewsParseError(NewsParseCode.Empty, "RSS feed had no usable items")
    }
    return FeedDocument(feeds = listOf(feed), articles = articles)
}

private fun parseAtomFeed(xml: String, baseUrl: String, nowMs: Long): FeedDocument {
    val feedTitle = firstTagText(xml, "title") ?: baseUrl
    val feedLink = firstLinkHref(xml) ?: baseUrl
    val feedId = firstTagText(xml, "id") ?: feedLink
    val feed =
        Feed(
            id = feedId,
            title = feedTitle,
            url = baseUrl.ifBlank { feedLink },
            kind = ModuleKind.News,
            siteUrl = feedLink,
            updatedAt = nowMs,
        )
    val articles =
        entryBlock.findAll(xml).mapNotNull { match ->
            val block = match.groupValues[1]
            val id = firstTagText(block, "id") ?: return@mapNotNull null
            val title = firstTagText(block, "title") ?: id
            val url = firstLinkHref(block) ?: id
            Article(
                id = id,
                feedId = feed.id,
                title = title,
                url = url,
                publishedAt = null,
                summary = firstTagText(block, "summary") ?: firstTagText(block, "content"),
                localPath = null,
                imageUrl = xmlItemImage(block),
            )
        }.toList()
    if (articles.isEmpty()) {
        throw NewsParseError(NewsParseCode.Empty, "Atom feed had no usable entries")
    }
    return FeedDocument(feeds = listOf(feed), articles = articles)
}

private val channelBlock =
    Regex(
        """<channel\b[^>]*>(.*?)</channel>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

private val itemBlock =
    Regex("""<item\b[^>]*>(.*?)</item>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

private val entryBlock =
    Regex("""<entry\b[^>]*>(.*?)</entry>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

private fun tagPattern(tag: String) =
    Regex("""<$tag\b[^>]*>(.*?)</$tag>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

internal val xmlAttributePattern = Regex("""(\w+)\s*=\s*"([^"]*)"""")

private fun firstTagText(block: String, tag: String): String? =
    tagPattern(tag).find(block)?.groupValues?.get(1)?.let(::decodeXmlText)?.ifBlank { null }

private fun firstLinkHref(block: String): String? {
    val links = Regex("""<link\b([^>]*)/?>""", RegexOption.IGNORE_CASE).findAll(block)
    var fallback: String? = null
    links.forEach { match ->
        val attrs =
            xmlAttributePattern.findAll(match.groupValues[1])
                .associate { it.groupValues[1] to it.groupValues[2] }
        val href = attrs["href"] ?: return@forEach
        val rel = attrs["rel"]?.lowercase()
        if (rel == null || rel == "alternate") return href
        if (fallback == null) fallback = href
    }
    return fallback ?: firstTagText(block, "link")
}

private fun decodeXmlText(raw: String): String {
    var text = raw.trim()
    val cdata = Regex("""<!\[CDATA\[(.*?)\]\]>""", RegexOption.DOT_MATCHES_ALL)
    text = cdata.replace(text) { it.groupValues[1] }
    text = text.replace(Regex("<[^>]+>"), " ")
    return decodeEntities(text)
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun decodeEntities(text: String): String =
    text
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&#60;", "<")
        .replace("&gt;", ">")
        .replace("&#62;", ">")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")

// JSON Feed 1.1 (dependency-free minimal JSON parser)
// ---------------------------------------------------------------------------

internal fun parseJsonFeed(text: String, baseUrl: String, nowMs: Long): FeedDocument {
    val root =
        try {
            JsonValue.parse(text)
        } catch (e: NewsParseError) {
            throw e
        } catch (_: Exception) {
            throw NewsParseError(NewsParseCode.Malformed, "invalid JSON Feed")
        } as? Map<*, *>
            ?: throw NewsParseError(NewsParseCode.Malformed, "invalid JSON Feed")

    val title = root.str("title") ?: baseUrl
    val home = root.str("home_page_url")
    val feedUrl = root.str("feed_url") ?: baseUrl
    val feed =
        Feed(
            id = feedUrl,
            title = title,
            url = feedUrl,
            kind = ModuleKind.News,
            siteUrl = home,
            updatedAt = nowMs,
        )
    val items = root["items"] as? List<*> ?: throw NewsParseError(NewsParseCode.Empty, "no items")
    val articles =
        buildList {
            for (raw in items) {
                val item = raw as? Map<*, *> ?: continue
                val id = item.str("id") ?: item.str("url") ?: continue
                add(
                    Article(
                        id = id,
                        feedId = feed.id,
                        title = item.str("title") ?: id,
                        url = item.str("url") ?: id,
                        publishedAt = null,
                        summary = item.str("summary"),
                        localPath = null,
                        imageUrl = item.str("image") ?: item.str("banner_image")
                            ?: firstHtmlImage(item.str("content_html")),
                    ),
                )
            }
        }
    if (articles.isEmpty()) {
        throw NewsParseError(NewsParseCode.Empty, "JSON Feed had no usable items")
    }
    return FeedDocument(feeds = listOf(feed), articles = articles)
}

private fun Map<*, *>.str(key: String): String? = (this[key] as? String)?.ifBlank { null }

/** Minimal recursive-descent JSON parser: objects, arrays, strings, numbers, booleans, null. */
internal object JsonValue {
    fun parse(text: String): Any? {
        val p = P(text)
        val value = p.value()
        p.skipWs()
        if (!p.atEnd()) p.failTrailing()
        return value
    }

    class P(val s: String) {
        var i = 0

        fun atEnd(): Boolean = i >= s.length

        fun fail(what: String): Nothing = throw NewsParseError(NewsParseCode.Malformed, "invalid JSON: $what")

        fun failTrailing(): Nothing = fail("trailing content")

        fun skipWs() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(): Any? {
            skipWs()
            if (atEnd()) fail("unexpected end")
            return when (s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> num()
            }
        }

        fun lit(raw: String, v: Any?): Any? {
            if (!s.startsWith(raw, i)) fail("bad literal")
            i += raw.length
            return v
        }

        fun obj(): Map<String, Any?> {
            i += 1 // consume '{'
            val out = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                i += 1
                return out
            }
            while (true) {
                skipWs()
                if (peek() != '"') fail("expected object key")
                val key = str()
                skipWs()
                if (peek() != ':') fail("expected ':'")
                i += 1
                out[key] = value()
                skipWs()
                val c = peek()
                if (c == ',') {
                    i += 1
                } else if (c == '}') {
                    i += 1
                    return out
                } else {
                    fail("expected ',' or '}'")
                }
            }
        }

        fun arr(): List<Any?> {
            i += 1 // consume '['
            val out = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                i += 1
                return out
            }
            while (true) {
                out.add(value())
                skipWs()
                val c = peek()
                if (c == ',') {
                    i += 1
                } else if (c == ']') {
                    i += 1
                    return out
                } else {
                    fail("expected ',' or ']'")
                }
            }
        }

        fun str(): String {
            i += 1 // consume opening quote
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) fail("unterminated string")
                val c = s[i]
                i += 1
                if (c == '"') return sb.toString()
                if (c != '\\') {
                    sb.append(c)
                    continue
                }
                if (atEnd()) fail("unterminated escape")
                val e = s[i]
                i += 1
                when (e) {
                    '"', '\\', '/' -> sb.append(e)
                    'b' -> sb.append('\b')
                    'f' -> sb.append(FORM_FEED)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (i + 4 > s.length) fail("bad \\u escape")
                        val hex = s.substring(i, i + 4)
                        val cp = hex.toIntOrNull(16) ?: fail("bad \\u escape")
                        sb.append(cp.toChar())
                        i += 4
                    }
                    else -> fail("bad escape")
                }
            }
        }

        fun num(): Any {
            val start = i
            if (!atEnd() && s[i] == '-') i += 1
            while (!atEnd()) {
                val c = s[i]
                if (c.isDigit() || c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') i += 1 else break
            }
            val raw = s.substring(start, i)
            val asLong = raw.toLongOrNull()
            if (asLong != null) return asLong
            return raw.toDoubleOrNull() ?: fail("bad number '$raw'")
        }

        fun peek(): Char {
            skipWs()
            if (atEnd()) fail("unexpected end")
            return s[i]
        }

        companion object {
            const val FORM_FEED = '\u000C'
        }
    }
}