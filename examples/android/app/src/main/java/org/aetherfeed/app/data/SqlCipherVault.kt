package org.aetherfeed.app.data

import android.content.Context
import androidx.room.Room
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.aetherfeed.app.data.local.VaultDatabase

/**
 * Opens the Room library behind SQLCipher (ADR-0002).
 * Unit tests may use [openInMemory] without native SQLCipher.
 */
class SqlCipherVault(
    private val databaseName: String = "aetherfeed-vault.db",
) {
    @Volatile
    private var database: VaultDatabase? = null

    fun privateDatabaseName(): String = databaseName

    fun isWorldReadable(): Boolean = false

    fun open(context: Context, passphrase: ByteArray): VaultDatabase {
        database?.let { return it }
        System.loadLibrary("sqlcipher")
        val factory = SupportOpenHelperFactory(passphrase)
        val db =
            Room.databaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
                databaseName,
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        database = db
        return db
    }

    fun openInMemory(context: Context): VaultDatabase {
        database?.let { return it }
        val db =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
            )
                .allowMainThreadQueries()
                .build()
        database = db
        return db
    }

    fun isOpen(): Boolean = database != null

    private companion object {
        val MIGRATION_1_2 =
            object : androidx.room.migration.Migration(1, 2) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE articles ADD COLUMN imageUrl TEXT")
                }
            }
    }

    fun close() {
        database?.close()
        database = null
    }
}
