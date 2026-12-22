package org.aetherfeed.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.aetherfeed.app.R
import org.aetherfeed.app.about.DonationsConfig
import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.domain.Feed
import org.aetherfeed.app.ui.about.AboutScreen
import org.aetherfeed.app.ui.navigation.AppDestination
import org.aetherfeed.app.ui.navigation.ModulePane
import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.app.ui.booru.BooruScreen
import org.aetherfeed.app.news.ArticleTarget
import org.aetherfeed.app.news.ImagePolicy
import org.aetherfeed.app.news.ReaderSettings
import org.aetherfeed.app.ui.news.NewsScreen
import org.aetherfeed.app.podcasts.PlaybackSnapshot
import org.aetherfeed.app.podcasts.nowPlayingLabel
import org.aetherfeed.app.ui.podcasts.PodcastsScreen
import org.aetherfeed.app.ui.settings.SettingsScreen
import org.aetherfeed.app.ui.theme.ThemeMode
import org.aetherfeed.app.sync.LanPoolConfig
import org.aetherfeed.shared.domain.Episode
import org.aetherfeed.shared.ui.podcasts.PodcastPlayerBar
import androidx.compose.foundation.layout.size

@Composable
fun AetherFeedBody(
    destination: AppDestination,
    innerPadding: PaddingValues,
    newsReading: Boolean = false,
    showAbout: Boolean,
    showSettings: Boolean,
    themeMode: ThemeMode,
    updateCheckEnabled: Boolean,
    appVersion: String,
    installedFormat: String,
    updateStatus: String,
    donations: DonationsConfig,
    canApplyUpdate: Boolean,
    unreadTotal: Int,
    newsArticles: List<Article> = emptyList(),
    newsFeeds: List<Feed> = emptyList(),
    newsStarredIds: Set<String> = emptySet(),
    newsUnreadIds: Set<String> = emptySet(),
    onNewsArticleOpen: (Article) -> Unit = {},
    onNewsToggleStar: (Article) -> Unit = {},
    onNewsParkUnread: (Article) -> Unit = {},
    onNewsReadingChange: (Boolean) -> Unit = {},
    podcastShows: List<Feed> = emptyList(),
    booruPosts: List<BooruPost> = emptyList(),
    booruStarredIds: Set<String> = emptySet(),
    onBooruToggleStar: (BooruPost) -> Unit = {},
    onThemeModeSelect: (ThemeMode) -> Unit,
    onUpdateCheckChange: (Boolean) -> Unit,
    onApplyUpdate: () -> Unit,
    onAboutOpen: () -> Unit,
    onAboutClose: () -> Unit,
    onSettingsClose: () -> Unit,
    hermesPoolStatus: String = "",
    lanPoolStatus: String = "",
    lanHubUrl: String = "",
    lanPassphrase: String = "",
    onLanSave: (String, String) -> Unit = { _, _ -> },
    onLanSync: () -> Unit = {},
    onLanDisconnect: () -> Unit = {},
    onPairFromLink: (String) -> Unit = {},
    onScanQr: () -> Unit = {},
    pendingPair: org.aetherfeed.app.sync.LanPoolConfig? = null,
    onPairConfirm: (org.aetherfeed.app.sync.LanPoolConfig) -> Unit = {},
    onPairCancel: () -> Unit = {},
    isOnline: Boolean = true,
    readerSettings: ReaderSettings = ReaderSettings(),
    onReaderTarget: (ArticleTarget) -> Unit = {},
    onReaderScale: (Float) -> Unit = {},
    onReaderImages: (ImagePolicy) -> Unit = {},
    player: PlaybackSnapshot = PlaybackSnapshot(),
    onEpisodePicked: (Episode, String) -> Unit = { _, _ -> },
    onPlayPause: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    onSkip: (Long) -> Unit = {},
    onSpeedChange: (Float) -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showAbout -> AboutScreen(
                version = appVersion,
                installedFormat = installedFormat,
                updateStatus = updateStatus,
                donations = donations,
                canApplyUpdate = canApplyUpdate,
                onApplyUpdate = onApplyUpdate,
                onBack = onAboutClose,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            showSettings -> SettingsScreen(
                themeMode = themeMode,
                updateCheckEnabled = updateCheckEnabled,
                hermesPoolStatus = hermesPoolStatus,
                lanPoolStatus = lanPoolStatus,
                lanHubUrl = lanHubUrl,
                lanPassphrase = lanPassphrase,
                onThemeModeSelect = onThemeModeSelect,
                onUpdateCheckChange = onUpdateCheckChange,
                onLanSave = onLanSave,
                onLanSync = onLanSync,
                onLanDisconnect = onLanDisconnect,
                onPairFromLink = onPairFromLink,
                onScanQr = onScanQr,
                pendingPair = pendingPair,
                onPairConfirm = onPairConfirm,
                onPairCancel = onPairCancel,
                readerSettings = readerSettings,
                onReaderTarget = onReaderTarget,
                onReaderScale = onReaderScale,
                onReaderImages = onReaderImages,
                onAboutOpen = onAboutOpen,
                onBack = onSettingsClose,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            destination == AppDestination.News -> NewsScreen(
                articles = newsArticles,
                feeds = newsFeeds,
                starredIds = newsStarredIds,
                unreadIds = newsUnreadIds,
                onArticleOpen = onNewsArticleOpen,
                onToggleStar = onNewsToggleStar,
                onParkUnread = onNewsParkUnread,
                onReadingChange = onNewsReadingChange,
                readerSettings = readerSettings,
                isOnline = isOnline,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        if (newsReading) {
                            PaddingValues(bottom = innerPadding.calculateBottomPadding())
                        } else {
                            innerPadding
                        },
                    ),
            )
            destination == AppDestination.Podcasts -> Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
                PodcastsScreen(
                    shows = podcastShows,
                    onEpisodePicked = onEpisodePicked,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (player.episodeId.isNotBlank()) {
                    Text(
                        text = nowPlayingLabel(player),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.testTag("player-title"),
                    )
                    if (player.error.isNotBlank()) {
                        Text(
                            text = player.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("player-error"),
                        )
                    }
                    PodcastPlayerBar(
                        playing = player.playing,
                        positionMs = player.positionMs,
                        durationMs = player.durationMs,
                        onPlayPause = onPlayPause,
                        onSeek = onSeek,
                        playPauseContentDescription = stringResource(R.string.play_pause),
                        modifier = Modifier.fillMaxWidth().padding(end = 72.dp),
                        speed = player.speed,
                        onSpeedChange = onSpeedChange,
                        onSkip = onSkip,
                        artwork = if (player.artworkUrl.isNotBlank()) {
                            {
                                org.aetherfeed.app.images.RemoteImage(
                                    url = player.artworkUrl,
                                    contentDescription = null,
                                    maxEdge = 256,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("player-artwork"),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
            destination == AppDestination.Booru -> BooruScreen(
                posts = booruPosts,
                starredIds = booruStarredIds,
                onToggleStar = onBooruToggleStar,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            else -> ModulePane(
                title = stringResource(R.string.nav_booru),
                body = stringResource(R.string.pane_booru_body),
                unread = unreadTotal,
                modifier = Modifier.padding(innerPadding),
            )
        }

    }
}
