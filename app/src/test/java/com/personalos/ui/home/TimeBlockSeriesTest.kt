package com.personalos.ui.home

import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeTimeBlockRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBlockSeriesTest {

    @Test
    fun seriesUpdateAndDelete_preserveCompletedSkippedHistoricalAndActualActivityRecords() = runTest {
        val activityRepo = FakeActualActivityRepository()
        val timeBlockRepo = FakeTimeBlockRepository(activityRepo)

        val initialSeries = TimeBlockSeriesHelper.buildSeriesBlocks(
            title = "Upper Body Workout",
            baseDate = "2026-11-16",
            startHm = "07:00",
            endHm = "08:00",
            zoneId = "UTC",
            taskId = "task-workout",
            lifeDomainId = "dom-health",
            note = "Push-up 4x12",
            recurrence = RecurrencePattern.CUSTOM_DAYS,
            recurrenceDays = "MON,WED,FRI",
            nowMillis = 1000L,
        )
        assertEquals(13, initialSeries.size)
        val seriesId = initialSeries.first().seriesId
        assertNotNull(seriesId)
        timeBlockRepo.createSeries(initialSeries)

        // Complete Monday (2026-11-16) and skip Wednesday (2026-11-18)
        val mondayBlock = initialSeries[0]
        val wednesdayBlock = initialSeries[1]
        val fridayBlock = initialSeries[2]
        val loggedActivity = timeBlockRepo.completeTimeBlock(mondayBlock.id, 2000L)
        timeBlockRepo.updateStatus(wednesdayBlock.id, TimeBlockStatus.SKIPPED, 2500L)

        // Edit this & upcoming planned from Friday (2026-11-20)
        val replacement = TimeBlockSeriesHelper.buildSeriesBlocks(
            title = "Strength & Conditioning",
            baseDate = "2026-11-20",
            startHm = "08:00",
            endHm = "09:00",
            zoneId = "UTC",
            taskId = "task-workout",
            lifeDomainId = "dom-health",
            note = "Updated plan",
            recurrence = RecurrencePattern.WEEKLY,
            recurrenceDays = null,
            existingSeriesId = seriesId,
            nowMillis = 3000L,
        )
        timeBlockRepo.updateThisAndUpcomingPlanned(
            seriesId = seriesId!!,
            pivotDate = fridayBlock.date,
            replacementBlocks = replacement,
        )

        val afterEdit = timeBlockRepo.getBySeriesId(seriesId)
        // Monday (COMPLETED) and Wednesday (SKIPPED) remain untouched + 5 replacement WEEKLY blocks (28-day horizon)
        assertEquals(7, afterEdit.size)
        assertEquals(TimeBlockStatus.COMPLETED, afterEdit.first { it.id == mondayBlock.id }.status)
        assertEquals(TimeBlockStatus.SKIPPED, afterEdit.first { it.id == wednesdayBlock.id }.status)
        assertTrue(afterEdit.any { it.date == "2026-11-20" && it.title == "Strength & Conditioning" })
        assertEquals("dom-health", afterEdit.last().lifeDomainId)
        assertEquals("task-workout", afterEdit.last().taskId)

        // ActualActivity created from Monday remains intact
        assertNotNull(activityRepo.getById(loggedActivity.id))
        assertEquals("Upper Body Workout", activityRepo.getById(loggedActivity.id)?.name)

        // Delete upcoming planned from 2026-11-27 -> preserves 2026-11-20 PLANNED, COMPLETED, SKIPPED
        val deletedUpcoming = timeBlockRepo.deleteThisAndUpcomingPlanned(seriesId, "2026-11-27")
        assertEquals(4, deletedUpcoming)
        val afterPartialDelete = timeBlockRepo.getBySeriesId(seriesId)
        assertEquals(3, afterPartialDelete.size)

        // Delete all planned in series -> preserves COMPLETED and SKIPPED
        val deletedAllPlanned = timeBlockRepo.deleteAllPlannedInSeries(seriesId)
        assertEquals(1, deletedAllPlanned)
        val remaining = timeBlockRepo.getBySeriesId(seriesId)
        assertEquals(2, remaining.size)
        assertNotNull(activityRepo.getById(loggedActivity.id))
    }
}
