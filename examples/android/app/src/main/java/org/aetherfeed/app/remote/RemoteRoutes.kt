package org.aetherfeed.app.remote

import org.aetherfeed.app.podcasts.PlaybackSnapshot
import org.aetherfeed.shared.domain.media.ImageStats

internal data class RemoteResponse(
    val code: Int,
    val body: String,
    val contentType: String = REMOTE_JSON_TYPE,
)

/** Maps one parsed request to its response. Mutates [RemoteBridge] state for nav/action commands. */
internal fun routeRemoteRequest(request: RemoteRequest): RemoteResponse = when {
    request.method == "GET" && request.path == "/" ->
        RemoteResponse(200, REMOTE_CONTROL_HTML, REMOTE_HTML_TYPE)
    request.method == "GET" && request.path == "/health" ->
        RemoteResponse(
            200,
            """{"ok":true,"service":"remote-control","host":"${RemoteControlService.HOST}","port":${RemoteControlService.PORT}}""",
        )
    request.method == "GET" && request.path == "/state" ->
        RemoteResponse(
            200,
            RemoteStateJson.build(
                RemoteBridge.lastNavTarget,
                RemoteBridge.lastActionCmd,
                RemoteBridge.podcastView,
                RemoteBridge.playerProvider?.invoke() ?: PlaybackSnapshot(),
                RemoteBridge.booruView,
                ImageStats.snapshot(),
                RemoteBridge.readerView,
            ),
        )
    request.method == "POST" && request.path == "/nav" -> {
        val target = request.query["target"]
        if (target != null && target in RemoteRequestParser.NAV_TARGETS) {
            RemoteBridge.lastNavTarget = target
            RemoteBridge.onNav?.invoke(target)
            RemoteResponse(200, """{"ok":true,"nav":"${jsonEscape(target)}"}""")
        } else {
            RemoteResponse(400, """{"ok":false,"error":"unknown target"}""")
        }
    }
    request.method == "POST" && request.path == "/action" -> {
        val cmd = request.query["cmd"]
        if (cmd != null && cmd in RemoteRequestParser.ACTION_CMDS) {
            RemoteBridge.lastActionCmd = cmd
            RemoteBridge.onAction?.invoke(cmd)
            RemoteResponse(200, """{"ok":true,"action":"${jsonEscape(cmd)}"}""")
        } else {
            RemoteResponse(400, """{"ok":false,"error":"unknown cmd"}""")
        }
    }
    request.method == "POST" && request.path == "/import" -> {
        val url = request.query["url"]
        val kind = RemoteRequestParser.importKind(request)
        if (kind == null) {
            RemoteResponse(400, """{"ok":false,"error":"unknown kind"}""")
        } else if (url != null) {
            val count = RemoteBridge.onImport?.invoke(url, kind) ?: 0
            RemoteResponse(200, """{"ok":true,"count":$count}""")
        } else {
            RemoteResponse(400, """{"ok":false,"error":"missing url"}""")
        }
    }
    request.method == "POST" && request.path == "/open" -> {
        val index = RemoteRequestParser.openIndex(request)
        if (index == null) {
            RemoteResponse(400, """{"ok":false,"error":"bad index"}""")
        } else {
            RemoteBridge.onOpen?.invoke(index)
            RemoteResponse(200, """{"ok":true,"index":$index}""")
        }
    }
    request.method == "GET" && request.path == "/feeds" ->
        RemoteResponse(200, """{"ok":true,"feeds":["http://example.com/news","http://example.com/atom","http://example.com/json","http://example.com/podcast"]}""")
    else -> RemoteResponse(404, "{\"ok\":false,\"error\":\"unknown route\"}", REMOTE_JSON_TYPE)
}
