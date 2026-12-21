package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import org.aetherfeed.desktop.ui.navigation.AppDestination

@Composable
fun AetherFeedBottomBar(
    destination: AppDestination,
    onSelect: (AppDestination) -> Unit,
    playerPlaying: Boolean = false,
    playerPositionMs: Long = 0L,
    playerDurationMs: Long = 1L,
    onPlayPause: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    nowPlaying: (@Composable () -> Unit)? = null,
) {
    val labels =
        mapOf(
            AppDestination.News to "News",
            AppDestination.Podcasts to "Podcasts",
            AppDestination.Booru to "Booru",
        )
    Column {
        // Compact player bar shows above navigation on the Podcasts tab (Sprint 80).
        if (nowPlaying != null) {
            nowPlaying()
            HorizontalDivider()
        } else if (destination == AppDestination.Podcasts) {
            DesktopPodcastPlayerBar(
                playing = playerPlaying,
                positionMs = playerPositionMs,
                durationMs = playerDurationMs,
                onPlayPause = onPlayPause,
                onSeek = onSeek,
            )
            HorizontalDivider()
        }
        NavigationBar {
            AppDestination.entries.forEach { item ->
                NavigationBarItem(
                    selected = destination == item,
                    onClick = { onSelect(item) },
                    icon = { Icon(item.icon, contentDescription = labels.getValue(item)) },
                    label = { Text(labels.getValue(item)) },
                )
            }
        }
    }
}

/**
 * Desktop twin of `shared/ui`'s `PodcastPlayerBar`. [shared/ui](../../../shared/ui) is an Android
 * library module, so the Compose Desktop shell renders its own copy with identical behaviour and
 * semantics until shared/ui moves to KMP (Sprint 82+). Keeps the desktop build dependency-free.
 */
@Composable
fun DesktopPodcastPlayerBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val duration = durationMs.coerceAtLeast(1L)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onPlayPause) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
            )
        }
        Slider(
            value = (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            onValueChange = { onSeek((it * duration).toLong()) },
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AetherFeedTopBar(onOpenSettings: () -> Unit) {
    TopAppBar(
        title = { Text("AetherFeed") },
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings")
            }
        },
    )
}