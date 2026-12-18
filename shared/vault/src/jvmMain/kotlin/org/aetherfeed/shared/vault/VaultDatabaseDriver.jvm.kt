package org.aetherfeed.shared.vault

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.sqlite.inmemory.InMemorySqlDriver

actual class VaultDatabaseDriver {
    actual fun createDriver(): SqlDriver {
        // Desktop SQLite with SQLCipher
        // TODO: Implement SQLCipher encryption for desktop
        return InMemorySqlDriver() // placeholder
    }
}