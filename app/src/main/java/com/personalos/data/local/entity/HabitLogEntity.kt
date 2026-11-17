package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = HabitTargetHistoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["target_history_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "date"], unique = true),
        Index(value = ["date"]),
        Index(value = ["target_history_id"]),
    ],
)
data class HabitLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "target_history_id")
    val targetHistoryId: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "recorded_value")
    val recordedValue: Double,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
    @ColumnInfo(name = "note")
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
