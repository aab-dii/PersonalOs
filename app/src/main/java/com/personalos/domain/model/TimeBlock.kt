package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils

/**
 * Planned allocation of time for an activity. A TimeBlock represents intent, not proof
 * that an activity happened, and may optionally link to at most one Task (TD-008).
 */
data class TimeBlock(
    val id: String,
    val title: String,
    val date: String,
    val startAt: Long,
    val endAt: Long,
    val zoneId: String,
    val status: TimeBlockStatus = TimeBlockStatus.PLANNED,
    val taskId: String? = null,
    val habitId: String? = null,
    val lifeDomainId: String? = null,
    val seriesId: String? = null,
    val seriesOccurrenceDate: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val durationMillis: Long
        get() = endAt - startAt

    val durationMinutes: Long
        get() = durationMillis / MILLIS_PER_MINUTE

    init {
        require(id.isNotBlank()) { "TimeBlock id must not be blank" }
        require(title.isNotBlank()) { "TimeBlock title must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(startAt > 0L) { "TimeBlock startAt must be positive epoch milliseconds" }
        require(endAt > startAt) { "TimeBlock endAt ($endAt) must be strictly after startAt ($startAt)" }
        DateTimeUtils.parseZoneId(zoneId)
        require(updatedAt >= createdAt) {
            "TimeBlock updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
        require(taskId == null || taskId.isNotBlank()) {
            "TimeBlock taskId must not be blank when provided"
        }
        require(habitId == null || habitId.isNotBlank()) {
            "TimeBlock habitId must not be blank when provided"
        }
        require(lifeDomainId == null || lifeDomainId.isNotBlank()) {
            "TimeBlock lifeDomainId must not be blank when provided"
        }
        require(seriesId == null || seriesId.isNotBlank()) {
            "TimeBlock seriesId must not be blank when provided"
        }
        if (seriesOccurrenceDate != null) {
            DateTimeUtils.parseIsoDate(seriesOccurrenceDate)
        }
    }

    fun markCompleted(nowMillis: Long): TimeBlock = transitionStatus(
        target = TimeBlockStatus.COMPLETED,
        disallowedFrom = TimeBlockStatus.CANCELLED,
        errorMessage = "Cancelled TimeBlock must be rescheduled before completion",
        nowMillis = nowMillis,
    )

    fun markSkipped(nowMillis: Long): TimeBlock = transitionStatus(
        target = TimeBlockStatus.SKIPPED,
        disallowedFrom = TimeBlockStatus.COMPLETED,
        errorMessage = "Completed TimeBlock cannot be marked skipped",
        nowMillis = nowMillis,
    )

    fun markCancelled(nowMillis: Long): TimeBlock = transitionStatus(
        target = TimeBlockStatus.CANCELLED,
        disallowedFrom = TimeBlockStatus.COMPLETED,
        errorMessage = "Completed TimeBlock cannot be cancelled",
        nowMillis = nowMillis,
    )

    fun reschedule(
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
        newZoneId: String = zoneId,
        nowMillis: Long,
    ): TimeBlock {
        check(status != TimeBlockStatus.COMPLETED) {
            "Completed TimeBlock cannot be rescheduled"
        }
        return copy(
            date = newDate,
            startAt = newStartAt,
            endAt = newEndAt,
            zoneId = newZoneId,
            status = TimeBlockStatus.PLANNED,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }

    private fun transitionStatus(
        target: TimeBlockStatus,
        disallowedFrom: TimeBlockStatus,
        errorMessage: String,
        nowMillis: Long,
    ): TimeBlock {
        if (status == target) return this
        check(status != disallowedFrom) { errorMessage }
        return copy(
            status = target,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
