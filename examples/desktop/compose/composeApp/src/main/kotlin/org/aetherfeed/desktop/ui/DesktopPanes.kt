package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.aetherfeed.desktop.audio.PlayerEpisode
import org.aetherfeed.desktop.feeds.podcastShowsOf
import org.aetherfeed.desktop.podcast.DesktopPodcastsScreen

@Composable
internal fun DesktopAppState.PodcastsPane() {
    val playerState by player.state.collectAsState()
    DesktopPodcastsScreen(
        shows = podcastShowsOf(allFeeds),
        openShow = podcastOpenShow,
        load = podcastLoad,
        playingEpisodeId = playerState.episode?.id ?: "",
        emptyLabel = "Podcasts — no shows yet. Add an RSS feed to subscribe.",
        onOpenShow = { podcastOpenShow = it },
        onCloseShow = { podcastOpenShow = null; podcastLoad = null },
        onPlayEpisode = { index -> startEpisode(index) },
        selectedNodeId = podcastNodeId,
        onSelectNode = { podcastNodeId = it },
        unreadOnly = podcastUnreadOnly,
        onUnreadOnly = { podcastUnreadOnly = it },
        sort = podcastSort,
        onSort = { podcastSort = it },
        starredShowIds = podcastStarredIds,
        onToggleStarShow = { show ->
            podcastStarredIds = if (show.id in podcastStarredIds) {
                podcastStarredIds - show.id
            } else {
                podcastStarredIds + show.id
            }
        },
        showRecap = showPodcastRecap,
        onToggleRecap = { showPodcastRecap = it },
        recap = listeningRecap,
        onReplayRecapEpisode = { ep ->
            showPodcastRecap = false
            player.play(
                listOf(PlayerEpisode(ep.episodeId, ep.episodeTitle, ep.enclosureUrl, ep.showTitle)),
                0,
            )
        },
    )
}

@Composable
internal fun DesktopAppState.BooruPane() {
    DesktopBooruScreen(
        posts = booruPosts,
        loading = booruLoading,
        failure = booruFailure,
        starredIds = booruStarred,
        selected = booruSelected,
        saveStatus = booruSaveStatus,
        onSelect = { post ->
            booruSelected = post
            if (post != null) booruViewedIds = booruViewedIds + post.id
            booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "select")
        },
        onToggleStar = { post ->
            booruStarred = if (post.id in booruStarred) {
                booruStarred - post.id
            } else {
                booruStarred + post.id
            }
        },
        onSave = { post -> startBooruSave(post) },
        onOpenOriginal = { post ->
            val link = post.fileUrl
            if ((link.startsWith("http://") || link.startsWith("https://")) &&
                java.awt.Desktop.isDesktopSupported()
            ) {
                runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI(link)) }
            }
        },
        selectedTag = booruTag,
        onSelectTag = { booruTag = it },
        unreadOnly = booruUnreadOnly,
        onUnreadOnly = { booruUnreadOnly = it },
        sort = booruSort,
        onSort = { booruSort = it },
        viewedIds = booruViewedIds,
        modifier = Modifier.fillMaxSize(),
    )
}
