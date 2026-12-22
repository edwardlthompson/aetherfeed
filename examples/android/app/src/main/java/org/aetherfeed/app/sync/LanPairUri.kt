package org.aetherfeed.app.sync

import java.net.URI

/** Validates and parses aetherfeed://pair deep links for secure LAN pairing. */
object LanPairUri {

    /** Returns true if [host] is a loopback or private LAN address. */
    fun isPrivateLanHost(host: String): Boolean {
        if (host.isEmpty()) return false
        
        // Loopback addresses
        if (host == "localhost" || host == "127.0.0.1" || host == "::1") return true
        if (host.endsWith(".local")) return true
        
        // IPv4 private ranges: 10.0.0.0/8, 192.168.0.0/16, 172.16.0.0/12
        val parts = host.split(".").mapNotNull { it.toIntOrNull() }
        
        return when {
            // 10.0.0.0 - 10.255.255.255
            parts.size == 4 && parts[0] == 10 -> true
            
            // 192.168.0.0 - 192.168.255.255
            parts.size == 4 && parts[0] == 192 && parts[1] == 168 -> true
            
            // 172.16.0.0 - 172.31.255.255
            parts.size == 4 && parts[0] == 172 && parts[1] in 16..31 -> true
            
            else -> false
        }
    }

    /**
     * Parses an aetherfeed://pair?hub=<url>&pass=<secret> URI.
     * Returns LanPoolConfig on success, null on any validation failure.
     * NEVER logs the passphrase.
     */
    fun parse(raw: String): LanPoolConfig? {
        try {
            val uri = URI(raw)
            
            // Validate scheme
            if (uri.scheme != "aetherfeed") return null
            
            // Validate host
            if (uri.host != "pair") return null
            
            // Extract query parameters
            val params = uri.query?.let { 
                it.split("&").associate { pair ->
                    pair.split("=", limit = 2).let { kv ->
                        kv[0] to (if (kv.size == 2) kv[1] else "")
                    }
                }.filterValues { it.isNotEmpty() }
            } ?: emptyMap()
            
            val hubUrl = params["hub"]?.trim() ?: return null
            val passphrase = params["pass"]?.trim() ?: return null
            
            // Validate non-empty passphrase
            if (passphrase.isEmpty()) return null
            
            // Parse and validate hub URL
            val hubUri = URI(hubUrl)
            
            // Must be http or https
            if (hubUri.scheme !in listOf("http", "https")) return null
            
            // Extract host from hub URL (handle port)
            val hubHost = hubUri.host ?: return null
            
            // Validate private LAN host
            if (!isPrivateLanHost(hubHost)) return null
            
            return LanPoolConfig(
                hubUrl = hubUrl.trimEnd('/'),
                passphrase = passphrase,
            )
        } catch (e: Exception) {
            // Invalid URI format
            return null
        }
    }
}
