package com.personalos.data.local.mapper

import com.personalos.data.local.entity.TimeBlockEntity
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus

fun TimeBlockEntity.toDomain(): TimeBlock = TimeBlock(
    id = id,
    title = title.trim(),
    date = date,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    status = TimeBlockStatus.valueOf(status),
    taskId = taskId,
    habitId = habitId,
    lifeDomainId = lifeDomainId,
    seriesId = seriesId,
    seriesOccurrenceDate = seriesOccurrenceDate,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun TimeBlock.toEntity(): TimeBlockEntity = TimeBlockEntity(
    id = id,
    title = title.trim(),
    date = date,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    status = status.name,
    taskId = taskId,
    habitId = habitId,
    lifeDomainId = lifeDomainId,
    seriesId = seriesId,
    seriesOccurrenceDate = seriesOccurrenceDate,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)
