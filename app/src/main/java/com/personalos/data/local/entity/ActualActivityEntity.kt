package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "actual_activities",
    foreignKeys = [
        ForeignKey(
            entity = TimeBlockEntity::class,
            parentColumns = ["id"],
            childColumns = ["time_block_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["date", "created_at"]),
        Index(value = ["time_block_id"], unique = true),
        Index(value = ["task_id"]),
        Index(value = ["life_domain_id"]),
    ],
)
data class ActualActivityEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "duration_millis")
    val durationMillis: Long,
    @ColumnInfo(name = "start_at")
    val startAt: Long?,
    @ColumnInfo(name = "end_at")
    val endAt: Long?,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "category")
    val category: String?,
    @ColumnInfo(name = "note")
    val note: String?,
    @ColumnInfo(name = "time_block_id")
    val timeBlockId: String?,
    @ColumnInfo(name = "task_id")
    val taskId: String?,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
