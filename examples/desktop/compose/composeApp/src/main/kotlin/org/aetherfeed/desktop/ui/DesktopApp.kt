package org.aetherfeed.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import org.aetherfeed.desktop.notify.DesktopNotificationPoster
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.desktop.ui.theme.ThemeMode
import org.aetherfeed.desktop.vault.DesktopVaultManager
import org.aetherfeed.shared.domain.Article

internal fun unreadIdsFor(articles: List<Article>, readIds: Set<String>): Set<String> =
    articles.map { it.id }.filterNot { it in readIds }.toSet()

enum class DesktopOverlay {
    None,
    Settings,
    About,
}

/**
 * Desktop shell. State lives in [DesktopAppState]; effects, remote wiring, the scaffold,
 * and each destination pane are separate composables in this package.
 */
@Composable
fun DesktopApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUnreadTotalChange: (Int) -> Unit,
    lanHub: LanHubHost,
    vaultManager: DesktopVaultManager,
    version: String,
    notificationPoster: DesktopNotificationPoster = DesktopNotificationPoster(),
) {
    val booruSaveScope = rememberCoroutineScope()
    val state = remember(vaultManager) { DesktopAppState(vaultManager, booruSaveScope) }
    state.AppEffects(version = version, onUnreadTotalChange = onUnreadTotalChange)
    state.RemoteNavWiring()
    state.RemoteStateWiring()
    state.MainScaffold(themeMode = themeMode, onThemeModeChange = onThemeModeChange, lanHub = lanHub, version = version)
    state.AddFeedHost()
}
