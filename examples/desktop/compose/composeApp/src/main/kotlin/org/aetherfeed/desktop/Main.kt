package org.aetherfeed.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Paths
import javax.swing.ImageIcon
import org.aetherfeed.desktop.notify.DesktopNotificationPoster
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.desktop.ui.DesktopApp
import org.aetherfeed.desktop.ui.theme.AetherFeedTheme
import org.aetherfeed.desktop.ui.theme.ThemeMode
import org.aetherfeed.desktop.unread.formatUnreadTrayLabel
import org.aetherfeed.desktop.vault.DesktopVaultFile
import org.aetherfeed.desktop.vault.DesktopVaultManager
import org.aetherfeed.shared.vault.InMemoryVaultKeychain

private const val WINDOW_WIDTH = 1100
private const val WINDOW_HEIGHT = 760
private const val LOCK_FILE_NAME = "aetherfeed.lock"

/** Check if another instance is running using OS-level file locking. Returns true if we can acquire the lock. */
private var fileLock: FileLock? = null
private var lockChannel: FileChannel? = null
private var lockFileRef: File? = null

fun tryAcquireLock(): Boolean {
    val appDataDir = Paths.get(System.getProperty("user.home"), ".aetherfeed").toFile()
    if (!appDataDir.exists()) {
        appDataDir.mkdirs()
    }
    val lockFile = File(appDataDir, LOCK_FILE_NAME)
    
    return try {
        // Open file for reading and writing, create if not exists
        val raf = RandomAccessFile(lockFile, "rw")
        val channel = raf.channel
        // Try to acquire an exclusive non-blocking lock
        val lock = channel.tryLock()
        if (lock != null) {
            fileLock = lock
            lockChannel = channel
            lockFileRef = lockFile
            // Write PID to lock file for debugging using ByteBuffer
            val pidInfo = "${System.currentTimeMillis()}_${ProcessHandle.current().pid()}"
            channel.truncate(0)
            channel.write(ByteBuffer.wrap(pidInfo.toByteArray()))
            true
        } else {
            raf.close()
            false // Another instance holds the lock
        }
    } catch (e: java.io.IOException) {
        false // If we can't acquire the lock, another instance may be running
    }
}

/** Release the lock file when exiting. */
fun releaseLock() {
    try {
        fileLock?.release()
        lockChannel?.close()
        lockFileRef?.delete()
    } catch (e: Exception) {
        // Ignore errors when releasing lock
    } finally {
        fileLock = null
        lockChannel = null
        lockFileRef = null
    }
}

fun main() {
    // Check for single-instance behavior
    if (!tryAcquireLock()) {
        println("Another instance of AetherFeed is already running.")
        System.exit(1)
    }
    
    val keychain = InMemoryVaultKeychain()
    keychain.storeSecret("aetherfeed.vault.stub", byteArrayOf(0))
    val lanHub = LanHubHost()
    val vaultManager = DesktopVaultManager(keychain, DesktopVaultFile.defaultFile())
    Runtime.getRuntime().addShutdownHook(Thread { 
        releaseLock()
        vaultManager.close() 
    })

    application {
        var themeMode by remember { mutableStateOf(ThemeMode.System) }
        var unreadTotal by remember { mutableIntStateOf(0) }
        val tray = remember { createTray { formatUnreadTrayLabel(unreadTotal) } }
        val notificationPoster = remember { DesktopNotificationPoster(tray) }

        Window(
            onCloseRequest = ::exitApplication,
            title = "AetherFeed",
            state = rememberWindowState(width = WINDOW_WIDTH.dp, height = WINDOW_HEIGHT.dp),
        ) {
            tray?.toolTip = formatUnreadTrayLabel(unreadTotal)
            AetherFeedTheme(themeMode = themeMode) {
                DesktopApp(
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                    onUnreadTotalChange = {
                        unreadTotal = it
                        tray?.toolTip = formatUnreadTrayLabel(it)
                    },
                    lanHub = lanHub,
                    vaultManager = vaultManager,
                    version = "0.1.0",
                    notificationPoster = notificationPoster,
                )
            }
        }
    }
}

private fun createTray(tooltip: () -> String): TrayIcon? {
    if (!SystemTray.isSupported()) return null
    return runCatching {
        val tray = SystemTray.getSystemTray()
        val image = ImageIcon().image
        val icon = TrayIcon(image, tooltip())
        icon.isImageAutoSize = true
        val menu = PopupMenu()
        menu.add(MenuItem("Show AetherFeed")).apply {
            addActionListener { /* Window focus row 2 */ }
        }
        menu.add(MenuItem("Quit")).apply {
            addActionListener { kotlin.system.exitProcess(0) }
        }
        icon.popupMenu = menu
        tray.add(icon)
        icon
    }.getOrNull()
}