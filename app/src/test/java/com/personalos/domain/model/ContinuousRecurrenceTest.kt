package com.personalos.domain.model

import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeTimeBlockRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinuousRecurrenceTest {

    @Test
    fun expandRollingDates_coversAllCadencesAnchorAlignmentCatchUpExclusionsAndEndDate() {
        val daily = TimeBlockSeries(
            id = "s-daily",
            title = "Read",
            startTime = "07:00",
            endTime = "07:30",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.DAILY,
            anchorDate = "2026-11-01",
            excludedDates = setOf("2026-11-23"),
            endDate = "2026-11-26",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        // App closed for weeks -> starts from 2026-11-22 without backfilling Nov 1..21, respects excluded & endDate
        assertEquals(
            listOf("2026-11-22", "2026-11-24", "2026-11-25", "2026-11-26"),
            TimeBlockSeriesHelper.expandRollingDates(daily, fromDate = "2026-11-22", upToDate = "2026-12-20"),
        )

        val weekdays = TimeBlockSeries(
            id = "s-wd",
            title = "Standup",
            startTime = "09:00",
            endTime = "09:15",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.WEEKDAYS,
            anchorDate = "2026-11-20",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        // 2026-11-20 Fri, skips 21 Sat & 22 Sun
        assertEquals(
            listOf("2026-11-20", "2026-11-23", "2026-11-24"),
            TimeBlockSeriesHelper.expandRollingDates(weekdays, fromDate = "2026-11-20", upToDate = "2026-11-24"),
        )

        val weekly = TimeBlockSeries(
            id = "s-weekly",
            title = "Weekly Review",
            startTime = "18:00",
            endTime = "19:00",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.WEEKLY,
            anchorDate = "2026-11-02", // Monday
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        // Resumes on Monday 2026-11-23 when opening app on Sunday 2026-11-22
        assertEquals(
            listOf("2026-11-23", "2026-11-30", "2026-12-07", "2026-12-14"),
            TimeBlockSeriesHelper.expandRollingDates(weekly, fromDate = "2026-11-22", upToDate = "2026-12-15"),
        )

        val every4Weeks = TimeBlockSeries(
            id = "s-4w",
            title = "Deep Audit",
            startTime = "10:00",
            endTime = "11:00",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.EVERY_4_WEEKS,
            anchorDate = "2026-01-01",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        // Aligned to 2026-01-01 + 12*4w = 2026-12-03, and generates at least 2 upcoming occurrences
        assertEquals(
            listOf("2026-12-03", "2026-12-31"),
            TimeBlockSeriesHelper.expandRollingDates(every4Weeks, fromDate = "2026-11-22", upToDate = "2026-12-20"),
        )

        val every8Weeks = TimeBlockSeries(
            id = "s-8w",
            title = "Dental Check",
            startTime = "10:00",
            endTime = "11:00",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.EVERY_8_WEEKS,
            anchorDate = "2026-11-16",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        assertEquals(
            listOf("2026-11-16", "2027-01-11"),
            TimeBlockSeriesHelper.expandRollingDates(every8Weeks, fromDate = "2026-11-16", upToDate = "2026-12-14"),
        )

        val inactive = daily.copy(isActive = false, endDate = null)
        assertTrue(TimeBlockSeriesHelper.expandRollingDates(inactive, "2026-11-22", "2026-12-20").isEmpty())
    }

    @Test
    fun lifecycleAndRollingRepository_handlesIdempotencyRescheduleExclusionsEditAndTermination() = runTest {
        val activityRepo = FakeActualActivityRepository()
        val timeBlockRepo = FakeTimeBlockRepository(activityRepo)

        val (series, initialBlocks) = TimeBlockSeriesHelper.buildSeriesAndInitialBlocks(
            title = "Morning Run",
            baseDate = "2026-11-16",
            startHm = "06:30",
            endHm = "07:00",
            zoneId = "UTC",
            lifeDomainId = "dom-health",
            recurrence = RecurrencePattern.CUSTOM_DAYS,
            recurrenceDays = "MON,WED,FRI",
            nowMillis = 1000L,
        )
        requireNotNull(series)
        timeBlockRepo.createRecurringSeries(series, initialBlocks)

        // Concurrent rolling calls + repeated idempotent calls produce 0 duplicates
        val concurrentCounts = listOf(
            async { timeBlockRepo.ensureRollingSeriesGenerated("2026-11-16", nowMillis = 1500L) },
            async { timeBlockRepo.ensureRollingSeriesGenerated("2026-11-16", nowMillis = 1500L) },
        ).awaitAll()
        assertEquals(listOf(0, 0), concurrentCounts)

        // Complete Monday 2026-11-16 -> ActualActivity created
        val monBlock = timeBlockRepo.getBySeriesId(series.id).first { it.date == "2026-11-16" }
        val act = timeBlockRepo.completeTimeBlock(monBlock.id, 2000L)

        // Individually reschedule Wednesday 2026-11-18 -> 2026-11-19 (Thursday); seriesOccurrenceDate stays 2026-11-18
        val wedBlock = timeBlockRepo.getBySeriesId(series.id).first { it.date == "2026-11-18" }
        val rescheduledWed = wedBlock.reschedule(
            newDate = "2026-11-19",
            newStartAt = wedBlock.startAt + 86_400_000L,
            newEndAt = wedBlock.endAt + 86_400_000L,
            nowMillis = 2500L,
        )
        timeBlockRepo.upsert(rescheduledWed)
        assertEquals("2026-11-18", rescheduledWed.seriesOccurrenceDate)

        // Delete Friday 2026-11-20 only -> added to excludedDates
        val friBlock = timeBlockRepo.getBySeriesId(series.id).first { it.date == "2026-11-20" }
        timeBlockRepo.deleteById(friBlock.id, 2600L)
        assertTrue("2026-11-20" in timeBlockRepo.getSeriesById(series.id)!!.excludedDates)

        // Advancing time 4 weeks forward extends series WITHOUT re-creating 2026-11-18 or 2026-11-20
        val extended = timeBlockRepo.ensureRollingSeriesGenerated("2026-12-10", nowMillis = 3000L)
        assertTrue(extended > 0)
        val afterExtend = timeBlockRepo.getBySeriesId(series.id)
        assertEquals(1, afterExtend.count { it.seriesOccurrenceDate == "2026-11-18" && it.date == "2026-11-19" })
        assertFalse(afterExtend.any { it.seriesOccurrenceDate == "2026-11-20" })

        // Edit this & upcoming from 2026-11-23 with same cycle preserves anchorDate = 2026-11-16
        val monNext = afterExtend.first { it.seriesOccurrenceDate == "2026-11-23" }
        timeBlockRepo.updateSeriesAndUpcomingPlanned(
            pivotBlock = monNext,
            title = "Tempo Run",
            newPivotDate = "2026-11-23",
            startHm = "06:30",
            endHm = "07:15",
            taskId = null,
            lifeDomainId = "dom-health",
            note = null,
            recurrence = RecurrencePattern.CUSTOM_DAYS,
            recurrenceDays = "MON,WED,FRI",
            nowMillis = 3500L,
        )
        assertEquals("2026-11-16", timeBlockRepo.getSeriesById(series.id)!!.anchorDate)
        // Rescheduled 2026-11-18 (< pivot) and completed 2026-11-16 remain intact
        assertEquals(TimeBlockStatus.COMPLETED, timeBlockRepo.getById(monBlock.id)?.status)
        assertEquals("2026-11-19", timeBlockRepo.getById(wedBlock.id)?.date)

        // Delete this & upcoming from 2026-11-30 sets endDate = 2026-11-29 and prevents future regeneration
        timeBlockRepo.deleteThisAndUpcomingPlanned(series.id, "2026-11-30", 4000L)
        assertEquals("2026-11-29", timeBlockRepo.getSeriesById(series.id)?.endDate)
        assertEquals(0, timeBlockRepo.ensureRollingSeriesGenerated("2026-12-05", nowMillis = 4500L))

        // Delete all planned sets isActive = false and leaves COMPLETED + ActualActivity untouched
        timeBlockRepo.deleteAllPlannedInSeries(series.id, 5000L)
        assertFalse(timeBlockRepo.getSeriesById(series.id)!!.isActive)
        assertNotNull(timeBlockRepo.getById(monBlock.id))
        assertNotNull(activityRepo.getById(act.id))
        assertEquals(0, timeBlockRepo.ensureRollingSeriesGenerated("2026-12-10", nowMillis = 5500L))

        // Legacy v9 series without metadata row never spawns new occurrences on rolling triggers
        val legacyBlock = TimeBlock(
            id = "tb-legacy",
            title = "Legacy Weekly",
            date = "2026-11-16",
            startAt = 10_000L,
            endAt = 20_000L,
            zoneId = "UTC",
            seriesId = "legacy-ser-9",
            seriesOccurrenceDate = "2026-11-16",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        timeBlockRepo.upsert(legacyBlock)
        assertEquals(0, timeBlockRepo.ensureRollingSeriesGenerated("2026-12-10", nowMillis = 6000L))
        assertEquals(1, timeBlockRepo.getBySeriesId("legacy-ser-9").size)
    }
}
