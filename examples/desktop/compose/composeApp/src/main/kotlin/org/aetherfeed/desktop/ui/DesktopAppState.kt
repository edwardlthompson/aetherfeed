package org.aetherfeed.desktop.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Year
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.aetherfeed.desktop.audio.DesktopPlayer
import org.aetherfeed.desktop.audio.PlayerEpisode
import org.aetherfeed.desktop.audio.PowerShellAudioEngine
import org.aetherfeed.desktop.booru.DesktopBooruSave
import org.aetherfeed.desktop.booru.DesktopSaveResult
import org.aetherfeed.desktop.podcast.DesktopEpisodeLoad
import org.aetherfeed.desktop.podcast.DesktopListeningLog
import org.aetherfeed.desktop.remote.RemoteControlServer
import org.aetherfeed.desktop.ui.navigation.AppDestination
import org.aetherfeed.desktop.vault.DesktopVaultManager
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ReaderSettings
import org.aetherfeed.shared.domain.browse.SortOrder
import org.aetherfeed.shared.domain.podcast.ListeningRecapCalculator

internal class DesktopAppState(
    val vaultManager: DesktopVaultManager,
    val booruSaveScope: CoroutineScope,
) {
    var destination by mutableStateOf(AppDestination.News)
    var overlay by mutableStateOf(DesktopOverlay.None)
    var showAddFeed by mutableStateOf(false)
    var updateCheckEnabled by mutableStateOf(false)
    var readerSettings by mutableStateOf(ReaderSettings())
    var lanHubUrl by mutableStateOf("")
    var lanPassphrase by mutableStateOf("")
    var lanPoolStatus by mutableStateOf("")
    var newsArticles by mutableStateOf(vaultManager.loadArticles())
    var allFeeds by mutableStateOf(vaultManager.loadFeeds())
    var starredIds by mutableStateOf(vaultManager.loadStars())
    var readIds by mutableStateOf(vaultManager.loadRead())
    var openArticle by mutableStateOf<Article?>(null)
    var updateStatusValue by mutableStateOf("Update check off.")
    var latestReleaseTag by mutableStateOf("")
    var latestReleaseBody by mutableStateOf("")
    var remoteEnabled by mutableStateOf(RemoteControlServer.isEnabledByDefault)

    var booruPosts by mutableStateOf(emptyList<BooruPost>())
    var booruLoading by mutableStateOf(false)
    var booruFailure by mutableStateOf("")
    var booruSelected by mutableStateOf<BooruPost?>(null)
    var booruStarred by mutableStateOf(emptySet<String>())
    var booruViewedIds by mutableStateOf(emptySet<String>())
    var booruSaveStatus by mutableStateOf("")
    var booruReloadTick by mutableIntStateOf(0)
    var newsNodeId by mutableStateOf("")
    var newsUnreadOnly by mutableStateOf(false)
    var newsSort by mutableStateOf(SortOrder.Newest)
    var podcastNodeId by mutableStateOf("")
    var podcastUnreadOnly by mutableStateOf(false)
    var podcastSort by mutableStateOf(SortOrder.Newest)
    var podcastStarredIds by mutableStateOf(emptySet<String>())
    var showPodcastRecap by mutableStateOf(false)
    var listeningEvents by mutableStateOf(DesktopListeningLog.load())
    var booruTag by mutableStateOf("")
    var booruUnreadOnly by mutableStateOf(false)
    var booruSort by mutableStateOf(SortOrder.Newest)
    val snackbarHostState = SnackbarHostState()
    val player = DesktopPlayer(PowerShellAudioEngine(), booruSaveScope)
    var podcastOpenShow by mutableStateOf<Feed?>(null)
    var podcastLoad by mutableStateOf<DesktopEpisodeLoad?>(null)

    val recapYear: Int = Year.now().value
    val visibleNews: List<Article> by derivedStateOf {
        DesktopBrowseLogic.filterNews(newsArticles, allFeeds, newsNodeId, newsUnreadOnly, newsSort, readIds, starredIds)
    }
    val listeningRecap by derivedStateOf {
        ListeningRecapCalculator.build(listeningEvents, year = recapYear)
    }
    val unreadTotal: Int by derivedStateOf { unreadIdsFor(newsArticles, readIds).size }

    fun startBooruSave(post: BooruPost) {
        booruSaveScope.launch {
            booruSaveStatus = "Saving..."
            val result = withContext(Dispatchers.IO) { DesktopBooruSave.save(post) }
            booruSaveStatus = when (result) {
                is DesktopSaveResult.Saved -> "Saved " + result.file.name
                is DesktopSaveResult.Failed -> "Save failed: " + result.reason
            }
        }
    }

    fun startEpisode(index: Int) {
        val loaded = podcastLoad as? DesktopEpisodeLoad.Loaded ?: return
        val showTitle = loaded.list.showTitle?.takeIf { it.isNotBlank() }
            ?: podcastOpenShow?.title.orEmpty()
        player.play(
            loaded.list.episodes.map { PlayerEpisode(it.id, it.title, it.enclosureUrl, showTitle) },
            index,
        )
    }
}
