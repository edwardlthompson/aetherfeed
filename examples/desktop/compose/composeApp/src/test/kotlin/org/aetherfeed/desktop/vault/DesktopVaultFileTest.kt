package org.aetherfeed.desktop.vault

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind

class DesktopVaultFileTest {
    // Accented letter and emoji are written as Unicode escapes so the source stays ASCII.
    private val weird =
        "Tab\tLine\nFeed\rSlash\\N-Accent\u00E9-Caf\u00E9-Emoji\uD83D\uDE00-Quote\""

    private fun <T> withTempDir(block: (Path) -> T): T {
        val dir = Files.createTempDirectory("aetherfeed-vault-file-")
        return try {
            block(dir)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    private fun feed(
        id: String = "f1",
        title: String = "Feed",
        url: String = "https://example.com/feed",
        kind: ModuleKind = ModuleKind.News,
        siteUrl: String? = null,
        updatedAt: Long = 0L,
    ) = Feed(id = id, title = title, url = url, kind = kind, siteUrl = siteUrl, updatedAt = updatedAt)

    private fun article(
        id: String = "a1",
        feedId: String = "f1",
        title: String = "Article",
        url: String = "https://example.com/article",
        publishedAt: Long? = null,
        summary: String? = null,
        localPath: String? = null,
    ) = Article(
        id = id,
        feedId = feedId,
        title = title,
        url = url,
        publishedAt = publishedAt,
        summary = summary,
        localPath = localPath,
    )

    private fun sample() = VaultSnapshot(
        feeds = listOf(
            feed(
                title = weird,
                url = "https://example.com/feed?a=1&b=2",
                kind = ModuleKind.Podcast,
                updatedAt = 123L,
            ),
        ),
        articles = listOf(
            article(
                title = weird,
                publishedAt = 456L,
                summary = weird,
                localPath = "C:\\tmp\\episode.mp3",
            ),
        ),
        stars = setOf("c", "a", "b"),
        read = setOf("r2", "r1"),
    )

    @Test
    fun roundTripKeepsEscapedCharacters() {
        val snapshot = sample()
        assertEquals(snapshot, DesktopVaultFile.decode(DesktopVaultFile.encode(snapshot)))
    }

    @Test
    fun nullFieldsStayNullAndEmptyStringsStayEmpty() {
        val snapshot = VaultSnapshot(
            feeds = listOf(
                feed(id = "f-empty", title = "", url = "", siteUrl = "", updatedAt = 0L),
                feed(id = "f-null", title = "T", url = "U", kind = ModuleKind.Booru, siteUrl = null, updatedAt = 1L),
            ),
            articles = listOf(
                article(id = "a-empty", title = "", url = "", publishedAt = 0L, summary = "", localPath = ""),
                article(id = "a-null", title = "T", url = "U", publishedAt = null, summary = null, localPath = null),
            ),
        )
        val decoded = DesktopVaultFile.decode(DesktopVaultFile.encode(snapshot))
        assertEquals(snapshot, decoded)
        assertEquals("", decoded.feeds[0].siteUrl)
        assertNull(decoded.feeds[1].siteUrl)
        assertEquals(0L, decoded.articles[0].publishedAt)
        assertNull(decoded.articles[1].publishedAt)
        assertEquals("", decoded.articles[0].summary)
        assertNull(decoded.articles[1].summary)
        assertEquals("", decoded.articles[0].localPath)
        assertNull(decoded.articles[1].localPath)
    }

    @Test
    fun emptySnapshotRoundTrips() {
        val snapshot = VaultSnapshot()
        assertEquals(DesktopVaultFile.HEADER + "\n", DesktopVaultFile.encode(snapshot))
        assertEquals(snapshot, DesktopVaultFile.decode(DesktopVaultFile.encode(snapshot)))
    }

    @Test
    fun encodingIsDeterministicAndIdsSorted() {
        val snapshot = sample()
        val first = DesktopVaultFile.encode(snapshot)
        assertEquals(first, DesktopVaultFile.encode(snapshot))
        val lines = first.trimEnd('\n').split('\n')
        assertEquals(listOf("S\ta", "S\tb", "S\tc"), lines.filter { it.startsWith("S\t") })
        assertEquals(listOf("R\tr1", "R\tr2"), lines.filter { it.startsWith("R\t") })
        assertTrue(lines.indexOfFirst { it.startsWith("F\t") } < lines.indexOfFirst { it.startsWith("A\t") })
        assertTrue(lines.indexOfFirst { it.startsWith("A\t") } < lines.indexOfFirst { it.startsWith("S\t") })
    }

    @Test
    fun decodeSkipsBadLinesAndKeepsGoodOnes() {
        val nullToken = "\\N"
        val good = DesktopVaultFile.encode(
            VaultSnapshot(
                feeds = listOf(feed(id = "f1", title = "Good feed")),
                articles = listOf(article(id = "a1", title = "Good article", publishedAt = 20L)),
                stars = setOf("s1"),
                read = setOf("r1"),
            ),
        )
        val bad = listOf(
            listOf("F", "f9", "TooFewFields").joinToString("\t"),
            listOf("X", "bogus").joinToString("\t"),
            listOf("F", "f10", "BadKind", "https://x/f", "Nope", nullToken, "1").joinToString("\t"),
            listOf("A", "a9", "f1", "BadNumber", "https://x/a", "abc", nullToken, nullToken).joinToString("\t"),
            listOf("S", "").joinToString("\t"),
        ).joinToString("\n", postfix = "\n")
        val decoded = DesktopVaultFile.decode(good + bad)
        assertEquals(1, decoded.feeds.size)
        assertEquals("Good feed", decoded.feeds[0].title)
        assertEquals(1, decoded.articles.size)
        assertEquals("Good article", decoded.articles[0].title)
        assertEquals(setOf("s1"), decoded.stars)
        assertEquals(setOf("r1"), decoded.read)
    }

    @Test
    fun textWithoutHeaderDecodesToEmpty() {
        val noHeader = DesktopVaultFile.encode(sample()).removePrefix(DesktopVaultFile.HEADER + "\n")
        assertEquals(VaultSnapshot(), DesktopVaultFile.decode(noHeader))
        assertEquals(VaultSnapshot(), DesktopVaultFile.decode("garbage\n"))
    }

    @Test
    fun crlfLinesDecodeTheSame() {
        val snapshot = sample()
        assertEquals(snapshot, DesktopVaultFile.decode(DesktopVaultFile.encode(snapshot).replace("\n", "\r\n")))
    }

    @Test
    fun loadOfMissingFileIsEmpty() = withTempDir { dir ->
        assertEquals(VaultSnapshot(), DesktopVaultFile.load(dir.resolve("missing.txt").toFile()))
    }

    @Test
    fun saveCreatesParentFoldersAndLeavesNoTempFile() = withTempDir { dir ->
        val file = dir.resolve("nested").resolve("vault.txt").toFile()
        val snapshot = sample()
        assertTrue(DesktopVaultFile.save(file, snapshot))
        assertTrue(file.parentFile.isDirectory)
        assertEquals(snapshot, DesktopVaultFile.load(file))
        assertFalse(File(file.path + ".tmp").exists())
    }

    @Test
    fun saveReturnsFalseWhenParentIsARegularFile() = withTempDir { dir ->
        val blocker = dir.resolve("blocker").toFile()
        Files.write(blocker.toPath(), byteArrayOf(1))
        assertFalse(DesktopVaultFile.save(File(blocker, "vault.txt"), sample()))
    }

    @Test
    fun defaultFilePrefersDataDirThenAppDataThenUserHome() {
        val dataDir = DesktopVaultFile.defaultFile { key ->
            when (key) {
                "AETHERFEED_DATA_DIR" -> "C:\\Data"
                "APPDATA" -> "C:\\Roaming"
                else -> null
            }
        }
        assertEquals(File("C:\\Data", "vault.txt"), dataDir)

        val appData = DesktopVaultFile.defaultFile { key ->
            when (key) {
                "AETHERFEED_DATA_DIR" -> "   "
                "APPDATA" -> "C:\\Roaming"
                else -> null
            }
        }
        assertEquals(File(File("C:\\Roaming", "AetherFeed"), "vault.txt"), appData)

        val home = DesktopVaultFile.defaultFile { null }
        assertEquals(File(File(System.getProperty("user.home"), ".aetherfeed"), "vault.txt"), home)
    }
}
