package com.personalos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyRecapSummaryTest {
    @Test
    fun create_aggregatesPlannedBlocksEventsActualActivitiesAndHabitsAccurately() {
        val date = "2026-11-17"
        val blocks = listOf(
            TimeBlock(
                id = "tb-1",
                title = "Deep Work",
                date = date,
                startAt = 1_000L,
                endAt = 3_601_000L, // 60 min
                zoneId = "Asia/Makassar",
                status = TimeBlockStatus.COMPLETED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            TimeBlock(
                id = "tb-2",
                title = "Reading",
                date = date,
                startAt = 4_000_000L,
                endAt = 5_800_000L, // 30 min
                zoneId = "Asia/Makassar",
                status = TimeBlockStatus.PLANNED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            TimeBlock(
                id = "tb-3",
                title = "Admin",
                date = date,
                startAt = 6_000_000L,
                endAt = 7_800_000L, // 30 min
                zoneId = "Asia/Makassar",
                status = TimeBlockStatus.SKIPPED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            TimeBlock(
                id = "tb-4",
                title = "Cancelled Block",
                date = date,
                startAt = 8_000_000L,
                endAt = 9_800_000L, // 30 min excluded from plannedMinutes
                zoneId = "Asia/Makassar",
                status = TimeBlockStatus.CANCELLED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        val events = listOf(
            Event(
                id = "ev-1",
                title = "Sync",
                date = date,
                startAt = 1_000L,
                endAt = 2_000L,
                zoneId = "Asia/Makassar",
                status = EventStatus.SCHEDULED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            Event(
                id = "ev-2",
                title = "Cancelled Sync",
                date = date,
                startAt = 1_000L,
                endAt = 2_000L,
                zoneId = "Asia/Makassar",
                status = EventStatus.CANCELLED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        val activities = listOf(
            ActualActivity(
                id = "act-1",
                name = "Deep Work",
                date = date,
                durationMillis = 3_600_000L, // 60 min
                zoneId = "Asia/Makassar",
                timeBlockId = "tb-1",
                createdAt = 2_000L,
                updatedAt = 2_000L,
            ),
            ActualActivity.spontaneous(
                name = "Evening Walk",
                date = date,
                durationMillis = 1_500_000L, // 25 min
                zoneId = "Asia/Makassar",
                nowMillis = 3_000L,
                id = "act-2",
            ),
        )
        val habits = listOf(
            Habit(
                id = "hab-1",
                name = "Water",
                trackingType = HabitTrackingType.QUANTITY,
                frequency = HabitFrequency.DAILY,
                unit = "glasses",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            Habit(
                id = "hab-2",
                name = "Journal",
                trackingType = HabitTrackingType.BINARY,
                frequency = HabitFrequency.DAILY,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        val logs = listOf(
            HabitLog(
                id = "log-1",
                habitId = "hab-1",
                targetHistoryId = "th-1",
                date = date,
                recordedValue = 8.0,
                isCompleted = true,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            HabitLog(
                id = "log-2",
                habitId = "hab-2",
                targetHistoryId = "th-2",
                date = date,
                recordedValue = 0.0,
                isCompleted = false,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )

        val summary = DailyRecapSummary.create(
            date = date,
            timeBlocks = blocks,
            events = events,
            actualActivities = activities,
            activeHabits = habits,
            habitLogsForDate = logs,
        )

        assertEquals(4, summary.plannedBlockCount)
        assertEquals(1, summary.completedBlockCount)
        assertEquals(1, summary.pendingBlockCount)
        assertEquals(1, summary.skippedBlockCount)
        assertEquals(1, summary.cancelledBlockCount)
        assertEquals(120L, summary.plannedMinutes)
        assertEquals(85L, summary.actualMinutes)
        assertEquals(1, summary.plannedDerivedActivityCount)
        assertEquals(1, summary.spontaneousActivityCount)
        assertEquals(1, summary.scheduledEventCount)
        assertEquals(2, summary.activeHabitCount)
        assertEquals(1, summary.completedHabitCount)
    }
}
