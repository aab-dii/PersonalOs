package com.personalos.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.P3GrowthDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.dao.TimeBlockSeriesDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.database.PersonalOSMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun providePersonalOSDatabase(
        @ApplicationContext context: Context,
    ): PersonalOSDatabase {
        return Room.databaseBuilder(
            context,
            PersonalOSDatabase::class.java,
            PersonalOSDatabase.DATABASE_NAME,
        )
            .addMigrations(
                PersonalOSMigrations.MIGRATION_1_2,
                PersonalOSMigrations.MIGRATION_2_3,
                PersonalOSMigrations.MIGRATION_3_4,
                PersonalOSMigrations.MIGRATION_4_5,
                PersonalOSMigrations.MIGRATION_5_6,
                PersonalOSMigrations.MIGRATION_6_7,
                PersonalOSMigrations.MIGRATION_7_8,
                PersonalOSMigrations.MIGRATION_8_9,
                PersonalOSMigrations.MIGRATION_9_10,
            )
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                },
            )
            .build()
    }

    @Provides
    fun provideAppMetadataDao(database: PersonalOSDatabase): AppMetadataDao =
        database.appMetadataDao()

    @Provides
    fun provideTimeBlockDao(database: PersonalOSDatabase): TimeBlockDao =
        database.timeBlockDao()

    @Provides
    fun provideTimeBlockSeriesDao(database: PersonalOSDatabase): TimeBlockSeriesDao =
        database.timeBlockSeriesDao()

    @Provides
    fun provideEventDao(database: PersonalOSDatabase): EventDao =
        database.eventDao()

    @Provides
    fun provideActualActivityDao(database: PersonalOSDatabase): ActualActivityDao =
        database.actualActivityDao()

    @Provides
    fun provideHabitDao(database: PersonalOSDatabase): HabitDao =
        database.habitDao()

    @Provides
    fun provideTaskDao(database: PersonalOSDatabase): TaskDao =
        database.taskDao()

    @Provides
    fun provideP3GrowthDao(database: PersonalOSDatabase): P3GrowthDao =
        database.p3GrowthDao()
}
