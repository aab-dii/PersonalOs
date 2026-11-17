package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.AppMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetadataDao {
    @Upsert
    suspend fun upsert(entry: AppMetadataEntity)

    @Query("SELECT * FROM app_metadata WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): AppMetadataEntity?

    @Query("SELECT * FROM app_metadata WHERE `key` = :key LIMIT 1")
    fun observeByKey(key: String): Flow<AppMetadataEntity?>

    @Query("DELETE FROM app_metadata WHERE `key` = :key")
    suspend fun deleteByKey(key: String)
}
