package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils

/**
 * Actionable item (not itself a time allocation). A Task may have zero, one, or many
 * linked [TimeBlock]s (TD-008).
 */
data class Task(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: TaskStatus = TaskStatus.NOT_STARTED,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val deadlineDate: String? = null,
    val recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
    val recurrenceDays: String? = null,
    val lifeDomainId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "Task id must not be blank" }
        require(title.isNotBlank()) { "Task title must not be blank" }
        if (deadlineDate != null) {
            DateTimeUtils.parseIsoDate(deadlineDate)
        }
        if (recurrenceDays != null) {
            RecurrencePattern.parseRecurrenceDays(recurrenceDays)
        }
        require(updatedAt >= createdAt) {
            "Task updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
        if (isArchived) {
            require(archivedAt != null && archivedAt >= createdAt) {
                "Archived Task requires valid archivedAt timestamp"
            }
        }
    }

    fun updateStatus(
        target: TaskStatus,
        nowMillis: Long,
    ): Task {
        if (status == target) return this
        return copy(
            status = target,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }

    fun nextRecurringInstance(
        newId: String,
        fallbackBaseIsoDate: String,
        nowMillis: Long,
    ): Task? {
        if (recurrencePattern == RecurrencePattern.NONE) return null
        val baseDate = deadlineDate ?: fallbackBaseIsoDate
        val nextDeadline = recurrencePattern.nextTaskOccurrenceDate(
            currentIsoDate = baseDate,
            recurrenceDays = recurrenceDays,
        ) ?: return null
        val timestamp = maxOf(nowMillis, updatedAt)
        return Task(
            id = newId,
            title = title,
            description = description,
            status = TaskStatus.NOT_STARTED,
            priority = priority,
            deadlineDate = nextDeadline,
            recurrencePattern = recurrencePattern,
            recurrenceDays = recurrenceDays,
            lifeDomainId = lifeDomainId,
            createdAt = timestamp,
            updatedAt = timestamp,
        )
    }

    fun archive(nowMillis: Long): Task {
        if (isArchived) return this
        val timestamp = maxOf(nowMillis, updatedAt)
        return copy(
            isArchived = true,
            archivedAt = timestamp,
            updatedAt = timestamp,
        )
    }

    fun unarchive(nowMillis: Long): Task {
        if (!isArchived) return this
        return copy(
            isArchived = false,
            archivedAt = null,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }
}
