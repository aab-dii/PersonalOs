package com.personalos.data.local.mapper

import com.personalos.data.local.entity.TimeBlockSeriesEntity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TimeBlockSeries

fun TimeBlockSeriesEntity.toDomain(): TimeBlockSeries = TimeBlockSeries(
    id = id,
    title = title.trim(),
    startTime = startTime,
    endTime = endTime,
    zoneId = zoneId,
    recurrencePattern = runCatching { RecurrencePattern.valueOf(recurrencePattern) }
        .getOrDefault(RecurrencePattern.NONE),
    recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
    anchorDate = anchorDate,
    endDate = endDate?.trim()?.ifBlank { null },
    isActive = isActive,
    excludedDates = TimeBlockSeries.parseExcludedDates(excludedDates),
    taskId = taskId,
    lifeDomainId = lifeDomainId,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun TimeBlockSeries.toEntity(): TimeBlockSeriesEntity = TimeBlockSeriesEntity(
    id = id,
    title = title.trim(),
    startTime = startTime,
    endTime = endTime,
    zoneId = zoneId,
    recurrencePattern = recurrencePattern.name,
    recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
    anchorDate = anchorDate,
    endDate = endDate?.trim()?.ifBlank { null },
    isActive = isActive,
    excludedDates = TimeBlockSeries.formatExcludedDates(excludedDates),
    taskId = taskId,
    lifeDomainId = lifeDomainId,
    note = note?.trim()?.ifBlank { null },
    createdAt = createdAt,
    updatedAt = updatedAt,
)
