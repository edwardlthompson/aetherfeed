package org.aetherfeed.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import org.aetherfeed.app.about.AppUpdatePreferences
import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.network.NetworkStatusMonitor
import org.aetherfeed.app.news.ReaderPrefs
import org.aetherfeed.app.news.ReaderSettings
import org.aetherfeed.app.news.SampleFeedImporter
import org.aetherfeed.app.notify.ArticleNotificationPoster
import org.aetherfeed.app.remote.RemoteControlService
import org.aetherfeed.app.remote.installRemoteImport
import org.aetherfeed.app.sync.FeedChangeNotifier
import org.aetherfeed.app.sync.LanPairUri
import org.aetherfeed.app.sync.LanPoolConfig
import org.aetherfeed.app.sync.LanPoolPrefs
import org.aetherfeed.app.sync.LanPoolSync
import org.aetherfeed.app.sync.ReadReceiptSync
import org.aetherfeed.app.sync.SubscriptionPoolSync
import org.aetherfeed.app.ui.AetherFeedApp
import org.aetherfeed.app.ui.theme.ThemePreferences

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LAN_HUB = "lan_hub"
        const val EXTRA_LAN_PASS = "lan_pass"
    }

    @Inject lateinit var libraryRepository: LibraryRepository
    @Inject lateinit var subscriptionPoolSync: SubscriptionPoolSync
    @Inject lateinit var lanPoolSync: LanPoolSync
    @Inject lateinit var lanPoolPrefs: LanPoolPrefs
    @Inject lateinit var readerPrefs: ReaderPrefs
    @Inject lateinit var readReceiptSync: ReadReceiptSync
    @Inject lateinit var feedChangeNotifier: FeedChangeNotifier
    @Inject lateinit var articleNotificationPoster: ArticleNotificationPoster
    @Inject lateinit var httpClient: org.aetherfeed.shared.domain.NewsHttpClient
    @Inject lateinit var newsRepository: org.aetherfeed.app.news.NewsRepository

    private var networkStatusMonitor: NetworkStatusMonitor? = null
    private val qrScannerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.toString()?.let { uriString ->
            handlePairUri(uriString)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        libraryRepository.hashCode()
        feedChangeNotifier.listener =
            feedChangeHandler(
                publishToPool = { subscriptionPoolSync.publishFromLocal() },
                syncLan = { lanPoolSync.syncNow() },
            )
        val themePreferences = ThemePreferences(applicationContext)
        val appUpdatePreferences = AppUpdatePreferences(applicationContext)
        networkStatusMonitor = NetworkStatusMonitor(applicationContext).also { it.start() }

        // Handle deep link on initial launch
        intent?.data?.toString()?.let { uriString ->
            handlePairUri(uriString)
        }

        lifecycleScope.launch {
            appUpdatePreferences.clearPendingRestart()
            appUpdatePreferences.ensureInstalledFormat()
            if (BuildConfig.DEBUG) {
                val hub = intent.getStringExtra(EXTRA_LAN_HUB).orEmpty()
                val pass = intent.getStringExtra(EXTRA_LAN_PASS).orEmpty()
                if (hub.isNotBlank() && pass.isNotBlank()) {
                    lanPoolPrefs.save(LanPoolConfig(hubUrl = hub, passphrase = pass))
                }
            }
            runSyncPass()
        }

        setContent {
            val poolStatus by subscriptionPoolSync.status.collectAsStateWithLifecycle()
            val lanStatus by lanPoolSync.status.collectAsStateWithLifecycle()
            val readerSettings by readerPrefs.settings.collectAsStateWithLifecycle(
                initialValue = ReaderSettings(),
            )
            var lanConfig by remember { mutableStateOf(LanPoolConfig()) }
            var pendingPair by remember { mutableStateOf<LanPoolConfig?>(null) }
            LaunchedEffect(Unit) {
                lanConfig = lanPoolPrefs.load()
                if (BuildConfig.DEBUG) {
                    RemoteControlService.start(this@MainActivity)
                    installRemoteImport(lifecycleScope, libraryRepository, newsRepository)
                }
            }
            AetherFeedApp(
                context = this,
                scope = lifecycleScope,
                themePreferences = themePreferences,
                appUpdatePreferences = appUpdatePreferences,
                networkStatusMonitor = networkStatusMonitor!!,
                hermesPoolStatus = poolStatus.message,
                lanPoolStatus = lanStatus.message,
                lanHubUrl = lanConfig.hubUrl,
                lanPassphrase = lanConfig.passphrase,
                onLanSave = { hub, pass ->
                    lifecycleScope.launch {
                        val next = LanPoolConfig(hubUrl = hub, passphrase = pass)
                        lanPoolPrefs.save(next)
                        lanConfig = next
                        lanPoolSync.syncNow()
                        org.aetherfeed.app.news.NewsFeedRefresh.refresh(libraryRepository, httpClient)
                    }
                },
                onLanSync = { lifecycleScope.launch {
                        lanPoolSync.syncNow()
                        org.aetherfeed.app.news.NewsFeedRefresh.refresh(libraryRepository, httpClient)
                    } },
                onLanDisconnect = { lifecycleScope.launch {
                    lanPoolPrefs.save(LanPoolConfig())
                    lanConfig = LanPoolConfig()
                } },
                onPairFromLink = { link ->
                    val config = LanPairUri.parse(link)
                    if (config != null) {
                        pendingPair = config
                    }
                },
                onScanQr = { qrScannerLauncher.launch(Intent("com.google.zxing.client.android.SCAN").apply {
                    putExtra("SCAN_TYPE", "QR_CODE")
                }) },
                pendingPair = pendingPair,
                onPairConfirm = { config ->
                    lifecycleScope.launch {
                        lanPoolPrefs.save(config)
                        lanConfig = config
                        pendingPair = null
                        lanPoolSync.syncNow()
                        org.aetherfeed.app.news.NewsFeedRefresh.refresh(libraryRepository, httpClient)
                    }
                },
                onPairCancel = { pendingPair = null },
                readerSettings = readerSettings,
                onReaderTarget = { value -> lifecycleScope.launch { readerPrefs.setTarget(value) } },
                onReaderScale = { value -> lifecycleScope.launch { readerPrefs.setBodyScale(value) } },
                onReaderImages = { value -> lifecycleScope.launch { readerPrefs.setImagePolicy(value) } },
                libraryRepository = libraryRepository,
                readReceiptSync = readReceiptSync,
                subscriptionPoolSync = subscriptionPoolSync,
                lanPoolSync = lanPoolSync,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { runSyncPass() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let { uriString ->
            handlePairUri(uriString)
        }
    }

    private fun handlePairUri(uriString: String) {
        val config = LanPairUri.parse(uriString)
        if (config != null) {
            lifecycleScope.launch {
                lanPoolPrefs.save(config)
                var currentConfig by mutableStateOf(config)
                currentConfig = config
                lanPoolSync.syncNow()
                org.aetherfeed.app.news.NewsFeedRefresh.refresh(libraryRepository, httpClient)
            }
        }
    }

    override fun onDestroy() {
        networkStatusMonitor?.stop()
        super.onDestroy()
    }

    /** Library sync, plus sample feeds on DEBUG builds for hands-on testing. */
    private suspend fun runSyncPass() {
        runLibrarySyncPass(
            libraryRepository,
            subscriptionPoolSync,
            lanPoolSync,
            readReceiptSync,
            articleNotificationPoster,
            httpClient,
        )
        if (BuildConfig.DEBUG) {
            SampleFeedImporter.importAll(applicationContext, newsRepository)
        }
    }
}
