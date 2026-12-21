package org.aetherfeed.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.aetherfeed.desktop.feeds.DesktopFeedImport
import org.aetherfeed.desktop.feeds.podcastShowsOf
import org.aetherfeed.desktop.podcast.DesktopEpisodeLoad
import org.aetherfeed.desktop.remote.BooruView
import org.aetherfeed.desktop.remote.PodcastView
import org.aetherfeed.desktop.remote.RemoteBridge
import org.aetherfeed.desktop.remote.RemoteControlServer
import org.aetherfeed.desktop.remote.buildStateJson
import org.aetherfeed.desktop.remote.toView
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.media.ImageStats

@Composable
internal fun DesktopAppState.RemoteStateWiring() {
    val playerState by player.state.collectAsState()
    DisposableEffect(Unit) {
        RemoteBridge.onImport = { url ->
            val result = DesktopFeedImport.add(url, "", ModuleKind.News)
            val imported = result.feed
            if (imported != null) {
                vaultManager.upsertFeed(imported)
                result.articles.forEach { article -> vaultManager.upsertArticle(article) }
                newsArticles = vaultManager.loadArticles()
                allFeeds = vaultManager.loadFeeds()
                result.itemCount
            } else {
                0
            }
        }
        RemoteBridge.stateSupplier = {
            buildStateJson(
                overlay = overlay.name.lowercase(),
                destination = destination.name.lowercase(),
                unread = unreadIdsFor(newsArticles, readIds).size,
                articles = newsArticles.size,
                feeds = allFeeds.size,
                remoteUrl = RemoteControlServer.instance.displayUrl,
                readerTitle = openArticle?.title,
                readerChars = openArticle?.let { readerBodyText(it).length } ?: 0,
                read = readIds.size,
                readerBlocks = RemoteBridge.readerBlocks,
                readerPhotos = RemoteBridge.readerPhotos,
                images = ImageStats.snapshot(),
                booru = BooruView(
                    posts = booruPosts.size,
                    loading = booruLoading,
                    detail = booruSelected?.remoteId ?: "",
                    saved = booruSaveStatus,
                    failure = booruFailure,
                ),
                player = playerState.toView(),
                podcasts = PodcastView(
                    shows = podcastShowsOf(allFeeds).size,
                    openShow = podcastOpenShow?.title ?: "",
                    status = when {
                        podcastOpenShow == null -> "idle"
                        podcastLoad == null -> "loading"
                        podcastLoad is DesktopEpisodeLoad.Loaded -> "loaded"
                        else -> "failed"
                    },
                    episodes = (podcastLoad as? DesktopEpisodeLoad.Loaded)?.list?.episodes?.size ?: 0,
                ),
                addFeedOpen = showAddFeed,
            )
        }
        onDispose {
            player.close()
            vaultManager.flush()
            RemoteBridge.clear()
            RemoteControlServer.instance.stop()
        }
    }
}
