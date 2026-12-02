package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.format.DateTimeParseException

class TaskDomainTest {
    @Test
    fun taskValidation_rejectsBlankTitleAndInvalidDeadline() {
        assertThrows(IllegalArgumentException::class.java) {
            Task(id = "t-1", title = "  ", createdAt = 1_000L, updatedAt = 1_000L)
        }
        assertThrows(DateTimeParseException::class.java) {
            Task(
                id = "t-1",
                title = "Ship feature",
                deadlineDate = "17/11/2026",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            )
        }
    }

    @Test
    fun taskStatusAndArchival_updateStateCleanly() {
        val task = Task(
            id = "t-1",
            title = "Write tests",
            priority = TaskPriority.HIGH,
            deadlineDate = "2026-11-20",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )

        val inProgress = task.updateStatus(TaskStatus.IN_PROGRESS, nowMillis = 2_000L)
        assertEquals(TaskStatus.IN_PROGRESS, inProgress.status)
        assertEquals(2_000L, inProgress.updatedAt)

        val completed = inProgress.updateStatus(TaskStatus.COMPLETED, nowMillis = 3_000L)
        assertEquals(TaskStatus.COMPLETED, completed.status)

        val archived = completed.archive(nowMillis = 4_000L)
        assertTrue(archived.isArchived)
        assertEquals(4_000L, archived.archivedAt)

        val unarchived = archived.unarchive(nowMillis = 5_000L)
        assertFalse(unarchived.isArchived)
        assertNull(unarchived.archivedAt)
    }

    @Test
    fun recurrencePattern_expandsTimeBlockDatesAndComputesNextTaskInstance() {
        val dailyDates = RecurrencePattern.DAILY.expandTimeBlockDates("2026-11-19", occurrences = 3)
        assertEquals(listOf("2026-11-19", "2026-11-20", "2026-11-21"), dailyDates)

        // 2026-11-20 is Friday -> Weekdays expands Fri, Mon, Tue
        val weekdayDates = RecurrencePattern.WEEKDAYS.expandTimeBlockDates("2026-11-20", occurrences = 3)
        assertEquals(listOf("2026-11-20", "2026-11-23", "2026-11-24"), weekdayDates)

        val monWedDates = RecurrencePattern.expandDaysOfWeek(
            baseIsoDate = "2026-11-19", // Thursday
            daysOfWeek = listOf("MON", "WED"),
            repeatCount = 2,
        )
        assertEquals(listOf("2026-11-23", "2026-11-25"), monWedDates)

        val recurringTask = Task(
            id = "t-rec",
            title = "Weekly Planning",
            priority = TaskPriority.HIGH,
            deadlineDate = "2026-11-20",
            recurrencePattern = RecurrencePattern.WEEKDAYS,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val next = recurringTask.nextRecurringInstance(
            newId = "t-rec-2",
            fallbackBaseIsoDate = "2026-11-20",
            nowMillis = 2_000L,
        )
        assertEquals("2026-11-23", next?.deadlineDate)
        assertEquals(TaskStatus.NOT_STARTED, next?.status)
        assertEquals(RecurrencePattern.WEEKDAYS, next?.recurrencePattern)
    }
}
