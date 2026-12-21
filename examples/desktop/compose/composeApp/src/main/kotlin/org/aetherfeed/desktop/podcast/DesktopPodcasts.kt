package org.aetherfeed.desktop.podcast

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.aetherfeed.desktop.ui.DesktopBrowseBar
import org.aetherfeed.desktop.ui.DesktopBrowseLogic
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.browse.ContentFilter
import org.aetherfeed.shared.domain.browse.SortOrder
import org.aetherfeed.shared.domain.podcast.EpisodeRecap
import org.aetherfeed.shared.domain.podcast.ListeningRecap

@Composable
fun DesktopPodcastsScreen(
    shows: List<Feed>,
    openShow: Feed?,
    load: DesktopEpisodeLoad?,
    playingEpisodeId: String,
    emptyLabel: String,
    onOpenShow: (Feed) -> Unit,
    onCloseShow: () -> Unit,
    onPlayEpisode: (Int) -> Unit,
    selectedNodeId: String = "",
    onSelectNode: (String) -> Unit = {},
    unreadOnly: Boolean = false,
    onUnreadOnly: (Boolean) -> Unit = {},
    sort: SortOrder = SortOrder.Newest,
    onSort: (SortOrder) -> Unit = {},
    starredShowIds: Set<String> = emptySet(),
    onToggleStarShow: (Feed) -> Unit = {},
    showRecap: Boolean = false,
    onToggleRecap: (Boolean) -> Unit = {},
    recap: ListeningRecap? = null,
    onReplayRecapEpisode: (EpisodeRecap) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (showRecap && recap != null) {
        DesktopListeningRecapPanel(
            recap = recap,
            onClose = { onToggleRecap(false) },
            onReplayEpisode = onReplayRecapEpisode,
            modifier = modifier,
        )
        return
    }
    if (openShow == null) {
        val treeNodes = DesktopBrowseLogic.podcastTree(shows, starredShowIds, unreadOnly)
        val visibleShows =
            DesktopBrowseLogic.filterPodcastShows(
                shows = shows,
                nodeId = selectedNodeId,
                unreadOnly = unreadOnly,
                sort = sort,
                starredShowIds = starredShowIds,
            )
        DesktopBrowseBar(
            nodes = treeNodes,
            selectedId = selectedNodeId,
            onSelect = onSelectNode,
            unreadOnly = unreadOnly,
            onUnreadOnly = onUnreadOnly,
            sort = sort,
            onSort = onSort,
            unreadLabel = "Unplayed only",
            extraActions =
                if (recap != null) {
                    {
                        FilterChip(
                            selected = showRecap,
                            onClick = { onToggleRecap(!showRecap) },
                            label = { Text("Playback ${recap.year}") },
                        )
                    }
                } else {
                    null
                },
            modifier = modifier.fillMaxSize(),
        ) {
            if (visibleShows.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(visibleShows, key = { it.id }) { show ->
                        val starred = show.id in starredShowIds
                        ListItem(
                            headlineContent = { Text(show.title) },
                            supportingContent = { Text(show.url) },
                            trailingContent = {
                                IconButton(onClick = { onToggleStarShow(show) }) {
                                    Icon(
                                        imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                                        contentDescription = if (starred) "Remove star" else "Add star",
                                        tint =
                                            if (starred) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            },
                            modifier = Modifier.clickable { onOpenShow(show) },
                        )
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onCloseShow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    Text("Back")
                }
                val titleText =
                    if (load is DesktopEpisodeLoad.Loaded) {
                        val st = load.list.showTitle
                        if (st != null && st.isNotBlank()) st else openShow.title
                    } else {
                        openShow.title
                    }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.W500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            when (load) {
                null -> {
                    Text(
                        text = "Loading episodes...",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                is DesktopEpisodeLoad.Failed -> {
                    Text(
                        text = load.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                is DesktopEpisodeLoad.Loaded -> {
                    val ordered = ContentFilter.sortBy(load.list.episodes, sort) { it.publishedAt ?: 0L }
                    LazyColumn {
                        items(ordered, key = { it.id }) { episode ->
                            val supportingText =
                                buildString {
                                    val duration = formatDuration(episode.durationMs)
                                    val date = formatEpisodeDate(episode.publishedAt)
                                    if (duration.isNotBlank()) append(duration)
                                    if (duration.isNotBlank() && date.isNotBlank()) append(" · ")
                                    if (date.isNotBlank()) append(date)
                                }
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = episode.title,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    if (supportingText.isNotBlank()) {
                                        Text(supportingText)
                                    }
                                },
                                leadingContent = {
                                    if (episode.id == playingEpisodeId) {
                                        Text(
                                            text = "▶",
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                    }
                                },
                                modifier = Modifier.clickable { onPlayEpisode(load.list.episodes.indexOf(episode)) },
                            )
                        }
                    }
                }
            }
        }
    }
}
