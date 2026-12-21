package org.aetherfeed.app.remote

/** Human-readable HTTP/1.1 status lines used by the loopback responder. */
object RemoteStatus {
    fun line(code: Int): String = when (code) {
        200 -> "200 OK"
        400 -> "400 Bad Request"
        404 -> "404 Not Found"
        500 -> "500 Internal Server Error"
        else -> "$code Unknown"
    }
}
