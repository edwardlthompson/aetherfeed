package org.aetherfeed.app.remote

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Socket
import java.nio.charset.StandardCharsets

internal const val REMOTE_JSON_TYPE = "application/json; charset=utf-8"
internal const val REMOTE_HTML_TYPE = "text/html; charset=utf-8"
private const val SOCKET_TIMEOUT_MS = 10_000

/** Reads one request from [client], routes it, writes the response, and leaves closing to the caller. */
internal fun handleRemoteClient(client: Socket) {
    client.soTimeout = SOCKET_TIMEOUT_MS
    val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
    val request = RemoteRequestParser.parseRequestLine(reader.readLine()) ?: run {
        writeRemoteResponse(client, 400, """{"ok":false,"error":"bad request"}""")
        return
    }
    // Drain headers until blank line (we ignore them; loopback only).
    while (true) {
        val header = reader.readLine() ?: break
        if (header.isEmpty()) break
    }
    val response = try {
        routeRemoteRequest(request)
    } catch (e: Exception) {
        val name = e::class.simpleName ?: "Exception"
        RemoteResponse(500, """{"ok":false,"error":"${jsonEscape(name)}"}""")
    }
    writeRemoteResponse(client, response.code, response.body, response.contentType)
}

internal fun writeRemoteResponse(client: Socket, code: Int, body: String, contentType: String = REMOTE_JSON_TYPE) {
    val bytes = body.toByteArray(StandardCharsets.UTF_8)
    val status = RemoteStatus.line(code)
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

internal fun jsonEscape(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")
