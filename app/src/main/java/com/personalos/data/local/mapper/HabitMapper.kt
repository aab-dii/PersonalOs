package com.personalos.data.local.mapper

import com.personalos.data.local.entity.HabitEntity
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.local.entity.HabitTargetHistoryEntity
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name.trim(),
    description = description?.trim()?.ifBlank { null },
    trackingType = HabitTrackingType.valueOf(trackingType),
    frequency = HabitFrequency.valueOf(frequency),
    unit = unit?.trim()?.ifBlank { null },
    lifeDomainId = lifeDomainId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name.trim(),
    description = description?.trim()?.ifBlank { null },
    trackingType = trackingType.name,
    frequency = frequency.name,
    unit = unit?.trim()?.ifBlank { null },
    lifeDomainId = lifeDomainId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun HabitTargetHistoryEntity.toDomain(): HabitTargetHistory = HabitTargetHistory(
    id = id,
    habitId = habitId,
    targetValue = targetValue,
    frequency = HabitFrequency.valueOf(frequency),
    unit = unit?.trim()?.ifBlank { null },
    effectiveFrom = effectiveFrom,
    createdAt = createdAt,
)

fun HabitTargetHistory.toEntity(): HabitTargetHistoryEntity = HabitTargetHistoryEntity(
    id = id,
    habitId = habitId,
    targetValue = targetValue,
    frequency = frequency.name,
    unit = unit?.trim()?.ifBlank { null },
    effectiveFrom = effectiveFrom,
    createdAt = createdAt,
)

fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    id = id,
    habitId = habitId,
    targetHistoryId = targetHistoryId,
    date = date,
    recordedValue = recordedValue,
    isCompleted = isCompleted,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    id = id,
    habitId = habitId,
    targetHistoryId = targetHistoryId,
    date = date,
    recordedValue = recordedValue,
    isCompleted = isCompleted,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)
