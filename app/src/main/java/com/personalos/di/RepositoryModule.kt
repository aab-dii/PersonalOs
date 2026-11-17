package com.personalos.di

import com.personalos.data.repository.TimeBlockRepositoryImpl
import com.personalos.domain.repository.TimeBlockRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTimeBlockRepository(impl: TimeBlockRepositoryImpl): TimeBlockRepository
}
