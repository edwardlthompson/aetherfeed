package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.aetherfeed.desktop.remote.RemoteControlServer
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.desktop.ui.navigation.AppDestination
import org.aetherfeed.desktop.ui.theme.ThemeMode
import org.aetherfeed.shared.domain.DonationsConfig

@Composable
internal fun DesktopAppState.MainBody(padding: PaddingValues, themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit, lanHub: LanHubHost, version: String) {
    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        when (overlay) {
            DesktopOverlay.None ->
                when (destination) {
                        AppDestination.News -> NewsPane()
                        AppDestination.Podcasts -> PodcastsPane()
                        AppDestination.Booru -> BooruPane()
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
                    onAboutOpen = { openArticle = null; overlay = DesktopOverlay.About },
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
