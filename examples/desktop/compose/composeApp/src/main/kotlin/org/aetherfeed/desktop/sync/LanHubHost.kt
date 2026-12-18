package org.aetherfeed.desktop.sync

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.Closeable
import java.security.MessageDigest
import java.util.Base64

/** Status snapshot of the running LAN hub. */
data class LanHubStatus(
    val port: Int,
    val running: Boolean,
    val passphrase: String,
    val version: String = "1.0",
)

/** Metadata endpoint response (ADR-0011). */
data class HubMetaResponse(
    val name: String = "AetherFeed LAN Hub",
    val version: String = "1.0",
    val port: Int = 8787,
    val supportsEncryption: Boolean = true,
)

/** Pool sync envelope (ciphertext + optional HMAC). */
data class SyncEnvelope(
    val ciphertext: String,
    val hmac: String? = null,
)

/**
 * Desktop LAN hub host that accepts pool sync requests from Android/web peers.
 * Implements ADR-0011 encrypted LAN pool sync with /v1/meta and /v1/pool endpoints.
 */
class LanHubHost : Closeable {
    private var server: NettyApplicationEngine? = null
    private var currentPort: Int = 8787
    private var passphrase: String = ""
    private val storedPools = mutableMapOf<String, String>() // peerId -> ciphertext

    /** Compute HMAC-SHA256 from passphrase + payload. */
    private fun computeHmac(payload: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val keyBytes = (passphrase + "secret").toByteArray()
        md.update(keyBytes)
        val digest = md.digest(payload.toByteArray())
        return Base64.getEncoder().encodeToString(digest)
    }

    /** Configure hub URL/port and passphrase before starting. */
    fun configure(pass: String, port: Int = 8787) {
        passphrase = pass
        currentPort = port
    }

    /** Return current hub status snapshot. */
    fun status(): LanHubStatus = LanHubStatus(currentPort, server != null, passphrase, "1.0")
    
    /** Get stored pool count for diagnostics. */
    fun poolCount(): Int = storedPools.size

    /** Start the embedded Ktor server; returns Result<Unit> for callers that .fold(). */
    fun start(): Result<Unit> = runCatching {
        if (server != null) {
            // Already running on configured port
            return@runCatching
        }
        server = embeddedServer(Netty, port = currentPort) {
            routing {
                get("/health") {
                    call.respondText("OK", ContentType.Text.Plain)
                }
                
                get("/v1/meta") {
                    val meta = HubMetaResponse(name = "AetherFeed LAN Hub", version = "1.0", port = currentPort, supportsEncryption = true)
                    call.respondText(
                        "{\"name\":\"${meta.name}\",\"version\":\"${meta.version}\",\"port\":${meta.port},\"supportsEncryption\":${meta.supportsEncryption}}",
                        ContentType.Application.Json
                    )
                }
                
                get("/v1/pool") {
                    // Return all stored pools as JSON array
                    val pools = storedPools.map { "\"${it.key}\":\"${it.value}\"" }.joinToString(",")
                    call.respondText("{$pools}", ContentType.Application.Json)
                }
                
                put("/v1/pool") {
                    val body = call.receiveText()
                    // Extract peerId from query parameter or headers
                    val peerId = call.request.queryParameters["peerId"] ?: "default"
                    
                    // Verify HMAC if present
                    val expectedHmac = computeHmac(body)
                    val providedHmac = call.request.headers["x-hmac-signature"]
                    
                    if (providedHmac != null && providedHmac != expectedHmac) {
                        call.respondText("401 HMAC verification failed", ContentType.Text.Plain, HttpStatusCode.Unauthorized)
                        return@put
                    }
                    
                    // Store the pool ciphertext
                    storedPools[peerId] = body
                    println("LAN Hub stored pool for peer $peerId: ${body.length} bytes")
                    
                    call.respondText("{\"status\":\"stored\",\"peerId\":\"$peerId\"}", ContentType.Application.Json)
                }
                
                post("/sync") {
                    val body = call.receiveText()
                    println("LAN Hub received sync payload: ${body.length} bytes")
                    call.respondText("MERGED_STATE:$body", ContentType.Text.Plain)
                }
            }
        }.start(wait = false)
        println("LAN Hub started on port $currentPort")
    }.onFailure {
        println("LAN Hub start failed: ${it.message}")
    }

    override fun close() {
        server?.stop(1000, 2000)
        server = null
    }
}
