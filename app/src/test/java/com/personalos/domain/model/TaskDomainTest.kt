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
}
