package org.aetherfeed.shared.domain.news

/** Preview-image discovery for feed items (dependency-free, regex based). */

private val OPTS = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
private val MEDIA_THUMB = Regex("""<media:thumbnail\b([^>]*)/?>""", OPTS)
private val MEDIA_CONTENT = Regex("""<media:content\b([^>]*)/?>""", OPTS)
private val ENCLOSURE = Regex("""<enclosure\b([^>]*)/?>""", OPTS)
private val LINK_TAG = Regex("""<link\b([^>]*)/?>""", OPTS)
private val ITUNES_IMG = Regex("""<itunes:image\b([^>]*)/?>""", OPTS)
private val IMG_SRC = Regex("""<img\b[^>]*?\bsrc\s*=\s*["']([^"']+)["']""", OPTS)
private val ATTRS = Regex("""([A-Za-z_:][\w:.-]*)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
private val IMAGE_PATH = Regex("""\.(jpe?g|png|gif|webp|avif)(\?.*)?$""", RegexOption.IGNORE_CASE)

private fun attrs(raw: String): Map<String, String> =
    ATTRS.findAll(raw).associate {
        it.groupValues[1].lowercase() to (it.groups[2]?.value ?: it.groups[3]?.value ?: "")
    }

private fun httpOrNull(raw: String?): String? {
    val url = raw?.trim()?.replace("&amp;", "&")?.takeIf { it.isNotEmpty() } ?: return null
    return url.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
}

private fun isImage(a: Map<String, String>, url: String): Boolean {
    val type = a["type"]?.lowercase().orEmpty()
    val medium = a["medium"]?.lowercase().orEmpty()
    return type.startsWith("image/") || medium == "image" || IMAGE_PATH.containsMatchIn(url)
}

/** First <img src> inside HTML, also when the HTML is entity-escaped or in CDATA. */
fun firstHtmlImage(html: String?): String? {
    if (html.isNullOrBlank()) return null
    val plain = html.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
    return IMG_SRC.find(plain)?.groupValues?.get(1)?.let(::httpOrNull)
}

/** Best preview image for an RSS `<item>` or Atom `<entry>` block. */
internal fun xmlItemImage(block: String): String? {
    MEDIA_THUMB.findAll(block).forEach { m ->
        httpOrNull(attrs(m.groupValues[1])["url"])?.let { return it }
    }
    MEDIA_CONTENT.findAll(block).forEach { m ->
        val a = attrs(m.groupValues[1])
        val url = httpOrNull(a["url"]) ?: return@forEach
        if (isImage(a, url)) return url
    }
    (ENCLOSURE.findAll(block) + LINK_TAG.findAll(block)).forEach { m ->
        val a = attrs(m.groupValues[1])
        val url = httpOrNull(a["url"] ?: a["href"]) ?: return@forEach
        val rel = a["rel"]?.lowercase()
        if ((rel == null || rel == "enclosure") && a["type"]?.startsWith("image/", true) == true) return url
    }
    ITUNES_IMG.find(block)?.let { httpOrNull(attrs(it.groupValues[1])["href"])?.let { u -> return u } }
    return firstHtmlImage(block)
}
