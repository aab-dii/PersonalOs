package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_target_history",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "effective_from", "created_at"]),
    ],
)
data class HabitTargetHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "target_value")
    val targetValue: Double,
    @ColumnInfo(name = "frequency")
    val frequency: String,
    @ColumnInfo(name = "unit")
    val unit: String?,
    @ColumnInfo(name = "effective_from")
    val effectiveFrom: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
