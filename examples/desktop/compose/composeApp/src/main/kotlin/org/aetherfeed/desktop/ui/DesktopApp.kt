package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.system.exitProcess
import org.aetherfeed.desktop.notify.DesktopNotificationPoster
import org.aetherfeed.desktop.remote.RemoteBridge
import org.aetherfeed.desktop.remote.RemoteControlServer
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.shared.domain.notify.formatNewArticlesNotice
import org.aetherfeed.desktop.ui.navigation.AppDestination
import org.aetherfeed.desktop.ui.theme.ThemeMode
import org.aetherfeed.desktop.unread.totalUnread
import org.aetherfeed.shared.domain.DonationsConfig
import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ReadStatus
import org.aetherfeed.shared.domain.ReaderSettings
import org.aetherfeed.shared.domain.news.FixtureLoader

private fun unreadIdsFor(articles: List<Article>): Set<String> = 
    articles.map { it.id }.toSet()

enum class DesktopOverlay {
    None,
    Settings,
    About,
}

@Composable
fun DesktopApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUnreadTotalChange: (Int) -> Unit,
    lanHub: LanHubHost,
    vaultManager: org.aetherfeed.desktop.vault.DesktopVaultManager,
    version: String,
    notificationPoster: DesktopNotificationPoster = DesktopNotificationPoster(),
) {
    var destination by rememberSaveable { mutableStateOf(AppDestination.News) }
    var overlay by rememberSaveable { mutableStateOf(DesktopOverlay.None) }
    var showAddFeed by rememberSaveable { mutableStateOf(false) }
    var updateCheckEnabled by rememberSaveable { mutableStateOf(false) }
    var readerSettings by rememberSaveable { mutableStateOf(ReaderSettings()) }
    var lanHubUrl by rememberSaveable { mutableStateOf("") }
    var lanPassphrase by rememberSaveable { mutableStateOf("") }
    var lanPoolStatus by rememberSaveable { mutableStateOf("") }
    var stubUnread by rememberSaveable { mutableIntStateOf(0) }
    var newsArticles by remember { mutableStateOf(vaultManager.loadArticles()) }
    var podcastFeeds by remember { mutableStateOf(vaultManager.loadFeeds()) }
    var starredIds by remember { mutableStateOf(vaultManager.loadStars()) }
    var playerPlaying by rememberSaveable { mutableStateOf(false) }
    var playerPositionMs by rememberSaveable { mutableStateOf(0L) }
    val playerDurationMs = 1L
    var updateStatusValue by rememberSaveable { mutableStateOf("Update check off.") }
    var latestReleaseTag by rememberSaveable { mutableStateOf("") }
    var latestReleaseBody by rememberSaveable { mutableStateOf("") }
    var remoteEnabled by rememberSaveable { mutableStateOf(RemoteControlServer.isEnabledByDefault) }

    val unreadDemo = listOf(ReadStatus.Unread, ReadStatus.Read)
    val unreadTotal = totalUnread(unreadDemo) + stubUnread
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

    DisposableEffect(Unit) {
        RemoteBridge.onNav = { target ->
            when (target) {
                "news" -> { overlay = DesktopOverlay.None; destination = AppDestination.News }
                "podcasts" -> { overlay = DesktopOverlay.None; destination = AppDestination.Podcasts }
                "booru" -> { overlay = DesktopOverlay.None; destination = AppDestination.Booru }
                "settings" -> overlay = DesktopOverlay.Settings
                "about" -> overlay = DesktopOverlay.About
            }
        }
        RemoteBridge.onAction = { cmd ->
            when (cmd) {
                "play_pause" -> playerPlaying = !playerPlaying
                "next", "prev" -> Unit
                "reload" -> stubUnread = 0
                "quit" -> exitProcess(0)
            }
        }
        RemoteBridge.onImport = { url ->
            val result = FixtureLoader.parseRealFeed(url, timeoutMs = 15000)
            if (result != null) {
                val newFeed = Feed(
                    id = "real-import-${System.currentTimeMillis()}",
                    title = result.feeds.firstOrNull()?.title ?: "Imported Feed",
                    url = url,
                    kind = result.feeds.firstOrNull()?.kind ?: ModuleKind.News,
                    updatedAt = System.currentTimeMillis()
                )
                vaultManager.upsertFeed(newFeed)
                result.articles.take(5).forEach { art -> vaultManager.upsertArticle(art) }
                newsArticles = vaultManager.loadArticles()
                podcastFeeds = vaultManager.loadFeeds()
                result.articles.size
            } else 0
        }
        RemoteBridge.stateSupplier = {
            "{\"ok\":true,\"overlay\":\"${overlay.name.lowercase()}\",\"destination\":\"${destination.name.lowercase()}\",\"unread\":$unreadTotal,\"articles\":${newsArticles.size},\"feeds\":${podcastFeeds.size},\"remoteUrl\":\"${RemoteControlServer.instance.displayUrl}\"}"
        }
        onDispose { 
            RemoteBridge.clear()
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

    val mainVisible = overlay == DesktopOverlay.None
    Scaffold(
        topBar = { if (mainVisible) AetherFeedTopBar(onOpenSettings = { overlay = DesktopOverlay.Settings }) },
        bottomBar = {
            if (mainVisible) {
                AetherFeedBottomBar(
                    destination = destination, onSelect = { destination = it },
                    playerPlaying = playerPlaying, playerPositionMs = playerPositionMs, playerDurationMs = playerDurationMs,
                    onPlayPause = { playerPlaying = !playerPlaying }, onSeek = { playerPositionMs = it },
                )
            }
        },
        floatingActionButton = {
            if (mainVisible) {
                FloatingActionButton(onClick = { showAddFeed = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add subscription")
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (overlay) {
                DesktopOverlay.None ->
                    when (destination) {
                        AppDestination.News ->
                            DesktopNewsList(
                                articles = newsArticles, starredIds = starredIds,
                                unreadIds = unreadIdsFor(newsArticles),
                                emptyLabel = "News — $unreadTotal unread. Add a feed to get started.",
                                onArticleOpen = { article -> newsArticles = newsArticles.filterNot { it.id == article.id } },
                                onToggleStar = { article ->
                                    vaultManager.toggleStar(article.id)
                                    starredIds = vaultManager.loadStars()
                                },
                            )
                        AppDestination.Podcasts ->
                            DesktopPodcastList(shows = podcastFeeds, emptyLabel = "Podcasts — no shows yet. Add an RSS feed to subscribe.")
                        AppDestination.Booru ->
                            Text("Booru — demo grid (stub).", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxSize().padding(16.dp))
                    }
                DesktopOverlay.Settings ->
                    DesktopSettingsScreen(
                        themeMode = themeMode, updateCheckEnabled = updateCheckEnabled, readerSettings = readerSettings,
                        lanHubUrl = lanHubUrl, lanPassphrase = lanPassphrase, lanPoolStatus = lanPoolStatus, lanHub = lanHub,
                        onThemeModeSelect = onThemeModeChange, onUpdateCheckChange = { updateCheckEnabled = it },
                        onReaderTarget = { readerSettings = readerSettings.copy(target = it) },
                        onReaderScale = { readerSettings = readerSettings.copy(bodyScale = it) },
                        onReaderImages = { readerSettings = readerSettings.copy(imagePolicy = it) },
                        onLanSave = { hub, pass ->
                            lanHubUrl = hub; lanPassphrase = pass; lanHub.configure(pass)
                            lanPoolStatus = "LAN settings saved."
                        },
                        onLanSync = {
                            lanHub.start().fold(
                                onSuccess = { lanPoolStatus = "LAN hub running on port ${lanHub.status().port}." },
                                onFailure = { lanPoolStatus = "LAN hub failed to start." },
                            )
                        },
                        onAboutOpen = { overlay = DesktopOverlay.About },
                        remoteEnabled = remoteEnabled, remoteUrl = RemoteControlServer.instance.displayUrl,
                        onRemoteToggle = { remoteEnabled = it }, onBack = { overlay = DesktopOverlay.None }
                    )
                DesktopOverlay.About ->
                    DesktopAboutScreen(
                        version = version, installedFormat = "Compose Desktop (JVM)", updateStatus = updateStatusValue,
                        donations = DonationsConfig(), onBack = { overlay = DesktopOverlay.None },
                        remoteUrl = RemoteControlServer.instance.displayUrl
                    )
            }
        }
    }
}
