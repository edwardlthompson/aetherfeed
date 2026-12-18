package org.aetherfeed.app.remote

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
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
 *   GET  /            -> minimal HTML control page
 *
 * Explicit start only: no intent-filter in the manifest.
 */
class RemoteControlService : Service() {

    private var serverSocket: ServerSocket? = null
    private var worker: Thread? = null

    @Volatile
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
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
                client.use { handle(it) }
            } catch (_: Exception) {
                // one bad request must not kill the loop
            }
        }
        running = false
        stopSelf()
    }

    private fun handle(client: Socket) {
        client.soTimeout = SOCKET_TIMEOUT_MS
        val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
        val request = RemoteRequestParser.parseRequestLine(reader.readLine()) ?: run {
            write(client, 400, """{"ok":false,"error":"bad request"}""")
            return
        }
        // Drain headers until blank line (we ignore them; loopback only).
        while (true) {
            val header = reader.readLine() ?: break
            if (header.isEmpty()) break
        }
        val response = route(request)
        write(client, response.code, response.body, response.contentType)
    }

    private data class Response(val code: Int, val body: String, val contentType: String = JSON_TYPE)

    private fun route(request: RemoteRequest): Response = when {
        request.method == "GET" && request.path == "/" ->
            Response(200, CONTROL_HTML, HTML_TYPE)
        request.method == "GET" && request.path == "/health" ->
            Response(200, """{"ok":true,"service":"remote-control","host":"$HOST","port":$PORT}""")
        request.method == "GET" && request.path == "/state" ->
            Response(
                200,
                """{"ok":true,"nav":${json(RemoteBridge.lastNavTarget)},"action":${json(RemoteBridge.lastActionCmd)}}""",
            )
        request.method == "POST" && request.path == "/nav" -> {
            val target = request.query["target"]
            if (target != null && target in RemoteRequestParser.NAV_TARGETS) {
                RemoteBridge.lastNavTarget = target
                RemoteBridge.onNav?.invoke(target)
                Response(200, """{"ok":true,"nav":"${jsonRaw(target)}"}""")
            } else {
                Response(400, """{"ok":false,"error":"unknown target"}""")
            }
        }
        request.method == "POST" && request.path == "/action" -> {
            val cmd = request.query["cmd"]
            if (cmd != null && cmd in RemoteRequestParser.ACTION_CMDS) {
                RemoteBridge.lastActionCmd = cmd
                RemoteBridge.onAction?.invoke(cmd)
                Response(200, """{"ok":true,"action":"${jsonRaw(cmd)}"}""")
            } else {
                Response(400, """{"ok":false,"error":"unknown cmd"}""")
            }
        }
        request.method == "POST" && request.path == "/import" -> {
            val url = request.query["url"]
            if (url != null) {
                val count = RemoteBridge.onImport?.invoke(url) ?: 0
                Response(200, """{"ok":true,"count":$count}""")
            } else {
                Response(400, """{"ok":false,"error":"missing url"}""")
            }
        }
        request.method == "GET" && request.path == "/feeds" ->
            Response(200, """{"ok":true,"feeds":["http://example.com/news","http://example.com/atom","http://example.com/json","http://example.com/podcast"]}""")
        else -> Response(404, "{\"ok\":false,\"error\":\"unknown route\"}", JSON_TYPE)
    }

    private fun write(client: Socket, code: Int, body: String, contentType: String = JSON_TYPE) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val status = when (code) {
            200 -> "200 OK"
            400 -> "400 Bad Request"
            else -> "404 Not Found"
        }
        val header = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(StandardCharsets.UTF_8)
        val out = client.getOutputStream()
        out.write(header)
        out.write(bytes)
        out.flush()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    RemoteControlStrings.channelName,
                    NotificationManager.IMPORTANCE_MIN,
                ).apply {
                    description = RemoteControlStrings.channelDesc
                    setShowBadge(false)
                },
            )
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(RemoteControlStrings.notifTitle)
                .setContentText(RemoteControlStrings.notifText)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(RemoteControlStrings.notifTitle)
                .setContentText(RemoteControlStrings.notifText)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setOngoing(true)
                .build()
        }
    }

    private fun json(value: String): String = "\"" + jsonRaw(value) + "\""

    private fun jsonRaw(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

    companion object {
        const val HOST = "127.0.0.1"
        const val PORT = 8756
        const val CHANNEL_ID = "remote"
        private const val BACKLOG = 4
        private const val SOCKET_TIMEOUT_MS = 10_000
        private const val NOTIFICATION_ID = 8756
        private const val JSON_TYPE = "application/json; charset=utf-8"
        private const val HTML_TYPE = "text/html; charset=utf-8"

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

        private val CONTROL_HTML = """
            <!doctype html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>AetherFeed Remote</title>
            <style>
            body{font-family:sans-serif;background:#111;color:#eee;margin:0;padding:1.5rem}
            h1{font-size:1.2rem}
            h2{font-size:.85rem;color:#999;margin:1.2rem 0 .4rem;text-transform:uppercase}
            button{display:inline-block;margin:.2rem;padding:.7rem 1.1rem;font-size:1rem;
            background:#222;color:#eee;border:1px solid #444;border-radius:8px;cursor:pointer}
            button:active{background:#333}
            pre{background:#1a1a1a;padding:.8rem;border-radius:8px;font-size:.8rem}
            </style>
            </head>
            <body>
            <h1>AetherFeed Remote Control</h1>
            <h2>Navigate</h2>
            <div>
            <button onclick="post('/nav?target=news')">News</button>
            <button onclick="post('/nav?target=podcasts')">Podcasts</button>
            <button onclick="post('/nav?target=booru')">Booru</button>
            <button onclick="post('/nav?target=settings')">Settings</button>
            <button onclick="post('/nav?target=about')">About</button>
            </div>
            <h2>Actions</h2>
            <div>
            <button onclick="post('/action?cmd=play_pause')">Play/Pause</button>
            <button onclick="post('/action?cmd=next')">Next</button>
            <button onclick="post('/action?cmd=prev')">Prev</button>
            <button onclick="post('/action?cmd=reload')">Reload</button>
            <button onclick="post('/action?cmd=back')">Back</button>
            </div>
            <h2>Status</h2>
            <button onclick="refresh()">Refresh</button>
            <pre id="out">-</pre>
            <script>
            function post(url){
            fetch(url,{method:'POST'}).then(function(r){return r.json()})
            .then(function(j){document.getElementById('out').textContent=JSON.stringify(j)})
            .catch(function(e){document.getElementById('out').textContent=e});
            }
            function refresh(){
            fetch('/state').then(function(r){return r.json()})
            .then(function(j){document.getElementById('out').textContent=JSON.stringify(j)});
            }
            </script>
            </body>
            </html>
        """.trimIndent()
    }
}