package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator

/**
 * Record of what actually happened, created either automatically when completing a [TimeBlock]
 * or spontaneously by the user without a TimeBlock.
 */
data class ActualActivity(
    val id: String,
    val name: String,
    val date: String,
    val durationMillis: Long,
    val startAt: Long? = null,
    val endAt: Long? = null,
    val zoneId: String,
    val category: String? = null,
    val note: String? = null,
    val timeBlockId: String? = null,
    val taskId: String? = null,
    val lifeDomainId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val durationMinutes: Long
        get() = durationMillis / MILLIS_PER_MINUTE

    init {
        require(id.isNotBlank()) { "ActualActivity id must not be blank" }
        require(name.isNotBlank()) { "ActualActivity name must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(durationMillis > 0L) { "ActualActivity durationMillis must be positive" }
        if (startAt != null) {
            require(startAt > 0L) { "ActualActivity startAt must be positive when provided" }
        }
        if (endAt != null) {
            require(startAt != null && endAt > startAt) {
                "ActualActivity endAt must follow a non-null startAt"
            }
        }
        DateTimeUtils.parseZoneId(zoneId)
        require(updatedAt >= createdAt) {
            "ActualActivity updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
        require(timeBlockId == null || timeBlockId.isNotBlank()) {
            "ActualActivity timeBlockId must not be blank when provided"
        }
        require(taskId == null || taskId.isNotBlank()) {
            "ActualActivity taskId must not be blank when provided"
        }
    }

    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L

        fun spontaneous(
            name: String,
            date: String,
            durationMillis: Long,
            zoneId: String,
            nowMillis: Long,
            startAt: Long? = null,
            endAt: Long? = null,
            category: String? = null,
            note: String? = null,
            taskId: String? = null,
            lifeDomainId: String? = null,
            id: String = IdGenerator.newId(),
        ): ActualActivity = ActualActivity(
            id = id,
            name = name.trim(),
            date = date,
            durationMillis = durationMillis,
            startAt = startAt,
            endAt = endAt,
            zoneId = zoneId,
            category = category?.trim()?.ifBlank { null },
            note = note?.trim()?.ifBlank { null },
            timeBlockId = null,
            taskId = taskId,
            lifeDomainId = lifeDomainId,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
    }
}
