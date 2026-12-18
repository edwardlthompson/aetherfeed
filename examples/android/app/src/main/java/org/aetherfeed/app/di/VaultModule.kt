package org.aetherfeed.app.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.aetherfeed.shared.vault.VaultDao
import org.aetherfeed.shared.vault.VaultDatabase
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Provides SQLDelight VaultDatabase + VaultDao for the vault cutover.
 * Initial implementation uses plain SQLite; SQLCipher encryption to be added
 * in a follow-up sprint.
 */
@Module
@InstallIn(SingletonComponent::class)
object VaultModule {

    @Provides
    @Singleton
    fun provideSqlDelightDriver(
        @ApplicationContext context: Context,
    ): SqlDriver {
        return AndroidSqliteDriver(
            VaultDatabase.Schema,
            context,
            "vault.db",
        )
    }

    @Provides
    @Singleton
    fun provideSqlDelightVault(driver: SqlDriver): VaultDatabase {
        return VaultDatabase(driver)
    }

    @Provides
    @Singleton
    fun provideVaultDao(database: VaultDatabase): VaultDao {
        return VaultDao(database)
    }

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
