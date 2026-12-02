package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RecurrencePatternTest {

    @Test
    fun parseAndFormatRecurrenceDays_normalizesOrderAndRejectsDuplicatesOrInvalidTokens() {
        val parsed = RecurrencePattern.parseRecurrenceDays("fri, MON, wed")
        assertEquals(
            listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            parsed.toList(),
        )
        assertEquals("MON,WED,FRI", RecurrencePattern.formatRecurrenceDays(parsed))
        assertEquals("MON,WED,FRI", RecurrencePattern.normalizeRecurrenceDays("fri, monday, wed"))

        assertTrue(RecurrencePattern.parseRecurrenceDays(null).isEmpty())
        assertTrue(RecurrencePattern.parseRecurrenceDays("   ").isEmpty())
        assertNull(RecurrencePattern.normalizeRecurrenceDays(""))

        assertThrows(IllegalArgumentException::class.java) {
            RecurrencePattern.parseRecurrenceDays("MON,MON")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecurrencePattern.parseRecurrenceDays("MON,MONDAY")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecurrencePattern.parseRecurrenceDays("MON,FUND,FRI")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecurrencePattern.parseRecurrenceDays("MON,,FRI")
        }
    }

    @Test
    fun expandTimeBlockDates_handlesCustomDaysStartingDateInclusionAndEmptySelection() {
        // 2026-11-16 is Monday -> MON,WED,FRI includes start date
        val fromMonday = RecurrencePattern.CUSTOM_DAYS.expandTimeBlockDates(
            baseIsoDate = "2026-11-16",
            occurrences = 4,
            recurrenceDays = "MON,WED,FRI",
        )
        assertEquals(
            listOf("2026-11-16", "2026-11-18", "2026-11-20", "2026-11-23"),
            fromMonday,
        )

        // 2026-11-17 is Tuesday -> MON,WED,FRI skips Tuesday and starts on Wednesday
        val fromTuesday = RecurrencePattern.CUSTOM_DAYS.expandTimeBlockDates(
            baseIsoDate = "2026-11-17",
            occurrences = 3,
            recurrenceDays = "MON,WED,FRI",
        )
        assertEquals(
            listOf("2026-11-18", "2026-11-20", "2026-11-23"),
            fromTuesday,
        )

        // Empty selection is handled safely without crashing
        val emptySelection = RecurrencePattern.CUSTOM_DAYS.expandTimeBlockDates(
            baseIsoDate = "2026-11-16",
            occurrences = 3,
            recurrenceDays = "",
        )
        assertTrue(emptySelection.isEmpty())
    }

    @Test
    fun multiWeekIntervals_expandAcrossMonthAndYearBoundaries() {
        val every4Weeks = RecurrencePattern.EVERY_4_WEEKS.expandTimeBlockDates(
            baseIsoDate = "2026-12-14",
            occurrences = 3,
        )
        assertEquals(
            listOf("2026-12-14", "2027-01-11", "2027-02-08"),
            every4Weeks,
        )

        val every8Weeks = RecurrencePattern.EVERY_8_WEEKS.expandTimeBlockDates(
            baseIsoDate = "2024-02-26",
            occurrences = 2,
        )
        assertEquals(
            listOf("2024-02-26", "2024-04-22"),
            every8Weeks,
        )
    }

    @Test
    fun nextTaskOccurrenceDate_isConsistentWithExpandDatesForAllPatterns() {
        val customDays = "TUE,THU"
        val expanded = RecurrencePattern.CUSTOM_DAYS.expandTimeBlockDates(
            baseIsoDate = "2026-11-17", // Tuesday
            occurrences = 4,
            recurrenceDays = customDays,
        )
        var cursor: String? = expanded.first()
        for (idx in 1 until expanded.size) {
            cursor = RecurrencePattern.CUSTOM_DAYS.nextTaskOccurrenceDate(cursor!!, customDays)
            assertEquals(expanded[idx], cursor)
        }

        assertNull(RecurrencePattern.CUSTOM_DAYS.nextTaskOccurrenceDate("2026-11-17", null))
        assertEquals(
            "2027-01-11",
            RecurrencePattern.EVERY_4_WEEKS.nextTaskOccurrenceDate("2026-12-14"),
        )
        assertEquals(
            "2027-02-08",
            RecurrencePattern.EVERY_8_WEEKS.nextTaskOccurrenceDate("2026-12-14"),
        )

        val task = Task(
            id = "task-1",
            title = "Upper Body Workout",
            deadlineDate = "2026-11-16", // Monday
            recurrencePattern = RecurrencePattern.CUSTOM_DAYS,
            recurrenceDays = "MON,WED,FRI",
            lifeDomainId = "dom-health",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        val nextTask = task.nextRecurringInstance(
            newId = "task-2",
            fallbackBaseIsoDate = "2026-11-16",
            nowMillis = 2000L,
        )
        assertEquals("2026-11-18", nextTask?.deadlineDate)
        assertEquals("MON,WED,FRI", nextTask?.recurrenceDays)
        assertEquals("dom-health", nextTask?.lifeDomainId)
    }
}
