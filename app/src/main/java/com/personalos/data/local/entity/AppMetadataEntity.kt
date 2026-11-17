package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Internal P0 foundation table used solely to verify Room initialization and schema export
 * before P1 domain entities are introduced (TD-017). Not exposed to the domain or UI layers.
 */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey
    val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
