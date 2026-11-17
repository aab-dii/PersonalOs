package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils

/**
 * Calendar appointment or fixed occurrence with event semantics (distinct from TimeBlock/Task).
 */
data class Event(
    val id: String,
    val title: String,
    val date: String,
    val startAt: Long,
    val endAt: Long,
    val zoneId: String,
    val status: EventStatus = EventStatus.SCHEDULED,
    val location: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "Event id must not be blank" }
        require(title.isNotBlank()) { "Event title must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(startAt > 0L) { "Event startAt must be positive epoch milliseconds" }
        require(endAt > startAt) { "Event endAt ($endAt) must be strictly after startAt ($startAt)" }
        DateTimeUtils.parseZoneId(zoneId)
        require(updatedAt >= createdAt) {
            "Event updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
    }

    fun cancel(nowMillis: Long): Event {
        if (status == EventStatus.CANCELLED) return this
        return copy(
            status = EventStatus.CANCELLED,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }

    fun reschedule(
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
        newZoneId: String = zoneId,
        nowMillis: Long,
    ): Event = copy(
        date = newDate,
        startAt = newStartAt,
        endAt = newEndAt,
        zoneId = newZoneId,
        status = EventStatus.SCHEDULED,
        updatedAt = maxOf(nowMillis, updatedAt),
    )
}
