package org.aetherfeed.app.sync

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.aetherfeed.shared.domain.sync.LanPoolClient
import org.aetherfeed.shared.domain.sync.LanPoolSettings

/**
 * Android integration for the LAN pool client.
 */
class LanPoolManager(
    private val context: Context,
    private val settings: LanPoolSettings
) {
    private val client = LanPoolClient(settings)
    private val scope = CoroutineScope(Dispatchers.IO)

    fun performSync(currentState: String, onResult: (String) -> Unit) {
        scope.launch {
            try {
                val result = client.syncPool(currentState)
                onResult(result)
            } catch (e: Exception) {
                Log.e("LanPoolManager", "Sync failed: ${e.message}")
                onResult(currentState)
            }
        }
    }

    fun dispose() {
        client.close()
    }
}
