package org.aetherfeed.app.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.news.NewsRepository
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind

/**
 * Wires [RemoteBridge.onImport] to the real repositories. Podcast imports go to the library;
 * everything else is subscribed as a news feed. Returns 1 on success, 0 on failure.
 */
internal fun installRemoteImport(
    scope: CoroutineScope,
    libraryRepository: LibraryRepository,
    newsRepository: NewsRepository,
) {
    RemoteBridge.onImport = { url, kind ->
        try {
            scope.launch {
                val now = System.currentTimeMillis()
                if (kind == "podcast") {
                    libraryRepository.upsertFeed(
                        Feed(
                            id = url,
                            title = "Imported podcast",
                            url = url,
                            kind = ModuleKind.Podcast,
                            updatedAt = now,
                        ),
                    )
                } else {
                    newsRepository.subscribe(
                        Feed(
                            id = url,
                            title = "Imported from remote",
                            url = url,
                            kind = ModuleKind.News,
                            updatedAt = now,
                        ),
                    )
                }
            }
            1
        } catch (e: Exception) {
            0
        }
    }
}
