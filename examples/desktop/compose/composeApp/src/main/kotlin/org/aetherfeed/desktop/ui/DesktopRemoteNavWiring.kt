package org.aetherfeed.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlin.system.exitProcess
import org.aetherfeed.desktop.feeds.podcastShowsOf
import org.aetherfeed.desktop.podcast.DesktopEpisodeLoad
import org.aetherfeed.desktop.remote.RemoteBridge
import org.aetherfeed.desktop.ui.navigation.AppDestination

@Composable
internal fun DesktopAppState.RemoteNavWiring() {
    DisposableEffect(Unit) {
        RemoteBridge.onNav = { target ->
            openArticle = null
            showAddFeed = false
            booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "nav")
            if (target != "booru") booruSelected = null
            when (target) {
                "news" -> { overlay = DesktopOverlay.None; destination = AppDestination.News }
                "podcasts" -> { overlay = DesktopOverlay.None; destination = AppDestination.Podcasts }
                "booru" -> { overlay = DesktopOverlay.None; destination = AppDestination.Booru }
                "settings" -> overlay = DesktopOverlay.Settings
                "about" -> overlay = DesktopOverlay.About
            }
        }
        RemoteBridge.onOpen = { index ->
            if (destination == AppDestination.Podcasts) {
                val show = podcastOpenShow
                if (show == null) {
                    val picked = podcastShowsOf(allFeeds).getOrNull(index)
                    if (picked != null) {
                        podcastOpenShow = picked
                        picked.title
                    } else null
                } else {
                    val loaded = podcastLoad as? DesktopEpisodeLoad.Loaded
                    val episode = loaded?.list?.episodes?.getOrNull(index)
                    if (episode != null) {
                        startEpisode(index)
                        episode.title
                    } else null
                }
            } else if (destination == AppDestination.Booru) {
                val post = booruPosts.getOrNull(index)
                if (post != null) {
                    booruSelected = post
                    booruViewedIds = booruViewedIds + post.id
                    booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "select")
                    "Post ${post.remoteId}"
                } else {
                    null
                }
            } else {
                val article = visibleNews.getOrNull(index) ?: newsArticles.getOrNull(index)
                if (article != null) {
                    vaultManager.markRead(article.id)
                    readIds = vaultManager.loadRead()
                    openArticle = article
                    article.title
                } else {
                    null
                }
            }
        }
        RemoteBridge.onAction = { cmd ->
            when (cmd) {
                "play_pause" -> player.togglePlayPause()
                "next" -> {
                    val current = openArticle
                    if (destination == AppDestination.News && current != null) {
                        val (_, next) = articleNeighbors(visibleNews, current.id)
                        if (next != null) {
                            vaultManager.markRead(next.id)
                            readIds = vaultManager.loadRead()
                            openArticle = next
                        }
                    } else {
                        player.next()
                    }
                }
                "prev" -> {
                    val current = openArticle
                    if (destination == AppDestination.News && current != null) {
                        val (prev, _) = articleNeighbors(visibleNews, current.id)
                        if (prev != null) {
                            vaultManager.markRead(prev.id)
                            readIds = vaultManager.loadRead()
                            openArticle = prev
                        }
                    } else {
                        player.previous()
                    }
                }
                "reload" -> {
                    if (destination == AppDestination.Booru) {
                        booruPosts = emptyList()
                        booruSelected = null
                        booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "reload")
                        booruReloadTick++
                    } else {
                        newsArticles = vaultManager.loadArticles()
                        allFeeds = vaultManager.loadFeeds()
                    }
                }
                "back" -> {
                    if (showAddFeed) showAddFeed = false
                    openArticle = null
                    if (booruSelected != null || booruSaveStatus.isNotEmpty()) {
                        booruSelected = null
                        booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "back")
                    }
                    if (showPodcastRecap) showPodcastRecap = false
                    if (destination == AppDestination.Podcasts && podcastOpenShow != null) {
                        podcastOpenShow = null
                        podcastLoad = null
                    }
                }
                "add_feed" -> {
                    overlay = DesktopOverlay.None
                    showAddFeed = true
                }
                "save" -> { booruSelected?.let { post -> startBooruSave(post) } }
                "quit" -> { player.close(); vaultManager.flush(); exitProcess(0) }
            }
        }
        onDispose {}
    }
}
