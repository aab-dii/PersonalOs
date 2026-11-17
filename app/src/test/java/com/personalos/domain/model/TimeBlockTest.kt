package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.ZoneId
import java.time.format.DateTimeParseException

class TimeBlockTest {
    @Test
    fun duration_computesMillisAndMinutesAccurately() {
        val block = sampleTimeBlock(startAt = 1_794_900_000_000L, endAt = 1_794_905_400_000L)

        assertEquals(5_400_000L, block.durationMillis)
        assertEquals(90L, block.durationMinutes)
    }

    @Test
    fun validation_rejectsInvalidFields() {
        assertThrows(IllegalArgumentException::class.java) {
            sampleTimeBlock(title = "   ")
        }
        assertThrows(DateTimeParseException::class.java) {
            sampleTimeBlock(date = "17-11-2026")
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleTimeBlock(startAt = 2000L, endAt = 2000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleTimeBlock(startAt = 3000L, endAt = 2000L)
        }
        assertThrows(Exception::class.java) {
            ZoneId.of("Invalid/Timezone")
        }
        assertThrows(Exception::class.java) {
            sampleTimeBlock(zoneId = "Invalid/Timezone")
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleTimeBlock(createdAt = 5000L, updatedAt = 4000L)
        }
    }

    @Test
    fun statusTransitions_enforceDomainRulesAndIdempotency() {
        val planned = sampleTimeBlock(status = TimeBlockStatus.PLANNED)

        val completed = planned.markCompleted(nowMillis = 2_000L)
        assertEquals(TimeBlockStatus.COMPLETED, completed.status)
        assertEquals(2_000L, completed.updatedAt)

        // Repeated completion is idempotent and returns the same state
        val completedAgain = completed.markCompleted(nowMillis = 3_000L)
        assertSame(completed, completedAgain)

        // Completed cannot be skipped or cancelled
        assertThrows(IllegalStateException::class.java) {
            completed.markSkipped(nowMillis = 3_000L)
        }
        assertThrows(IllegalStateException::class.java) {
            completed.markCancelled(nowMillis = 3_000L)
        }

        val skipped = planned.markSkipped(nowMillis = 2_500L)
        assertEquals(TimeBlockStatus.SKIPPED, skipped.status)
        // A missed/skipped block can still be completed later
        val completedAfterSkip = skipped.markCompleted(nowMillis = 2_600L)
        assertEquals(TimeBlockStatus.COMPLETED, completedAfterSkip.status)

        val cancelled = planned.markCancelled(nowMillis = 2_700L)
        assertEquals(TimeBlockStatus.CANCELLED, cancelled.status)
        // Cancelled cannot be completed directly without rescheduling
        assertThrows(IllegalStateException::class.java) {
            cancelled.markCompleted(nowMillis = 2_800L)
        }
    }

    @Test
    fun reschedule_resetsNonCompletedBlockToPlannedWithNewSchedule() {
        val skipped = sampleTimeBlock(status = TimeBlockStatus.SKIPPED, updatedAt = 1_500L)
        val rescheduled = skipped.reschedule(
            newDate = "2026-11-18",
            newStartAt = 1_795_000_000_000L,
            newEndAt = 1_795_003_600_000L,
            newZoneId = "Asia/Jakarta",
            nowMillis = 2_500L,
        )

        assertEquals(TimeBlockStatus.PLANNED, rescheduled.status)
        assertEquals("2026-11-18", rescheduled.date)
        assertEquals(1_795_000_000_000L, rescheduled.startAt)
        assertEquals(1_795_003_600_000L, rescheduled.endAt)
        assertEquals("Asia/Jakarta", rescheduled.zoneId)
        assertEquals(2_500L, rescheduled.updatedAt)

        val completed = sampleTimeBlock(status = TimeBlockStatus.COMPLETED)
        assertThrows(IllegalStateException::class.java) {
            completed.reschedule(
                newDate = "2026-11-18",
                newStartAt = 1_795_000_000_000L,
                newEndAt = 1_795_003_600_000L,
                nowMillis = 3_000L,
            )
        }
    }

    private fun sampleTimeBlock(
        id: String = "tb-1",
        title: String = "Deep Work",
        date: String = "2026-11-17",
        startAt: Long = 1_794_900_000_000L,
        endAt: Long = 1_794_903_600_000L,
        zoneId: String = "Asia/Makassar",
        status: TimeBlockStatus = TimeBlockStatus.PLANNED,
        taskId: String? = null,
        habitId: String? = null,
        note: String? = null,
        createdAt: Long = 1_000L,
        updatedAt: Long = 1_000L,
    ): TimeBlock = TimeBlock(
        id = id,
        title = title,
        date = date,
        startAt = startAt,
        endAt = endAt,
        zoneId = zoneId,
        status = status,
        taskId = taskId,
        habitId = habitId,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
