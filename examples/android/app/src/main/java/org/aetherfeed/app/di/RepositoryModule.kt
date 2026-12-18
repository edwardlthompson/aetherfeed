package org.aetherfeed.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.aetherfeed.app.data.VaultLibraryRepository
import org.aetherfeed.app.domain.LibraryRepository
import javax.inject.Singleton

/**
 * Binds the SQLDelight VaultLibraryRepository as the primary
 * LibraryRepository implementation. RoomLibraryRepository is kept
 * as a transitional fallback for parity-gate completion.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: VaultLibraryRepository): LibraryRepository
}
