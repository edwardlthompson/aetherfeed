package org.aetherfeed.app.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.syncDataStore by preferencesDataStore(name = "sync_prefs")

data class SyncConfig(
    val syncProviderId: String = "local-only",
    val webDavEndpoint: String = "",
    val webDavUser: String = "",
    val webDavPass: String = "",
    val googleDriveToken: String = "",
)

class SyncPrefs(private val context: Context) {
    private val idKey = stringPreferencesKey("sync_provider_id")
    private val endpointKey = stringPreferencesKey("webdav_endpoint")
    private val userKey = stringPreferencesKey("webdav_user")
    private val passKey = stringPreferencesKey("webdav_pass")
    private val tokenKey = stringPreferencesKey("google_drive_token")

    suspend fun load(): SyncConfig {
        val prefs = context.syncDataStore.data.first()
        return SyncConfig(
            syncProviderId = prefs[idKey].orEmpty(),
            webDavEndpoint = prefs[endpointKey].orEmpty().trim().trimEnd('/'),
            webDavUser = prefs[userKey].orEmpty(),
            webDavPass = prefs[passKey].orEmpty(),
            googleDriveToken = prefs[tokenKey].orEmpty(),
        )
    }

    suspend fun save(config: SyncConfig) {
        context.syncDataStore.edit { prefs ->
            prefs[idKey] = config.syncProviderId
            prefs[endpointKey] = config.webDavEndpoint.trim().trimEnd('/')
            prefs[userKey] = config.webDavUser
            prefs[passKey] = config.webDavPass
            prefs[tokenKey] = config.googleDriveToken
        }
    }

    fun observe() =
        context.syncDataStore.data.map { prefs ->
            SyncConfig(
                syncProviderId = prefs[idKey].orEmpty(),
                webDavEndpoint = prefs[endpointKey].orEmpty().trim().trimEnd('/'),
                webDavUser = prefs[userKey].orEmpty(),
                webDavPass = prefs[passKey].orEmpty(),
                googleDriveToken = prefs[tokenKey].orEmpty(),
            )
        }
}
