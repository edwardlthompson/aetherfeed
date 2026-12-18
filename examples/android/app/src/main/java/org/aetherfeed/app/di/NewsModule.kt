package org.aetherfeed.app.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.aetherfeed.app.news.DefaultNewsRepository
import org.aetherfeed.app.news.NewsRepository
import org.aetherfeed.shared.domain.JdkNewsHttpClient
import org.aetherfeed.shared.domain.NewsHttpClient
import org.aetherfeed.shared.domain.NewsFetchBudget
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NewsModule {

    @Provides
    @Singleton
    fun provideNewsHttpClient(): NewsHttpClient {
        return JdkNewsHttpClient(NewsFetchBudget())
    }

    @Provides
    @Singleton
    fun provideNewsRepository(
        library: org.aetherfeed.app.domain.LibraryRepository,
        httpClient: NewsHttpClient,
    ): NewsRepository {
        return DefaultNewsRepository(library, httpClient)
    }
}
