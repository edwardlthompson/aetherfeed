package org.aetherfeed.app.ui.podcasts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.aetherfeed.app.R
import org.aetherfeed.app.browse.BrowsePrefs
import org.aetherfeed.app.browse.ContentFilter
import org.aetherfeed.app.browse.ModuleBrowseState
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.app.images.RemoteImage
import androidx.compose.foundation.layout.size
import org.aetherfeed.app.podcasts.EpisodeLoad
import org.aetherfeed.app.podcasts.PodcastEpisodeSource
import org.aetherfeed.app.podcasts.formatDuration
import org.aetherfeed.app.podcasts.formatEpisodeDate
import org.aetherfeed.app.remote.PodcastRemoteView
import org.aetherfeed.app.remote.RemoteBridge
import org.aetherfeed.app.ui.browse.ReaderSplit
import org.aetherfeed.shared.domain.Episode
import org.aetherfeed.shared.domain.JdkNewsHttpClient

@Composable
fun PodcastsScreen(
    shows: List<Feed>,
    starredIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
    episodeSource: PodcastEpisodeSource =
        remember { PodcastEpisodeSource(JdkNewsHttpClient()) },
    onEpisodePicked: (Episode, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val browsePrefs = remember { BrowsePrefs(context) }
    val browse by browsePrefs.moduleState("podcasts").collectAsState(ModuleBrowseState())
    val unreadOnly = browse.unreadOnly
    val nodeId = browse.nodeId
    val sort = browse.sort
    val starredLabel = stringResource(R.string.filter_starred)
    val allLabel = stringResource(R.string.filter_all)
    val tree =
        remember(shows, starredLabel, allLabel, unreadOnly) {
            ContentFilter.feedTree(
                feeds = shows.map { it.url to it.title },
                hideEmpty = unreadOnly,
                allLabel = allLabel,
                starredLabel = starredLabel,
            )
        }
    val visible =
        remember(shows, unreadOnly, nodeId, sort, starredIds) {
            ContentFilter.sortBy(
                ContentFilter.apply(
                    shows,
                    unreadOnly = false,
                    starredOnly = nodeId == "starred",
                    inCategory = { ContentFilter.matchesFolder(nodeId, it.url, it.id) },
                    isUnread = { true },
                    isStarred = { starredIds.contains(it.id) || starredIds.contains(it.url) },
                ),
                sort,
            ) { it.updatedAt }
        }

    var openShow by remember { mutableStateOf<Feed?>(null) }
    var loadState by remember { mutableStateOf<EpisodeLoad?>(null) }
    var lastPicked by remember { mutableStateOf("") }

    fun pick(episode: Episode, title: String) {
        lastPicked = episode.title
        val art = episode.imageUrl
            ?: (loadState as? EpisodeLoad.Loaded)?.list?.imageUrl
        onEpisodePicked(episode.copy(imageUrl = art), title)
    }

    fun closeShow() {
        openShow = null
        loadState = null
    }

    val currentShow = openShow
    val parsedTitle =
        (loadState as? EpisodeLoad.Loaded)?.list?.showTitle?.takeIf { it.isNotBlank() }
    val headerTitle = parsedTitle ?: currentShow?.title.orEmpty()
    val episodes: List<Episode> = (loadState as? EpisodeLoad.Loaded)?.list?.episodes.orEmpty()
    val status =
        when {
            currentShow == null -> "idle"
            loadState == null -> "loading"
            loadState is EpisodeLoad.Loaded -> "loaded"
            else -> "failed"
        }

    // Read the state here, in the composition, so a change to lastPicked (or any
    // other field) triggers recomposition. A SideEffect lambda does not subscribe to
    // state it only reads internally.
    val podcastRemoteView =
        PodcastRemoteView(
            shows = shows.size,
            openShow = headerTitle,
            status = status,
            episodes = episodes.size,
            lastPicked = lastPicked,
        )

    SideEffect {
        RemoteBridge.podcastView = podcastRemoteView
    }

    // The server calls onOpen from its own thread; hop onto this screen's scope
    // before reading or writing Compose state.
    DisposableEffect(visible, episodes, currentShow) {
        RemoteBridge.onOpen = { index ->
            scope.launch {
                if (currentShow == null) {
                    val target = visible.getOrNull(index)
                    if (target != null) {
                        openShow = target
                        loadState = null
                    }
                } else {
                    val target = episodes.getOrNull(index)
                    if (target != null) pick(target, headerTitle)
                }
            }
        }
        onDispose { RemoteBridge.onOpen = null }
    }

    BackHandler(enabled = currentShow != null) { closeShow() }

    val activeShow = currentShow
    LaunchedEffect(activeShow?.id, episodeSource) {
        val show = activeShow ?: return@LaunchedEffect
        loadState = null
        val result =
            withContext(Dispatchers.IO) {
                try {
                    episodeSource.load(show)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    EpisodeLoad.Failed(e.message?.takeIf { it.isNotBlank() } ?: "Could not load this feed")
                }
            }
        // Ignore the result if the user navigated away while the load was running.
        if (openShow?.id == show.id) loadState = result
    }

    if (shows.isEmpty() && activeShow == null) {
        Text(
            text = stringResource(R.string.pane_podcasts_body),
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier.fillMaxSize().testTag("podcasts-empty"),
        )
        return
    }

    ReaderSplit(
        nodes = tree,
        selectedId = nodeId,
        onSelect = { id -> scope.launch { browsePrefs.setNodeId("podcasts", id) } },
        unreadOnly = unreadOnly,
        onUnreadOnly = { value -> scope.launch { browsePrefs.setUnreadOnly("podcasts", value) } },
        unreadLabel = stringResource(R.string.filter_unread),
        sort = sort,
        onSort = { next -> scope.launch { browsePrefs.setSort("podcasts", next) } },
        modifier = modifier.fillMaxSize(),
    ) {
        if (activeShow != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp).testTag("podcast-episodes-header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(headerTitle, style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = { closeShow() },
                    modifier = Modifier.testTag("podcast-episodes-back"),
                ) { Text(stringResource(R.string.nav_back)) }
            }
            when (val state = loadState) {
                null ->
                    Text(
                        "Loading episodes",
                        modifier = Modifier.testTag("podcast-episodes-loading"),
                    )
                is EpisodeLoad.Failed ->
                    Text(
                        state.message,
                        modifier = Modifier.testTag("podcast-episodes-failed"),
                    )
                is EpisodeLoad.Loaded -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().testTag("podcast-episodes-list")) {
                        items(state.list.episodes, key = { it.id }) { episode ->
                            val duration = formatDuration(episode.durationMs)
                            val date = formatEpisodeDate(episode.publishedAt)
                            val subtitle =
                                listOf(duration, date)
                                    .filter { it.isNotEmpty() }
                                    .joinToString(" \u00b7 ")
                            val art = episode.imageUrl ?: state.list.imageUrl
                            ListItem(
                                leadingContent =
                                    if (art != null) {
                                        {
                                            RemoteImage(
                                                url = art,
                                                contentDescription = null,
                                                maxEdge = 256,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .testTag("podcast-art-${episode.id}"),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                headlineContent = { Text(episode.title) },
                                supportingContent =
                                    if (subtitle.isEmpty()) {
                                        null
                                    } else {
                                        { Text(subtitle) }
                                    },
                                modifier =
                                    Modifier
                                        .clickable { pick(episode, headerTitle) }
                                        .testTag("podcast-episode-${episode.id}"),
                            )
                        }
                    }
                }
            }
        } else if (visible.isEmpty()) {
            Text(
                text = stringResource(R.string.filter_empty),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("podcasts-filter-empty"),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().testTag("podcasts-list")) {
                items(visible, key = { it.id }) { show ->
                    ListItem(
                        headlineContent = { Text(show.title) },
                        supportingContent = { Text(show.url) },
                        modifier =
                            Modifier
                                .clickable {
                                    openShow = show
                                    loadState = null
                                }
                                .testTag("podcast-show-${show.id}"),
                    )
                }
            }
        }
    }
}
