package com.personalos.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.entity.ActualActivityEntity
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.entity.EventEntity
import com.personalos.data.local.entity.HabitEntity
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.local.entity.HabitTargetHistoryEntity
import com.personalos.data.local.entity.TaskEntity
import com.personalos.data.local.entity.TimeBlockEntity

@Database(
    entities = [
        AppMetadataEntity::class,
        TimeBlockEntity::class,
        EventEntity::class,
        ActualActivityEntity::class,
        HabitEntity::class,
        HabitTargetHistoryEntity::class,
        HabitLogEntity::class,
        TaskEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class PersonalOSDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao

    abstract fun timeBlockDao(): TimeBlockDao

    abstract fun eventDao(): EventDao

    abstract fun actualActivityDao(): ActualActivityDao

    abstract fun habitDao(): HabitDao

    abstract fun taskDao(): TaskDao

    companion object {
        const val DATABASE_NAME = "personal_os.db"
    }
}
