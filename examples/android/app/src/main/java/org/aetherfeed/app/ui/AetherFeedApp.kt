package org.aetherfeed.app.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.aetherfeed.app.BuildConfig
import org.aetherfeed.app.R
import org.aetherfeed.app.about.AppUpdatePreferences
import org.aetherfeed.app.about.CheckSchedule
import org.aetherfeed.app.about.DonationsLoader
import org.aetherfeed.app.about.ReleaseAsset
import org.aetherfeed.app.about.ReleaseAssetSelector
import org.aetherfeed.app.about.ReleaseTagFetcher
import org.aetherfeed.app.about.UpdateApplyCoordinator
import org.aetherfeed.app.about.UpdateStatusEvaluator
import org.aetherfeed.app.network.NetworkStatusMonitor
import org.aetherfeed.app.settings.SettingsLogic
import androidx.compose.material3.SnackbarHostState
import org.aetherfeed.app.ui.insets.NavigationModeProvider
import org.aetherfeed.app.ui.theme.ThemeMode
import org.aetherfeed.app.ui.theme.ThemePreferences
import kotlinx.coroutines.CoroutineScope
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.sync.ReadReceiptSync
import org.aetherfeed.app.news.ArticleTarget
import org.aetherfeed.app.news.ImagePolicy
import org.aetherfeed.app.news.ReaderSettings
import org.aetherfeed.app.ui.theme.AetherFeedTheme
import kotlinx.coroutines.launch

@Composable
fun AetherFeedApp(
    context: Context,
    scope: CoroutineScope,
    themePreferences: ThemePreferences,
    appUpdatePreferences: AppUpdatePreferences,
    networkStatusMonitor: NetworkStatusMonitor,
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
    readerSettings: ReaderSettings = ReaderSettings(),
    onReaderTarget: (ArticleTarget) -> Unit = {},
    onReaderScale: (Float) -> Unit = {},
    onReaderImages: (ImagePolicy) -> Unit = {},
    libraryRepository: LibraryRepository? = null,
    readReceiptSync: ReadReceiptSync? = null,
    subscriptionPoolSync: org.aetherfeed.app.sync.SubscriptionPoolSync? = null,
    lanPoolSync: org.aetherfeed.app.sync.LanPoolSync? = null,
) {
    val themeMode by themePreferences.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.System)
    val isOnline by networkStatusMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)
    val installedFormat by appUpdatePreferences.installedFormat.collectAsStateWithLifecycle(initialValue = "apk")
    val checkInterval by appUpdatePreferences.checkInterval.collectAsStateWithLifecycle(initialValue = "off")
    val lastChecked by appUpdatePreferences.lastChecked.collectAsStateWithLifecycle(initialValue = null)
    val pendingRestart by appUpdatePreferences.pendingRestart.collectAsStateWithLifecycle(initialValue = false)
    var showAbout by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf(context.getString(R.string.about_update_current)) }
    var applyAsset by remember { mutableStateOf<ReleaseAsset?>(null) }
    val donations = remember { DonationsLoader.load(context) }
    val appVersion = BuildConfig.VERSION_NAME
    val activity = context as? ComponentActivity

    LaunchedEffect(pendingRestart) {
        if (pendingRestart) {
            updateStatus = context.getString(R.string.about_update_restarting)
        }
    }

    LaunchedEffect(checkInterval, lastChecked, isOnline, installedFormat, pendingRestart) {
        if (pendingRestart) return@LaunchedEffect
        if (!isOnline) return@LaunchedEffect
        if (!CheckSchedule.shouldCheck(checkInterval, lastChecked, System.currentTimeMillis())) return@LaunchedEffect
        val repo = ReleaseTagFetcher.loadReleaseRepo(context) ?: return@LaunchedEffect
        val release = ReleaseTagFetcher.fetchLatestRelease(repo) ?: return@LaunchedEffect
        val format = installedFormat ?: "apk"
        if (release.assets.isNotEmpty() && ReleaseAssetSelector.select(release.assets, format) == null) {
            updateStatus = context.getString(R.string.about_update_no_compatible)
            return@LaunchedEffect
        }
        appUpdatePreferences.setLastChecked(System.currentTimeMillis())
        val selected = ReleaseAssetSelector.select(release.assets, format)
        applyAsset = when (val result = UpdateStatusEvaluator.evaluate(appVersion, release.tag)) {
            is UpdateStatusEvaluator.Result.Current -> {
                updateStatus = context.getString(R.string.about_update_current)
                null
            }
            is UpdateStatusEvaluator.Result.Available -> {
                updateStatus = context.getString(R.string.about_update_available, result.version)
                selected
            }
        }
    }

    val canApplyUpdate = applyAsset != null
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(canApplyUpdate) {
        if (canApplyUpdate) {
            snackbarHostState.showSnackbar(context.getString(R.string.snackbar_update_available))
        }
    }

    AetherFeedTheme(themeMode = themeMode) {
        NavigationModeProvider {
            AetherFeedScreen(
                snackbarHostState = snackbarHostState,
                themeMode = themeMode,
                isOnline = isOnline,
                showAbout = showAbout,
                showSettings = showSettings,
                updateCheckEnabled = SettingsLogic.isUpdateCheckEnabled(checkInterval),
                appVersion = appVersion,
                installedFormat = installedFormat ?: "apk",
                updateStatus = updateStatus,
                donations = donations,
                canApplyUpdate = canApplyUpdate,
                hermesPoolStatus = hermesPoolStatus,
                lanPoolStatus = lanPoolStatus,
                lanHubUrl = lanHubUrl,
                lanPassphrase = lanPassphrase,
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
                libraryRepository = libraryRepository,
                readReceiptSync = readReceiptSync,
                subscriptionPoolSync = subscriptionPoolSync,
                lanPoolSync = lanPoolSync,
                scope = scope,
                onThemeModeSelect = { mode -> scope.launch { themePreferences.setThemeMode(mode) } },
                onAboutOpen = { showAbout = true; showSettings = false },
                onAboutClose = { showAbout = false },
                onSettingsOpen = { showSettings = true; showAbout = false },
                onSettingsClose = { showSettings = false },
                onUpdateCheckChange = { enabled ->
                    scope.launch {
                        appUpdatePreferences.setCheckInterval(
                            SettingsLogic.intervalForToggle(enabled, checkInterval),
                        )
                    }
                },
                onApplyUpdate = {
                    val asset = applyAsset ?: return@AetherFeedScreen
                    val host = activity ?: return@AetherFeedScreen
                    scope.launch {
                        UpdateApplyCoordinator.applySideloadUpdate(host, appUpdatePreferences, asset)
                    }
                },
            )
        }
    }
}
