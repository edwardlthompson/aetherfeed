package org.aetherfeed.desktop.booru

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.booru.BooruClient
import org.aetherfeed.shared.domain.booru.BooruFetch
import org.aetherfeed.shared.domain.booru.BooruSearchQuery
import org.aetherfeed.shared.domain.booru.BooruSource
import org.aetherfeed.shared.domain.booru.BooruSources
import org.aetherfeed.shared.domain.booru.saveFileName
import org.aetherfeed.shared.domain.media.ImageFetch
import org.aetherfeed.shared.domain.media.ImageFetcher

data class DesktopBooruLoad(
    val posts: List<BooruPost>,
    val failures: List<String>,
)

object DesktopBooruLoader {
    fun loadAll(
        sources: List<BooruSource> = BooruSources.ALL,
        query: BooruSearchQuery = BooruSearchQuery(emptyList(), 1, 20),
        search: (BooruSource, BooruSearchQuery) -> BooruFetch = { source, q -> BooruClient.search(source, q) },
    ): DesktopBooruLoad {
        val posts = ArrayList<BooruPost>()
        val failures = ArrayList<String>()
        val seen = HashSet<String>()
        for (source in sources) {
            val result = try {
                search(source, query)
            } catch (e: Exception) {
                failures += "${source.id}: error: ${e.javaClass.simpleName}"
                continue
            }
            when (result) {
                is BooruFetch.Failed -> failures += "${source.id}: ${result.reason}"
                is BooruFetch.Ok -> {
                    for (post in result.posts) {
                        if (seen.add(post.id)) posts += post
                    }
                }
            }
        }
        return DesktopBooruLoad(posts, failures)
    }
}

sealed interface DesktopSaveResult {
    data class Saved(val file: File, val bytes: Long) : DesktopSaveResult
    data class Failed(val reason: String) : DesktopSaveResult
}

object DesktopBooruSave {
    fun defaultDir(): File = File(File(System.getProperty("user.home"), "Pictures"), "AetherFeed")

    fun save(
        post: BooruPost,
        dir: File = defaultDir(),
        maxBytes: Int = 50_000_000,
    ): DesktopSaveResult {
        val fetched = try {
            ImageFetcher.fetch(post.fileUrl, null, maxBytes)
        } catch (e: Exception) {
            return DesktopSaveResult.Failed("error: ${e.javaClass.simpleName}")
        }
        if (fetched is ImageFetch.Failed) return DesktopSaveResult.Failed(fetched.reason)
        val bytes = (fetched as ImageFetch.Ok).bytes

        if (!dir.isDirectory && !dir.mkdirs()) return DesktopSaveResult.Failed("cannot create folder")

        val name = saveFileName(post)
        val stem = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.')
        var target = File(dir, name)
        if (target.exists()) {
            var found = false
            for (i in 1..99) {
                val candidate = File(dir, "$stem-$i.$ext")
                if (!candidate.exists()) {
                    target = candidate
                    found = true
                    break
                }
            }
            if (!found) return DesktopSaveResult.Failed("too many copies")
        }

        val part = File(dir, "${target.name}.part")
        try {
            part.writeBytes(bytes)
            val source = part.toPath()
            val destination = target.toPath()
            try {
                Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(source, destination)
            }
            return DesktopSaveResult.Saved(target, bytes.size.toLong())
        } catch (e: Exception) {
            return DesktopSaveResult.Failed("error: ${e.javaClass.simpleName}")
        } finally {
            part.delete()
        }
    }
}
