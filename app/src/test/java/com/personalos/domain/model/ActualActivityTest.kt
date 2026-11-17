package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ActualActivityTest {
    @Test
    fun spontaneous_createsUnlinkedActivityWithNormalizedFields() {
        val activity = ActualActivity.spontaneous(
            name = "  Evening Walk  ",
            date = "2026-11-17",
            durationMillis = 2_700_000L,
            zoneId = "Asia/Makassar",
            nowMillis = 10_000L,
            category = "  Wellbeing ",
            note = "   ",
            id = "act-1",
        )

        assertEquals("Evening Walk", activity.name)
        assertEquals(45L, activity.durationMinutes)
        assertNull(activity.timeBlockId)
        assertEquals("Wellbeing", activity.category)
        assertNull(activity.note)
    }

    @Test
    fun validation_rejectsInvalidDurationsAndTimestamps() {
        assertThrows(IllegalArgumentException::class.java) {
            ActualActivity.spontaneous(
                name = "Run",
                date = "2026-11-17",
                durationMillis = 0L,
                zoneId = "UTC",
                nowMillis = 1_000L,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ActualActivity(
                id = "act-2",
                name = "Reading",
                date = "2026-11-17",
                durationMillis = 1_800_000L,
                startAt = 5_000L,
                endAt = 4_000L,
                zoneId = "UTC",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            )
        }
    }
}
