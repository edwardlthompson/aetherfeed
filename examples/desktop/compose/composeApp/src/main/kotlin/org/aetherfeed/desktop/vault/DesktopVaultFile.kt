package org.aetherfeed.desktop.vault

import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind

/** Everything the desktop vault keeps between launches, in one immutable value. */
data class VaultSnapshot(
    val feeds: List<Feed> = emptyList(),
    val articles: List<Article> = emptyList(),
    val stars: Set<String> = emptySet(),
    val read: Set<String> = emptySet(),
)

/**
 * UTF-8, one TAB-separated record per line. Fields are escaped so a title can
 * contain tabs, newlines or backslashes; null is the literal \N token.
 */
object DesktopVaultFile {
    const val HEADER = "AETHERFEED-VAULT 1"

    private const val NULL_TOKEN = "\\N"
    private const val TAB = "\t"

    fun encode(snapshot: VaultSnapshot): String = buildString {
        append(HEADER).append('\n')
        snapshot.feeds.forEach {
            append("F\t").append(esc(it.id)).append(TAB).append(esc(it.title)).append(TAB)
                .append(esc(it.url)).append(TAB).append(it.kind.name).append(TAB)
                .append(esc(it.siteUrl)).append(TAB).append(it.updatedAt).append('\n')
        }
        snapshot.articles.forEach {
            append("A\t").append(esc(it.id)).append(TAB).append(esc(it.feedId)).append(TAB)
                .append(esc(it.title)).append(TAB).append(esc(it.url)).append(TAB)
                .append(esc(it.publishedAt)).append(TAB).append(esc(it.summary)).append(TAB)
                .append(esc(it.localPath)).append('\n')
        }
        snapshot.stars.sorted().forEach { append("S\t").append(esc(it)).append('\n') }
        snapshot.read.sorted().forEach { append("R\t").append(esc(it)).append('\n') }
    }

    fun decode(text: String): VaultSnapshot {
        val lines = text.split('\n')
        if (lines.isEmpty() || lines[0].removeSuffix("\r") != HEADER) return VaultSnapshot()
        val feeds = mutableListOf<Feed>()
        val articles = mutableListOf<Article>()
        val stars = mutableSetOf<String>()
        val read = mutableSetOf<String>()
        for (index in 1 until lines.size) {
            val line = lines[index].removeSuffix("\r")
            if (line.isEmpty()) continue
            parseLine(line, feeds, articles, stars, read)
        }
        return VaultSnapshot(feeds, articles, stars, read)
    }

    fun load(file: File): VaultSnapshot = try {
        decode(String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))
    } catch (e: IOException) {
        VaultSnapshot()
    }

    fun save(file: File, snapshot: VaultSnapshot): Boolean {
        val tmp = File(file.path + ".tmp")
        return try {
            file.parentFile?.let { Files.createDirectories(it.toPath()) }
            Files.write(
                tmp.toPath(),
                encode(snapshot).toByteArray(StandardCharsets.UTF_8),
            )
            try {
                Files.move(
                    tmp.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (e: AtomicMoveNotSupportedException) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (e: IOException) {
            false
        } finally {
            runCatching { Files.deleteIfExists(tmp.toPath()) }
        }
    }

    fun defaultFile(env: (String) -> String? = { System.getenv(it) }): File {
        val dataDir = env("AETHERFEED_DATA_DIR")?.takeIf { it.isNotBlank() }
        if (dataDir != null) return File(dataDir, "vault.txt")
        val appData = env("APPDATA")?.takeIf { it.isNotBlank() }
        if (appData != null) return File(File(appData, "AetherFeed"), "vault.txt")
        return File(File(System.getProperty("user.home"), ".aetherfeed"), "vault.txt")
    }

    private fun esc(value: String?): String {
        if (value == null) return NULL_TOKEN
        return buildString {
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '\t' -> append("\\t")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    else -> append(ch)
                }
            }
        }
    }

    private fun esc(value: Long?): String = value?.toString() ?: NULL_TOKEN

    /** null means "bad escape, skip the whole line". */
    private fun unescape(raw: String): String? = buildString {
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch != '\\') {
                append(ch)
                i++
                continue
            }
            if (i + 1 >= raw.length) return null
            when (raw[i + 1]) {
                '\\' -> append('\\')
                't' -> append('\t')
                'n' -> append('\n')
                'r' -> append('\r')
                else -> return null
            }
            i += 2
        }
    }

    /** A nullable field: the \N token is null, an invalid escape is a bad line. */
    private fun nullable(raw: String): Pair<Boolean, String?> =
        if (raw == NULL_TOKEN) true to null else (unescape(raw)?.let { true to it } ?: (false to null))

    private fun splitFields(line: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        line.forEach { ch ->
            if (ch == '\t') {
                parts.add(current.toString())
                current.setLength(0)
            } else {
                current.append(ch)
            }
        }
        parts.add(current.toString())
        return parts
    }

    private fun parseLine(
        line: String,
        feeds: MutableList<Feed>,
        articles: MutableList<Article>,
        stars: MutableSet<String>,
        read: MutableSet<String>,
    ) {
        val p = splitFields(line)
        when (p[0]) {
            "F" -> {
                if (p.size != 7) return
                val id = unescape(p[1]) ?: return
                if (id.isEmpty()) return
                val title = unescape(p[2]) ?: return
                val url = unescape(p[3]) ?: return
                val kind = ModuleKind.entries.find { it.name == p[4] } ?: return
                val (siteOk, siteUrl) = nullable(p[5])
                if (!siteOk) return
                val updatedAt = p[6].toLongOrNull() ?: return
                feeds.add(
                    Feed(
                        id = id,
                        title = title,
                        url = url,
                        kind = kind,
                        siteUrl = siteUrl,
                        updatedAt = updatedAt,
                    )
                )
            }
            "A" -> {
                if (p.size != 8) return
                val id = unescape(p[1]) ?: return
                if (id.isEmpty()) return
                val feedId = unescape(p[2]) ?: return
                val title = unescape(p[3]) ?: return
                val url = unescape(p[4]) ?: return
                val publishedAt = if (p[5] == NULL_TOKEN) null else p[5].toLongOrNull() ?: return
                val (summaryOk, summary) = nullable(p[6])
                if (!summaryOk) return
                val (localOk, localPath) = nullable(p[7])
                if (!localOk) return
                articles.add(
                    Article(
                        id = id,
                        feedId = feedId,
                        title = title,
                        url = url,
                        publishedAt = publishedAt,
                        summary = summary,
                        localPath = localPath,
                    )
                )
            }
            "S" -> {
                if (p.size != 2) return
                val id = unescape(p[1]) ?: return
                if (id.isEmpty()) return
                stars.add(id)
            }
            "R" -> {
                if (p.size != 2) return
                val id = unescape(p[1]) ?: return
                if (id.isEmpty()) return
                read.add(id)
            }
            else -> return
        }
    }
}
