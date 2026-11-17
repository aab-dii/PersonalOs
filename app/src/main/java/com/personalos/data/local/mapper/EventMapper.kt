package com.personalos.data.local.mapper

import com.personalos.data.local.entity.EventEntity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus

fun EventEntity.toDomain(): Event = Event(
    id = id,
    title = title.trim(),
    date = date,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    status = EventStatus.valueOf(status),
    location = location?.trim()?.ifBlank { null },
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Event.toEntity(): EventEntity = EventEntity(
    id = id,
    title = title.trim(),
    date = date,
    startAt = startAt,
    endAt = endAt,
    zoneId = zoneId,
    status = status.name,
    location = location?.trim()?.ifBlank { null },
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)
