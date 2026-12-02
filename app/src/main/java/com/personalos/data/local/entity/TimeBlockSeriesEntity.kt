package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "time_block_series",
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
        Index(value = ["is_active"]),
        Index(value = ["task_id"]),
        Index(value = ["life_domain_id"]),
    ],
)
data class TimeBlockSeriesEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "start_time")
    val startTime: String,
    @ColumnInfo(name = "end_time")
    val endTime: String,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "recurrence_pattern")
    val recurrencePattern: String,
    @ColumnInfo(name = "recurrence_days")
    val recurrenceDays: String? = null,
    @ColumnInfo(name = "anchor_date")
    val anchorDate: String,
    @ColumnInfo(name = "end_date")
    val endDate: String? = null,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,
    @ColumnInfo(name = "excluded_dates")
    val excludedDates: String? = null,
    @ColumnInfo(name = "task_id")
    val taskId: String? = null,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String? = null,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
