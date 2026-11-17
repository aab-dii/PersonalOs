package com.personalos.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.entity.TimeBlockEntity

@Database(
    entities = [
        AppMetadataEntity::class,
        TimeBlockEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class PersonalOSDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao

    abstract fun timeBlockDao(): TimeBlockDao

    companion object {
        const val DATABASE_NAME = "personal_os.db"
    }
}
