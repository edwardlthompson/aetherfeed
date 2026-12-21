package org.aetherfeed.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.aetherfeed.desktop.audio.AudioDownloader
import org.aetherfeed.desktop.audio.PlayerStatus
import org.aetherfeed.desktop.booru.DesktopBooruLoader
import org.aetherfeed.desktop.podcast.DesktopEpisodeSource
import org.aetherfeed.desktop.podcast.DesktopListeningLog
import org.aetherfeed.desktop.remote.RemoteControlServer
import org.aetherfeed.desktop.ui.navigation.AppDestination
import org.aetherfeed.shared.domain.podcast.ListeningEvent

@Composable
internal fun DesktopAppState.AppEffects(version: String, onUnreadTotalChange: (Int) -> Unit) {
    val playerState by player.state.collectAsState()
    LaunchedEffect(playerState.episode?.id, playerState.status) {
        val ep = playerState.episode ?: return@LaunchedEffect
        if (playerState.status == PlayerStatus.Ended || playerState.status == PlayerStatus.Paused) {
            val played = playerState.positionMs.coerceAtLeast(0L)
            if (played > 0L) {
                val event = ListeningEvent(
                    episodeId = ep.id,
                    showTitle = ep.showTitle,
                    episodeTitle = ep.title,
                    enclosureUrl = ep.url,
                    listenedMs = played,
                    finishedAtMs = System.currentTimeMillis(),
                )
                withContext(Dispatchers.IO) { DesktopListeningLog.append(event) }
                listeningEvents = listeningEvents + event
            }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { AudioDownloader.prune() }
    }
    LaunchedEffect(podcastOpenShow?.id) {
        val show = podcastOpenShow ?: return@LaunchedEffect
        podcastLoad = null
        val result = withContext(Dispatchers.IO) { DesktopEpisodeSource.load(show) }
        if (podcastOpenShow?.id == show.id) podcastLoad = result
    }

    LaunchedEffect(destination, booruReloadTick) {
        if (destination == AppDestination.Booru && booruPosts.isEmpty()) {
            try {
                booruLoading = true
                val load = withContext(Dispatchers.IO) { DesktopBooruLoader.loadAll() }
                booruPosts = load.posts
                booruFailure = load.failures.joinToString("; ")
            } finally {
                booruLoading = false
            }
        }
    }

    LaunchedEffect(unreadTotal) {
        onUnreadTotalChange(unreadTotal)
    }

    LaunchedEffect(remoteEnabled) {
        if (remoteEnabled) {
            RemoteControlServer.instance.start()
        } else {
            RemoteControlServer.instance.stop()
        }
    }

    LaunchedEffect(updateCheckEnabled) {
        if (updateCheckEnabled) {
            val release = DesktopUpdateCheck.fetchLatest()
            latestReleaseTag = release?.tag.orEmpty()
            latestReleaseBody = release?.body.orEmpty()
            updateStatusValue = DesktopUpdateCheck.statusFor(version, true, release)
        } else {
            updateStatusValue = DesktopUpdateCheck.statusFor(version, false, null)
        }
    }

    LaunchedEffect(Unit) { seedFirstSync() }
    LaunchedEffect(Unit) {
        delay(2000L) // Wait 2s after first-sync before starting periodic refresh
        refreshNewsForever()
    }
}
