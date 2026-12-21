package org.aetherfeed.desktop.remote

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import org.aetherfeed.desktop.remote.jsonQuote
import org.aetherfeed.desktop.remote.parseRoute

/**
 * App-scoped remote-control HTTP server (JDK only, com.sun.net.httpserver).
 *
 * - Bound exclusively to 127.0.0.1 loopback; never listens on other interfaces.
 * - Route parsing is testable without the server (see RemoteRoutes / tests).
 * - Dispatch goes through [RemoteBridge], which DesktopApp wires during composition.
 *
 * No external dependencies, no secrets, no token required (loopback only).
 */
class RemoteControlServer(
    private val port: Int = DEFAULT_PORT,
) {
    private var server: HttpServer? = null

    val isRunning: Boolean get() = server != null

    /** URL shown in the Settings/About UI. */
    val displayUrl: String get() = "http://127.0.0.1:$port"

    /** Start on a background daemon thread. Returns false if already running. */
    @Synchronized
    fun start(): Boolean {
        if (server != null) return false
        return runCatching {
            val httpServer = HttpServer.create(InetSocketAddress(LOOPBACK_HOST, port), 0)
            httpServer.executor = Executors.newCachedThreadPool { runnable ->
                Thread(runnable, "aetherfeed-remote-control").apply {
                    isDaemon = true
                }
            }
            httpServer.createContext("/") { exchange -> handle(exchange) }
            httpServer.start()
            server = httpServer
        }.isSuccess
    }

    @Synchronized
    fun stop() {
        server?.stop(0)
        server = null
    }

    private fun handle(exchange: HttpExchange) {
        try {
            // Path may arrive absolute ("/nav?...") or as "*"; rebuild a parseable target.
            val raw = exchange.requestURI
            val path = raw.rawPath.ifBlank { "/" }.let { p -> if (p.startsWith("/")) p else "/$p" }
            val query = raw.rawQuery
            val target = if (query.isNullOrEmpty()) path else "$path?$query"
            respond(exchange, parseRoute(exchange.requestMethod, target))
        } catch (_: Exception) {
            try {
                send(exchange, 500, "text/plain; charset=utf-8", "{\"ok\":false}")
            } catch (_: Exception) {
                // exchange already failing; closing below
            }
        } finally {
            exchange.close()
        }
    }

    private fun respond(exchange: HttpExchange, route: RemoteRoute?) {
        when {
            route == null ->
                send(exchange, 404, "text/plain; charset=utf-8", "{\"ok\":false,\"error\":\"unknown route\"}")
            route.kind == "health" ->
                send(
                    exchange,
                    200,
                    "application/json; charset=utf-8",
                    "{\"ok\":true,\"attached\":${RemoteBridge.isAttached},\"loopback\":true}",
                )
            route.kind == "state" -> {
                val json = RemoteBridge.stateSupplier?.invoke()
                    ?: "{\"ok\":false,\"error\":\"not attached\"}"
                send(exchange, 200, "application/json; charset=utf-8", json)
            }
            route.kind == "index" ->
                send(exchange, 200, "text/html; charset=utf-8", controlPageHtml(port))
            route.kind == "nav" -> {
                RemoteBridge.onNav?.invoke(route.target)
                send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true,\"target\":\"${route.target}\"}")
            }
            route.kind == "action" -> {
                // Reply first: quit ends the JVM, so the response must be on the wire before dispatch.
                send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true,\"cmd\":\"${route.cmd}\"}")
                RemoteBridge.onAction?.invoke(route.cmd)
            }
            route.kind == "import" -> {
                val count = RemoteBridge.onImport?.invoke(route.target) ?: 0
                send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true,\"count\":$count}")
            }
            route.kind == "open" -> {
                val index = route.target.toIntOrNull()
                if (index == null) {
                    send(exchange, 400, "application/json; charset=utf-8", "{\"ok\":false,\"error\":\"bad index\"}")
                } else {
                    val title = RemoteBridge.onOpen?.invoke(index)
                    if (title == null) {
                        send(exchange, 404, "application/json; charset=utf-8", "{\"ok\":false,\"error\":\"no article at index ${route.target}\"}")
                    } else {
                        send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true,\"title\":${jsonQuote(title)}}")
                    }
                }
            }
            route.kind == "feeds" -> {
                send(exchange, 200, "application/json; charset=utf-8",
                    """{"ok":true,"feeds":["http://example.com/news","http://example.com/atom","http://example.com/json","http://example.com/podcast"]}""")
            }
        else ->
                send(exchange, 404, "text/plain; charset=utf-8", "{\"ok\":false}")
        }
    }

    private fun send(exchange: HttpExchange, status: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", contentType)
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    companion object {
        const val DEFAULT_PORT = 8755
        const val LOOPBACK_HOST = "127.0.0.1"

        /** JVM-wide singleton used by the UI and Main. */
        val instance: RemoteControlServer by lazy { RemoteControlServer(DEFAULT_PORT) }

        /**
         * Guard: when false (e.g. -Daetherfeed.remote=false), start() refuses.
         * Default true — bound to loopback only, so harmless when left enabled.
         */
        val isEnabledByDefault: Boolean
            get() = System.getProperty("aetherfeed.remote", "true") != "false"
    }
}