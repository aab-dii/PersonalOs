package com.personalos.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.P3GrowthDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.dao.TimeBlockSeriesDao
import com.personalos.data.local.entity.ActualActivityEntity
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.entity.EventEntity
import com.personalos.data.local.entity.GoalEntity
import com.personalos.data.local.entity.HabitEntity
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.local.entity.HabitTargetHistoryEntity
import com.personalos.data.local.entity.JournalEntryEntity
import com.personalos.data.local.entity.LearningItemEntity
import com.personalos.data.local.entity.LifeDomainEntity
import com.personalos.data.local.entity.MilestoneEntity
import com.personalos.data.local.entity.PersonalValueEntity
import com.personalos.data.local.entity.ReflectionEntryEntity
import com.personalos.data.local.entity.SkillCompetencyEntity
import com.personalos.data.local.entity.TaskEntity
import com.personalos.data.local.entity.TimeBlockEntity
import com.personalos.data.local.entity.TimeBlockSeriesEntity

@Database(
    entities = [
        AppMetadataEntity::class,
        TimeBlockEntity::class,
        TimeBlockSeriesEntity::class,
        EventEntity::class,
        ActualActivityEntity::class,
        HabitEntity::class,
        HabitTargetHistoryEntity::class,
        HabitLogEntity::class,
        TaskEntity::class,
        LifeDomainEntity::class,
        PersonalValueEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        JournalEntryEntity::class,
        ReflectionEntryEntity::class,
        LearningItemEntity::class,
        SkillCompetencyEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
abstract class PersonalOSDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao

    abstract fun timeBlockDao(): TimeBlockDao

    abstract fun timeBlockSeriesDao(): TimeBlockSeriesDao

    abstract fun eventDao(): EventDao

    abstract fun actualActivityDao(): ActualActivityDao

    abstract fun habitDao(): HabitDao

    abstract fun taskDao(): TaskDao

    abstract fun p3GrowthDao(): P3GrowthDao

    companion object {
        const val DATABASE_NAME = "personal_os.db"
    }
}
