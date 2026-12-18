package org.aetherfeed.shared.vault

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import net.zetetic.database.sqlcipher.SQLiteDatabase

actual class VaultDatabaseDriver(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        // SQLCipher encrypted database
        val schema = VaultDatabase.Schema
        val passphrase = VaultKeychain.getDatabasePassphrase(context)
        return AndroidSqliteDriver(
            schema,
            context,
            "vault.db",
            callback = object : AndroidSqliteDriver.Callback(schema) {
                override fun onCreate(db: SQLiteDatabase) {
                    SQLiteDatabase.loadLibs(context)
                    db.execSQL("PRAGMA key = '$passphrase'")
                }

                override fun onOpen(db: SQLiteDatabase) {
                    db.execSQL("PRAGMA key = '$passphrase'")
                }

                override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    SQLiteDatabase.loadLibs(context)
                    db.execSQL("PRAGMA key = '$passphrase'")
                    super.onUpgrade(db, oldVersion, newVersion)
                }
            }
        )
    }
}