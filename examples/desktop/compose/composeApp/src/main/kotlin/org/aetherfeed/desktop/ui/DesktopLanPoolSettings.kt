package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.aetherfeed.desktop.sync.LanHubHost
import org.aetherfeed.desktop.ui.theme.SpacingMd

/** Home LAN pool controls: hub URL + passphrase drafts, save, and manual sync. */
@Composable
internal fun DesktopLanPoolSettings(
    lanHubUrl: String,
    lanPassphrase: String,
    lanPoolStatus: String,
    lanHub: LanHubHost,
    onLanSave: (hubUrl: String, passphrase: String) -> Unit,
    onLanSync: () -> Unit,
) {
    var hubDraft by remember(lanHubUrl) { mutableStateOf(lanHubUrl) }
    var passDraft by remember(lanPassphrase) { mutableStateOf(lanPassphrase) }
    Text("Home LAN pool", style = MaterialTheme.typography.titleSmall)
    Text(
        "Host encrypted subscription pool on this device (port ${lanHub.status().port}).",
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedTextField(
        value = hubDraft,
        onValueChange = { hubDraft = it },
        label = { Text("Hub URL") },
        singleLine = true,
    )
    OutlinedTextField(
        value = passDraft,
        onValueChange = { passDraft = it },
        label = { Text("Shared passphrase") },
        singleLine = true,
    )
    Text(
        lanPoolStatus.ifBlank { "LAN pool idle." },
        style = MaterialTheme.typography.bodySmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(SpacingMd)) {
        OutlinedButton(onClick = { onLanSave(hubDraft, passDraft) }) { Text("Save LAN settings") }
        Button(onClick = onLanSync) { Text("Sync now") }
    }
}
