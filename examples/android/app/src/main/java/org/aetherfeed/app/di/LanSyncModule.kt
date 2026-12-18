package org.aetherfeed.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.aetherfeed.shared.domain.sync.LanPoolClient
import org.aetherfeed.shared.domain.sync.LanPoolSettings
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LanSyncModule {
    @Provides
    @Singleton
    fun provideLanPoolSettings(): LanPoolSettings = LanPoolSettings()

    @Provides
    @Singleton
    fun provideLanPoolClient(settings: LanPoolSettings): LanPoolClient {
        return LanPoolClient(settings)
    }
}
