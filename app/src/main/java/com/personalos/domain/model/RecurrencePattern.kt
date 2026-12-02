package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate

enum class RecurrencePattern(val displayLabel: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly"),
    CUSTOM_DAYS("Custom"),
    EVERY_4_WEEKS("4 Weeks"),
    EVERY_8_WEEKS("8 Weeks"),
    ;

    fun expandTimeBlockDates(
        baseIsoDate: String,
        occurrences: Int? = null,
        recurrenceDays: String? = null,
    ): List<String> {
        val start = DateTimeUtils.parseIsoDate(baseIsoDate)
        return when (this) {
            NONE -> {
                val count = (occurrences ?: 1).coerceAtLeast(1)
                (0 until count).map { offset ->
                    DateTimeUtils.toIsoDate(start.plusDays(offset.toLong()))
                }
            }
            DAILY -> {
                val count = (occurrences ?: DEFAULT_DAILY_COUNT).coerceAtLeast(1)
                (0 until count).map { offset ->
                    DateTimeUtils.toIsoDate(start.plusDays(offset.toLong()))
                }
            }
            WEEKDAYS -> {
                val count = (occurrences ?: DEFAULT_WEEKDAY_COUNT).coerceAtLeast(1)
                val result = ArrayList<String>(count)
                var cursor = start
                while (result.size < count) {
                    if (cursor.isWeekday()) {
                        result += DateTimeUtils.toIsoDate(cursor)
                    }
                    cursor = cursor.plusDays(1)
                }
                result
            }
            WEEKLY -> {
                val count = (occurrences ?: DEFAULT_WEEKLY_COUNT).coerceAtLeast(1)
                (0 until count).map { offset ->
                    DateTimeUtils.toIsoDate(start.plusWeeks(offset.toLong()))
                }
            }
            CUSTOM_DAYS -> {
                val selectedDays = parseRecurrenceDays(recurrenceDays)
                if (selectedDays.isEmpty()) return emptyList()
                val tokens = selectedDays.map { toCanonicalToken(it) }
                expandDaysOfWeek(
                    baseIsoDate = baseIsoDate,
                    daysOfWeek = tokens,
                    repeatCount = occurrences ?: (selectedDays.size * DEFAULT_CUSTOM_WEEKS).coerceAtLeast(selectedDays.size),
                )
            }
            EVERY_4_WEEKS -> {
                val count = (occurrences ?: DEFAULT_MULTI_WEEK_COUNT).coerceAtLeast(1)
                (0 until count).map { offset ->
                    DateTimeUtils.toIsoDate(start.plusWeeks(offset.toLong() * 4L))
                }
            }
            EVERY_8_WEEKS -> {
                val count = (occurrences ?: DEFAULT_MULTI_WEEK_COUNT).coerceAtLeast(1)
                (0 until count).map { offset ->
                    DateTimeUtils.toIsoDate(start.plusWeeks(offset.toLong() * 8L))
                }
            }
        }
    }

    fun nextTaskOccurrenceDate(
        currentIsoDate: String,
        recurrenceDays: String? = null,
    ): String? {
        val base = DateTimeUtils.parseIsoDate(currentIsoDate)
        return when (this) {
            NONE -> null
            DAILY -> DateTimeUtils.toIsoDate(base.plusDays(1))
            WEEKDAYS -> {
                var cursor = base.plusDays(1)
                while (!cursor.isWeekday()) {
                    cursor = cursor.plusDays(1)
                }
                DateTimeUtils.toIsoDate(cursor)
            }
            WEEKLY -> DateTimeUtils.toIsoDate(base.plusWeeks(1))
            CUSTOM_DAYS -> {
                val selectedDays = parseRecurrenceDays(recurrenceDays)
                if (selectedDays.isEmpty()) return null
                var cursor = base.plusDays(1)
                for (step in 1..7) {
                    if (cursor.dayOfWeek in selectedDays) {
                        return DateTimeUtils.toIsoDate(cursor)
                    }
                    cursor = cursor.plusDays(1)
                }
                null
            }
            EVERY_4_WEEKS -> DateTimeUtils.toIsoDate(base.plusWeeks(4L))
            EVERY_8_WEEKS -> DateTimeUtils.toIsoDate(base.plusWeeks(8L))
        }
    }

    companion object {
        private const val DEFAULT_DAILY_COUNT = 7
        private const val DEFAULT_WEEKDAY_COUNT = 5
        private const val DEFAULT_WEEKLY_COUNT = 4
        private const val DEFAULT_CUSTOM_WEEKS = 2
        private const val DEFAULT_MULTI_WEEK_COUNT = 4

        val CANONICAL_WEEK_ORDER: List<DayOfWeek> = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )

        fun toCanonicalToken(day: DayOfWeek): String = when (day) {
            DayOfWeek.MONDAY -> "MON"
            DayOfWeek.TUESDAY -> "TUE"
            DayOfWeek.WEDNESDAY -> "WED"
            DayOfWeek.THURSDAY -> "THU"
            DayOfWeek.FRIDAY -> "FRI"
            DayOfWeek.SATURDAY -> "SAT"
            DayOfWeek.SUNDAY -> "SUN"
        }

        fun formatRecurrenceDays(days: Collection<DayOfWeek>): String? {
            if (days.isEmpty()) return null
            val daySet = days.toSet()
            return CANONICAL_WEEK_ORDER
                .filter { it in daySet }
                .joinToString(",") { toCanonicalToken(it) }
        }

        fun parseRecurrenceDays(raw: String?): Set<DayOfWeek> {
            if (raw.isNullOrBlank()) return emptySet()
            val seen = LinkedHashSet<DayOfWeek>()
            val tokens = raw.split(',')
            for (token in tokens) {
                val trimmed = token.trim()
                require(trimmed.isNotEmpty()) { "Recurrence days must not contain empty tokens" }
                val day = parseDayOfWeek(trimmed)
                require(seen.add(day)) { "Duplicate day of week '$trimmed' in recurrence days" }
            }
            return CANONICAL_WEEK_ORDER.filterTo(LinkedHashSet()) { it in seen }
        }

        fun normalizeRecurrenceDays(raw: String?): String? =
            formatRecurrenceDays(parseRecurrenceDays(raw))

        fun parseDayOfWeek(token: String): DayOfWeek = when (token.trim().uppercase()) {
            "MON", "MONDAY" -> DayOfWeek.MONDAY
            "TUE", "TUESDAY" -> DayOfWeek.TUESDAY
            "WED", "WEDNESDAY" -> DayOfWeek.WEDNESDAY
            "THU", "THURSDAY" -> DayOfWeek.THURSDAY
            "FRI", "FRIDAY" -> DayOfWeek.FRIDAY
            "SAT", "SATURDAY" -> DayOfWeek.SATURDAY
            "SUN", "SUNDAY" -> DayOfWeek.SUNDAY
            else -> throw IllegalArgumentException("Unsupported day of week '$token'")
        }

        fun expandDaysOfWeek(
            baseIsoDate: String,
            daysOfWeek: List<String>,
            repeatCount: Int? = null,
        ): List<String> {
            val targetDays = daysOfWeek.mapTo(LinkedHashSet()) { parseDayOfWeek(it) }
            if (targetDays.isEmpty()) return emptyList()
            val start = DateTimeUtils.parseIsoDate(baseIsoDate)
            if (repeatCount == null) {
                return (0 until 7).mapNotNull { offset ->
                    val candidate = start.plusDays(offset.toLong())
                    if (candidate.dayOfWeek in targetDays) DateTimeUtils.toIsoDate(candidate) else null
                }
            }
            val count = repeatCount.coerceAtLeast(1)
            val result = ArrayList<String>(count)
            var cursor = start
            var steps = 0
            while (result.size < count && steps < 366 * 7) {
                if (cursor.dayOfWeek in targetDays) {
                    result += DateTimeUtils.toIsoDate(cursor)
                }
                cursor = cursor.plusDays(1)
                steps++
            }
            return result
        }

        private fun LocalDate.isWeekday(): Boolean =
            dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY
    }
}
