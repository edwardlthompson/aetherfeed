package org.aetherfeed.shared.vault

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

actual class VaultDatabaseDriver {
    actual fun createDriver(): SqlDriver {
        // iOS native SQLite with SQLCipher (placeholder)
        // TODO: Implement SQLCipher for iOS
        return NativeSqliteDriver(VaultDatabase.Schema, "vault.db")
    }
}