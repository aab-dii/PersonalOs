package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.format.DateTimeParseException

class EventTest {
    @Test
    fun validation_rejectsInvalidEventFields() {
        assertThrows(IllegalArgumentException::class.java) {
            sampleEvent(title = "  ")
        }
        assertThrows(DateTimeParseException::class.java) {
            sampleEvent(date = "2026/11/17")
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleEvent(startAt = 2_000L, endAt = 2_000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleEvent(createdAt = 5_000L, updatedAt = 4_000L)
        }
    }

    @Test
    fun cancelAndReschedule_followEventSemantics() {
        val event = sampleEvent()
        val cancelled = event.cancel(nowMillis = 2_000L)
        assertEquals(EventStatus.CANCELLED, cancelled.status)
        assertSame(cancelled, cancelled.cancel(nowMillis = 3_000L))

        val rescheduled = cancelled.reschedule(
            newDate = "2026-11-18",
            newStartAt = 10_000L,
            newEndAt = 15_000L,
            nowMillis = 4_000L,
        )
        assertEquals(EventStatus.SCHEDULED, rescheduled.status)
        assertEquals("2026-11-18", rescheduled.date)
        assertEquals(10_000L, rescheduled.startAt)
        assertEquals(15_000L, rescheduled.endAt)
    }

    private fun sampleEvent(
        id: String = "ev-1",
        title: String = "Doctor Appointment",
        date: String = "2026-11-17",
        startAt: Long = 1_000L,
        endAt: Long = 5_000L,
        createdAt: Long = 1_000L,
        updatedAt: Long = 1_000L,
    ): Event = Event(
        id = id,
        title = title,
        date = date,
        startAt = startAt,
        endAt = endAt,
        zoneId = "Asia/Makassar",
        status = EventStatus.SCHEDULED,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
