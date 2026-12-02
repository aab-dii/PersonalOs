package com.personalos.data.local.mapper

import com.personalos.data.local.entity.TaskEntity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title.trim(),
    description = description?.trim()?.ifBlank { null },
    status = TaskStatus.valueOf(status),
    priority = TaskPriority.valueOf(priority),
    deadlineDate = deadlineDate,
    recurrencePattern = runCatching { RecurrencePattern.valueOf(recurrencePattern) }
        .getOrDefault(RecurrencePattern.NONE),
    recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
    lifeDomainId = lifeDomainId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title.trim(),
    description = description?.trim()?.ifBlank { null },
    status = status.name,
    priority = priority.name,
    deadlineDate = deadlineDate,
    recurrencePattern = recurrencePattern.name,
    recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
    lifeDomainId = lifeDomainId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
