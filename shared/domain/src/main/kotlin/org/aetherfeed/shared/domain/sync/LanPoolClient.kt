package org.aetherfeed.shared.domain.sync

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ktor LAN pool client for discovering and syncing pool state between
 * Android and Desktop peers (Sprint 81).
 */
class LanPoolClient(
    private val settings: LanPoolSettings
) {
    private val client = HttpClient(CIO) {
        install(Logging) {
            level = LogLevel.INFO
        }
    }

    suspend fun discoverPeers(): List<String> {
        // In a real implementation, this would use UDP multicast or mDNS.
        // For now, it returns the hubUrl if set.
        return if (settings.hubUrl.isNotBlank()) listOf(settings.hubUrl) else emptyList()
    }

    suspend fun syncPool(currentState: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val response: HttpResponse = client.post("${settings.hubUrl}/sync") {
                    setBody(currentState)
                }
                response.bodyAsText()
            } catch (e: Exception) {
                println("LAN sync error: ${e.message}")
                currentState
            }
        }
    }

    fun close() {
        client.close()
    }
}
