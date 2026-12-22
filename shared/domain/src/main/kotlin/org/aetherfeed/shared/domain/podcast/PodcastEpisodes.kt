package org.aetherfeed.shared.domain.podcast

import org.aetherfeed.shared.domain.Episode
import org.aetherfeed.shared.domain.news.HtmlText
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Shared (JVM, dependency-free) podcast episode parsing.
 *
 * Regex based, in the style of [org.aetherfeed.shared.domain.news.FeedParsers]: no XML
 * library, no new dependency. Reads RSS 2.0 enclosures (plus media:content fallbacks)
 * into [Episode] models for both the Android and Desktop programs to consume.
 *
 * Web parity note: the TypeScript copy of the news parsing rules must stay in step
 * with any change to the RSS handling here; this parser is intentionally fresh and
 * does not modify parseFeed / FeedParsers.kt behaviour.
 */

data class PodcastEpisodeList(
    val showTitle: String?,
    val author: String?,
    val episodes: List<Episode>,
    val imageUrl: String? = null,
)

private val OPTIONS = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)

private val CHANNEL_BLOCK = Regex("""<channel\b[^>]*>(.*?)</channel>""", OPTIONS)
private val ITEM_BLOCK = Regex("""<item\b[^>]*>(.*?)</item>""", OPTIONS)
private val IMAGE_BLOCK = Regex("""<image\b[^>]*>.*?</image\s*>""", OPTIONS)
private val ITUNES_IMAGE_TAG = Regex("""<itunes:image\b[^>]*>""", RegexOption.IGNORE_CASE)
private val ENCLOSURE_TAG = Regex("""<enclosure\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
private val MEDIA_CONTENT_TAG = Regex("""<media:content\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
private val ATTR = Regex("""([A-Za-z_:][\w:.-]*)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
private val CDATA = Regex("""<!\[CDATA\[(.*?)\]\]>""", RegexOption.DOT_MATCHES_ALL)
private val DURATION_PART = Regex("""\d+(?:\.\d+)?""")

private fun tagPattern(tag: String) = Regex("<$tag\\b[^>]*>(.*?)</$tag>", OPTIONS)

private val TITLE_PATTERN = tagPattern("title")
private val ITUNES_TITLE_PATTERN = tagPattern("itunes:title")
private val AUTHOR_PATTERN = tagPattern("itunes:author")
private val GUID_PATTERN = tagPattern("guid")
private val DURATION_PATTERN = tagPattern("itunes:duration")
private val PUBDATE_PATTERN = tagPattern("pubDate")

private val AUDIO_EXTENSIONS = listOf(".mp3", ".m4a", ".aac", ".ogg", ".oga", ".opus", ".wav")

/**
 * Parse a podcast RSS feed into [Episode] models.
 *
 * @param xml raw RSS body
 * @param showId identifier of the owning show, used as the Episode id prefix
 * @param maxEpisodes maximum number of episodes to return (0 or less returns none)
 */
fun parsePodcastEpisodes(
    xml: String,
    showId: String,
    maxEpisodes: Int = 50,
): PodcastEpisodeList {
    val channel = CHANNEL_BLOCK.find(xml)?.groupValues?.get(1) ?: xml
    val meta = stripArtworkAndItems(channel)
    val showTitle = textOf(meta, TITLE_PATTERN)
    val author = textOf(meta, AUTHOR_PATTERN)
    val showImage = showArtworkUrl(channel)
    if (maxEpisodes <= 0) {
        return PodcastEpisodeList(showTitle, author, emptyList(), showImage)
    }

    val dated = mutableListOf<Pair<Episode, Long>>()
    val undated = mutableListOf<Episode>()

    ITEM_BLOCK.findAll(channel).forEach { match ->
        val block = match.groupValues[1]
        val url = firstUsableAudioUrl(block) ?: return@forEach
        val title = textOf(block, TITLE_PATTERN)
            ?: textOf(block, ITUNES_TITLE_PATTERN)
            ?: return@forEach
        val guid = textOf(block, GUID_PATTERN)
        val durationMs = parseItunesDuration(textOf(block, DURATION_PATTERN))
        val publishedAt = parseRfc822Millis(textOf(block, PUBDATE_PATTERN))
        val episode = Episode(
            id = "$showId#${guid ?: url}",
            showId = showId,
            title = title,
            enclosureUrl = url,
            durationMs = durationMs,
            publishedAt = publishedAt,
            localPath = null,
            imageUrl = episodeArtworkUrl(block),
        )
        if (publishedAt != null) {
            dated += episode to publishedAt
        } else {
            undated += episode
        }
    }

    // sortedByDescending is stable, so equally-dated items keep feed order.
    val ordered = dated.sortedByDescending { it.second }.map { it.first } + undated
    return PodcastEpisodeList(showTitle, author, ordered.take(maxEpisodes), showImage)
}

private val ITUNES_IMAGE_HREF = Regex("""<itunes:image\b[^>]*?\bhref\s*=\s*["']([^"']+)["']""", OPTIONS)
private val IMAGE_URL_TAG = Regex("""<url\b[^>]*>(.*?)</url>""", OPTIONS)

private fun httpOnly(raw: String?): String? {
    val url = raw?.let { HtmlText.decodeEntities(unwrapCdata(it)).trim() }.orEmpty()
    return url.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
}

/** Show artwork: channel-level itunes:image href, else <image><url>. */
private fun showArtworkUrl(channel: String): String? {
    val head = ITEM_BLOCK.replace(channel, "")
    ITUNES_IMAGE_HREF.find(head)?.let { httpOnly(it.groupValues[1])?.let { u -> return u } }
    val image = IMAGE_BLOCK.find(head)?.value ?: return null
    return httpOnly(IMAGE_URL_TAG.find(image)?.groupValues?.get(1))
}

/** Per-episode artwork (itunes:image on the item), null when absent. */
private fun episodeArtworkUrl(block: String): String? =
    ITUNES_IMAGE_HREF.find(block)?.let { httpOnly(it.groupValues[1]) }

/** True when at least one item carries a usable audio enclosure (or media:content). */
fun looksLikePodcast(xml: String): Boolean {
    val channel = CHANNEL_BLOCK.find(xml)?.groupValues?.get(1) ?: xml
    return ITEM_BLOCK.findAll(channel).any { firstUsableAudioUrl(it.groupValues[1]) != null }
}

/**
 * itunes:duration to milliseconds: "280" (seconds), "35:01" (mm:ss),
 * "01:04:46" (hh:mm:ss), decimal seconds accepted. Invalid, empty, negative or
 * zero yields null, never 0.
 */
fun parseItunesDuration(raw: String?): Long? {
    val text = unwrapCdata(raw).trim().takeIf { it.isNotEmpty() } ?: return null
    val parts = text.split(':')
    if (parts.isEmpty() || parts.size > 3) return null
    if (parts.any { !DURATION_PART.matches(it) }) return null
    val numbers = parts.map { it.toDoubleOrNull() ?: return null }
    if (numbers.size >= 2 && numbers.last() >= 60.0) return null
    if (numbers.size == 3 && numbers[1] >= 60.0) return null
    val seconds = when (numbers.size) {
        1 -> numbers[0]
        2 -> numbers[0] * 60.0 + numbers[1]
        else -> numbers[0] * 3600.0 + numbers[1] * 60.0 + numbers[2]
    }
    if (seconds <= 0.0 || !seconds.isFinite()) return null
    val millis = seconds * 1000.0
    if (!millis.isFinite() || millis > Long.MAX_VALUE.toDouble()) return null
    return millis.toLong()
}

/** RFC 822 / 1123 pubDate to epoch milliseconds using java.time only. */
fun parseRfc822Millis(raw: String?): Long? {
    val text = unwrapCdata(raw).trim().takeIf { it.isNotEmpty() } ?: return null
    val match = RFC822.find(text) ?: return null
    val day = match.groupValues[1].toIntOrNull() ?: return null
    val month = MONTHS[match.groupValues[2].lowercase()] ?: return null
    val yearRaw = match.groupValues[3].toIntOrNull() ?: return null
    val year = when {
        yearRaw >= 100 -> yearRaw
        yearRaw >= 50 -> 1900 + yearRaw
        else -> 2000 + yearRaw
    }
    val hour = match.groupValues[4].toIntOrNull() ?: return null
    val minute = match.groupValues[5].toIntOrNull() ?: return null
    val second = match.groupValues[6].toIntOrNull() ?: 0
    val zone = offsetOf(match.groupValues[7]) ?: return null
    return runCatching {
        LocalDateTime.of(year, month, day, hour, minute, second)
            .toInstant(zone)
            .toEpochMilli()
    }.getOrNull()
}

private val RFC822 = Regex(
    """^(?:(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun),\s*)?(\d{1,2})\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\s+(\d{2,4})\s+(\d{1,2}):(\d{2})(?::(\d{2}))?\s+([+-]\d{4}|GMT|UT|UTC|EST|EDT|CST|CDT|MST|MDT|PST|PDT)$""",
    RegexOption.IGNORE_CASE,
)

private val MONTHS = mapOf(
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
    "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
)

private val NAMED_OFFSETS = mapOf(
    "gmt" to 0, "ut" to 0, "utc" to 0,
    "est" to -5, "edt" to -4, "cst" to -6, "cdt" to -5,
    "mst" to -7, "mdt" to -6, "pst" to -8, "pdt" to -7,
)

private fun offsetOf(token: String): ZoneOffset? {
    if (token.length == 5 && (token[0] == '+' || token[0] == '-')) {
        val hours = token.substring(1, 3).toIntOrNull() ?: return null
        val minutes = token.substring(3, 5).toIntOrNull() ?: return null
        val sign = if (token[0] == '-') -1 else 1
        return runCatching { ZoneOffset.ofHoursMinutes(sign * hours, minutes) }.getOrNull()
    }
    val hours = NAMED_OFFSETS[token.lowercase()] ?: return null
    return ZoneOffset.ofHours(hours)
}

private fun stripArtworkAndItems(channel: String): String {
    val noImage = ITUNES_IMAGE_TAG.replace(IMAGE_BLOCK.replace(channel, ""), "")
    return ITEM_BLOCK.replace(noImage, "")
}

private fun unwrapCdata(raw: String?): String {
    if (raw.isNullOrEmpty()) return ""
    return CDATA.replace(raw.trim()) { it.groupValues[1] }
}

/** CDATA unwrap + single-pass entity decode + trim, null/blank -> null. */
private fun textOf(block: String, pattern: Regex): String? {
    val raw = pattern.find(block)?.groupValues?.get(1) ?: return null
    return HtmlText.decodeEntities(unwrapCdata(raw)).trim().ifBlank { null }
}

private fun attrsOf(tagAttributes: String): Map<String, String> {
    val result = LinkedHashMap<String, String>()
    ATTR.findAll(tagAttributes).forEach { match ->
        val key = match.groupValues[1].lowercase()
        val value = match.groups[2]?.value ?: match.groups[3]?.value ?: ""
        result[key] = value
    }
    return result
}

/** Accept only http/https addresses whose type or path looks like audio. */
private fun usableAudioUrl(tagAttributes: String): String? {
    val attrs = attrsOf(tagAttributes)
    val rawUrl = attrs["url"]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val url = HtmlText.decodeEntities(rawUrl)
    if (!url.startsWith("http://", ignoreCase = true) &&
        !url.startsWith("https://", ignoreCase = true)
    ) {
        return null
    }
    val type = attrs["type"]?.trim()?.lowercase().orEmpty()
    if (type.startsWith("audio/")) return url
    val path = url.substringBefore('#').substringBefore('?').lowercase()
    return if (AUDIO_EXTENSIONS.any { path.endsWith(it) }) url else null
}

private fun firstUsableAudioUrl(block: String): String? {
    ENCLOSURE_TAG.findAll(block).forEach { match ->
        usableAudioUrl(match.groupValues[1])?.let { return it }
    }
    MEDIA_CONTENT_TAG.findAll(block).forEach { match ->
        usableAudioUrl(match.groupValues[1])?.let { return it }
    }
    return null
}
