package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["status", "priority"]),
        Index(value = ["deadline_date"]),
        Index(value = ["is_archived"]),
        Index(value = ["life_domain_id"]),
    ],
)
data class TaskEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "priority")
    val priority: String,
    @ColumnInfo(name = "deadline_date")
    val deadlineDate: String?,
    @ColumnInfo(name = "recurrence_pattern", defaultValue = "NONE")
    val recurrencePattern: String = "NONE",
    @ColumnInfo(name = "recurrence_days")
    val recurrenceDays: String? = null,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String? = null,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
