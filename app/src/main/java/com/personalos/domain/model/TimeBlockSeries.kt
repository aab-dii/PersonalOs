package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class TimeBlockSeries(
    val id: String,
    val title: String,
    val startTime: String,
    val endTime: String,
    val zoneId: String,
    val recurrencePattern: RecurrencePattern,
    val recurrenceDays: String? = null,
    val anchorDate: String,
    val endDate: String? = null,
    val isActive: Boolean = true,
    val excludedDates: Set<String> = emptySet(),
    val taskId: String? = null,
    val lifeDomainId: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "TimeBlockSeries id must not be blank" }
        require(title.isNotBlank()) { "TimeBlockSeries title must not be blank" }
        val startLocal = LocalTime.parse(startTime.trim(), HM_FORMATTER)
        val endLocal = LocalTime.parse(endTime.trim(), HM_FORMATTER)
        require(endLocal.isAfter(startLocal)) {
            "TimeBlockSeries endTime ($endTime) must be after startTime ($startTime)"
        }
        DateTimeUtils.parseZoneId(zoneId)
        DateTimeUtils.parseIsoDate(anchorDate)
        if (endDate != null) {
            DateTimeUtils.parseIsoDate(endDate)
        }
        if (recurrenceDays != null) {
            RecurrencePattern.parseRecurrenceDays(recurrenceDays)
        }
        excludedDates.forEach { DateTimeUtils.parseIsoDate(it) }
        require(updatedAt >= createdAt) {
            "TimeBlockSeries updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
    }

    companion object {
        private val HM_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun parseExcludedDates(raw: String?): Set<String> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(',')
                .mapNotNull { token -> token.trim().ifBlank { null } }
                .onEach { DateTimeUtils.parseIsoDate(it) }
                .toSortedSet()
        }

        fun formatExcludedDates(dates: Set<String>): String? {
            if (dates.isEmpty()) return null
            return dates.map { it.trim() }
                .filter { it.isNotEmpty() }
                .onEach { DateTimeUtils.parseIsoDate(it) }
                .toSortedSet()
                .joinToString(",")
                .ifBlank { null }
        }
    }
}
