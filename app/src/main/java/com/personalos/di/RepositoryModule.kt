package com.personalos.di

import com.personalos.core.common.SystemTimeProvider
import com.personalos.core.common.TimeProvider
import com.personalos.data.repository.ActualActivityRepositoryImpl
import com.personalos.data.repository.BackupRestoreRepositoryImpl
import com.personalos.data.repository.EventRepositoryImpl
import com.personalos.data.repository.HabitRepositoryImpl
import com.personalos.data.repository.P3GrowthRepositoryImpl
import com.personalos.data.repository.TaskRepositoryImpl
import com.personalos.data.repository.TemplateImportRepositoryImpl
import com.personalos.data.repository.TimeBlockRepositoryImpl
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.HabitRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TemplateImportRepository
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

    @Binds
    @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds
    @Singleton
    abstract fun bindActualActivityRepository(
        impl: ActualActivityRepositoryImpl,
    ): ActualActivityRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(impl: HabitRepositoryImpl): HabitRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider

    @Binds
    @Singleton
    abstract fun bindBackupRestoreRepository(
        impl: BackupRestoreRepositoryImpl,
    ): BackupRestoreRepository

    @Binds
    @Singleton
    abstract fun bindTemplateImportRepository(
        impl: TemplateImportRepositoryImpl,
    ): TemplateImportRepository

    @Binds
    @Singleton
    abstract fun bindP3GrowthRepository(
        impl: P3GrowthRepositoryImpl,
    ): P3GrowthRepository
}
