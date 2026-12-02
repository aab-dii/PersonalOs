package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "time_blocks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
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
        Index(value = ["date", "start_at"]),
        Index(value = ["status"]),
        Index(value = ["task_id"]),
        Index(value = ["habit_id"]),
        Index(value = ["life_domain_id"]),
        Index(value = ["series_id"]),
        Index(value = ["series_id", "series_occurrence_date"], unique = true),
    ],
)
data class TimeBlockEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "start_at")
    val startAt: Long,
    @ColumnInfo(name = "end_at")
    val endAt: Long,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "task_id")
    val taskId: String?,
    @ColumnInfo(name = "habit_id")
    val habitId: String?,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String? = null,
    @ColumnInfo(name = "series_id")
    val seriesId: String? = null,
    @ColumnInfo(name = "series_occurrence_date")
    val seriesOccurrenceDate: String? = null,
    @ColumnInfo(name = "note")
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
