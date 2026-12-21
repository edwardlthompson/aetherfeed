package org.aetherfeed.shared.vault

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

/**
 * Driver factory for the shared vault.
 *
 * This module compiles as a plain JVM target, so there is no expect/actual:
 * one concrete factory creates the driver the platform needs. Android and iOS
 * applications build their own driver from [VaultDatabase.Schema] (Android
 * uses `AndroidSqliteDriver`, iOS uses `NativeSqliteDriver`) and pass it to
 * the same [VaultDao].
 */
object VaultDatabaseDriver {

    /** In-memory driver for unit tests. */
    fun inMemory(): SqlDriver {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        VaultDatabase.Schema.create(driver)
        return driver
    }

    /** SQLite file-backed driver (desktop). Creates the schema on first run. */
    fun file(path: String): SqlDriver {
        val url = "jdbc:sqlite:$path"
        val driver = JdbcSqliteDriver(url)
        VaultDatabase.Schema.create(driver)
        return driver
    }

    /** Convenience: vault DB over an in-memory driver, ready for tests. */
    fun inMemoryDatabase(): VaultDatabase = VaultDatabase(inMemory())
    
    /** Encrypted driver stub (returns plain SQLite until SQLCipher module is added). 
     * [GAP] See GAPS.md §1 for vault encryption path.
     */
    fun encrypted(passphrase: String): SqlDriver {
        return VaultEncryptedDriver("aetherfeed_vault.db", passphrase.toByteArray(Charsets.UTF_8))
    }
}
