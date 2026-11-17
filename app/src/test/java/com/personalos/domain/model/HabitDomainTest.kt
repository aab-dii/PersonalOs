package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitDomainTest {
    @Test
    fun resolveEffectiveTarget_picksLatestSnapshotOnOrBeforeDateAndHandlesBackdatedLogs() {
        val t1 = HabitTargetHistory(
            id = "th-1",
            habitId = "hab-1",
            targetValue = 2.0,
            frequency = HabitFrequency.DAILY,
            unit = "L",
            effectiveFrom = "2026-11-10",
            createdAt = 1_000L,
        )
        val t2SameDayUpdated = HabitTargetHistory(
            id = "th-2",
            habitId = "hab-1",
            targetValue = 2.5,
            frequency = HabitFrequency.DAILY,
            unit = "L",
            effectiveFrom = "2026-11-10",
            createdAt = 2_000L,
        )
        val t3 = HabitTargetHistory(
            id = "th-3",
            habitId = "hab-1",
            targetValue = 3.0,
            frequency = HabitFrequency.DAILY,
            unit = "L",
            effectiveFrom = "2026-11-15",
            createdAt = 3_000L,
        )

        val history = listOf(t3, t1, t2SameDayUpdated)

        assertEquals(t2SameDayUpdated, HabitTargetHistory.resolveEffectiveTarget(history, "2026-11-10"))
        assertEquals(t2SameDayUpdated, HabitTargetHistory.resolveEffectiveTarget(history, "2026-11-14"))
        assertEquals(t3, HabitTargetHistory.resolveEffectiveTarget(history, "2026-11-15"))
        assertEquals(t3, HabitTargetHistory.resolveEffectiveTarget(history, "2026-11-20"))
        // Backdated prior to earliest snapshot falls back to earliest snapshot
        assertEquals(t1, HabitTargetHistory.resolveEffectiveTarget(history, "2026-11-05"))
        assertNull(HabitTargetHistory.resolveEffectiveTarget(emptyList(), "2026-11-17"))
    }

    @Test
    fun habitArchiveAndValidation_behavePredictably() {
        val habit = Habit(
            id = "hab-1",
            name = "Morning Meditation",
            trackingType = HabitTrackingType.DURATION,
            frequency = HabitFrequency.DAILY,
            unit = "minutes",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFalse(habit.isArchived)

        val archived = habit.archive(nowMillis = 5_000L)
        assertTrue(archived.isArchived)
        assertEquals(5_000L, archived.archivedAt)

        val unarchived = archived.unarchive(nowMillis = 6_000L)
        assertFalse(unarchived.isArchived)
        assertNull(unarchived.archivedAt)

        assertThrows(IllegalArgumentException::class.java) {
            habit.copy(name = "  ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            HabitLog(
                id = "log-1",
                habitId = "hab-1",
                targetHistoryId = "th-1",
                date = "2026-11-17",
                recordedValue = -1.0,
                isCompleted = false,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            )
        }
    }
}
