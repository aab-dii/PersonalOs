package com.personalos.data.local.mapper

import com.personalos.data.local.entity.ActualActivityEntity
import com.personalos.domain.model.ActualActivity

fun ActualActivityEntity.toDomain(): ActualActivity = ActualActivity(
    id = id,
    name = name.trim(),
    date = date,
    durationMillis = durationMillis,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    category = category?.trim()?.ifBlank { null },
    note = note?.trim()?.ifBlank { null },
    timeBlockId = timeBlockId,
    taskId = taskId,
    lifeDomainId = lifeDomainId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ActualActivity.toEntity(): ActualActivityEntity = ActualActivityEntity(
    id = id,
    name = name.trim(),
    date = date,
    durationMillis = durationMillis,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    category = category?.trim()?.ifBlank { null },
    note = note?.trim()?.ifBlank { null },
    timeBlockId = timeBlockId,
    taskId = taskId,
    lifeDomainId = lifeDomainId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
