package org.aetherfeed.app.remote

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import org.aetherfeed.app.BuildConfig

/**
 * App-scoped remote control: a minimal HTTP/1.1 responder over [ServerSocket] bound to
 * 127.0.0.1 only (loopback, never LAN). No new dependencies; parses one request line,
 * answers with tiny JSON plus Content-Length / Connection: close, then closes.
 *
 * Endpoints:
 *   GET  /health
 *   GET  /state
 *   POST /nav?target=news|podcasts|booru|settings|about
 *   POST /action?cmd=play_pause|next|prev|reload|back
 *   POST /import?url=...&kind=news|podcast
 *   POST /open?index=N
 *   GET  /            -> minimal HTML control page
 *
 * Explicit start only: no intent-filter in the manifest.
 * Routing lives in [routeRemoteRequest]; socket I/O in [handleRemoteClient].
 */
class RemoteControlService : Service() {

    private var serverSocket: ServerSocket? = null
    private var worker: Thread? = null

    @Volatile
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildRemoteNotification(this, CHANNEL_ID))
        if (!running) {
            running = true
            worker = Thread(::serveLoop, "remote-control").also {
                it.isDaemon = true
                it.start()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
            // closing a dead socket is fine
        }
        serverSocket = null
        super.onDestroy()
    }

    private fun serveLoop() {
        val socket = try {
            ServerSocket(PORT, BACKLOG, InetAddress.getByName(HOST)).also { serverSocket = it }
        } catch (_: Exception) {
            running = false
            stopSelf()
            return
        }
        while (running) {
            val client: Socket = try {
                socket.accept()
            } catch (_: Exception) {
                break
            }
            try {
                client.use { handleRemoteClient(it) }
            } catch (_: Exception) {
                // one bad request must not kill the loop
            }
        }
        running = false
        stopSelf()
    }

    companion object {
        const val HOST = "127.0.0.1"
        const val PORT = 8756
        const val CHANNEL_ID = "remote"
        private const val BACKLOG = 4
        private const val NOTIFICATION_ID = 8756

        /** Debug builds always start it; release stays off unless explicitly toggled. */
        fun defaultEnabled(): Boolean = BuildConfig.DEBUG

        fun start(context: Context) {
            val intent = Intent(context, RemoteControlService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
                // Android 12+ background FGS start restriction: fail soft, app keeps running.
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, RemoteControlService::class.java))
            } catch (_: Exception) {
                // already stopped
            }
        }
    }
}
