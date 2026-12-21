package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.aetherfeed.desktop.audio.PlayerStatus
import org.aetherfeed.desktop.podcast.DesktopNowPlayingBar
import org.aetherfeed.desktop.podcast.playerStatusText
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.desktop.ui.navigation.AppDestination
import org.aetherfeed.desktop.ui.theme.ThemeMode

@Composable
internal fun DesktopAppState.MainScaffold(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit, lanHub: LanHubHost, version: String) {
    val playerState by player.state.collectAsState()
    val mainVisible = overlay == DesktopOverlay.None
    Scaffold(
        topBar = { if (mainVisible) AetherFeedTopBar(onOpenSettings = { openArticle = null; overlay = DesktopOverlay.Settings }) },
        bottomBar = {
            if (mainVisible) {
                AetherFeedBottomBar(
                    destination = destination,
                    onSelect = {
                        destination = it
                        openArticle = null
                        booruSaveStatus = DesktopBrowseLogic.nextBooruSaveStatus(booruSaveStatus, "nav")
                        if (it != AppDestination.Booru) booruSelected = null
                    },
                    nowPlaying = if (destination == AppDestination.Podcasts || playerState.episode != null) {
                        @Composable {
                            DesktopNowPlayingBar(
                                title = playerState.episode?.title ?: "",
                                statusText = playerStatusText(playerState),
                                playing = playerState.status == PlayerStatus.Playing,
                                positionMs = playerState.positionMs,
                                durationMs = playerState.durationMs,
                                canPrev = playerState.queueIndex > 0 || playerState.positionMs > 3000,
                                canNext = playerState.queueIndex + 1 < playerState.queueSize,
                                onPrev = { player.previous() },
                                onPlayPause = { player.togglePlayPause() },
                                onNext = { player.next() },
                                onSeek = { player.seekTo(it) },
                            )
                        }
                    } else null,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (mainVisible && openArticle == null) {
                FloatingActionButton(onClick = { showAddFeed = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add subscription")
                }
            }
        },
    ) { padding ->
        MainBody(padding = padding, themeMode = themeMode, onThemeModeChange = onThemeModeChange, lanHub = lanHub, version = version)
    }
}
