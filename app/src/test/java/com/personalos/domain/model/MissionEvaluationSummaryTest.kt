package com.personalos.domain.model

import com.personalos.domain.model.growth.LifeDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionEvaluationSummaryTest {

    @Test
    fun create_aggregatesActualVsPlannedByMissionUnassignedAndArchivedAcrossDateRange() {
        val career = LifeDomain(
            id = "dom-career",
            name = "Career & Professional",
            mission = "Build deep expertise",
            createdAt = 1000L,
            updatedAt = 1000L,
        )
        val archivedHealth = LifeDomain(
            id = "dom-health",
            name = "Health",
            mission = "Stay strong",
            isArchived = true,
            archivedAt = 2000L,
            createdAt = 1000L,
            updatedAt = 2000L,
        )

        val blocks = listOf(
            // Planned & completed in range (60m)
            TimeBlock(
                id = "tb-1",
                title = "CPNS Practice",
                date = "2026-11-17",
                startAt = 1_000_000L,
                endAt = 1_000_000L + 60 * 60_000L,
                zoneId = "UTC",
                status = TimeBlockStatus.COMPLETED,
                lifeDomainId = career.id,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
            // Planned only (incomplete, 30m) -> counts toward Planned, NOT Actual
            TimeBlock(
                id = "tb-2",
                title = "Mock Test",
                date = "2026-11-18",
                startAt = 2_000_000L,
                endAt = 2_000_000L + 30 * 60_000L,
                zoneId = "UTC",
                status = TimeBlockStatus.PLANNED,
                lifeDomainId = career.id,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
            // Cancelled (45m) -> excluded from both Planned and Actual
            TimeBlock(
                id = "tb-3",
                title = "Cancelled Session",
                date = "2026-11-18",
                startAt = 3_000_000L,
                endAt = 3_000_000L + 45 * 60_000L,
                zoneId = "UTC",
                status = TimeBlockStatus.CANCELLED,
                lifeDomainId = career.id,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
        )

        val activities = listOf(
            ActualActivity(
                id = "act-1",
                name = "CPNS Practice",
                date = "2026-11-17",
                durationMillis = 60 * 60_000L,
                zoneId = "UTC",
                lifeDomainId = career.id,
                timeBlockId = "tb-1",
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
            ActualActivity(
                id = "act-2",
                name = "Run",
                date = "2026-11-19",
                durationMillis = 30 * 60_000L,
                zoneId = "UTC",
                lifeDomainId = archivedHealth.id,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
            ActualActivity(
                id = "act-3",
                name = "Errands",
                date = "2026-11-20",
                durationMillis = 30 * 60_000L,
                zoneId = "UTC",
                lifeDomainId = null,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
            // Outside date range -> excluded
            ActualActivity(
                id = "act-out",
                name = "Old Study",
                date = "2026-11-01",
                durationMillis = 120 * 60_000L,
                zoneId = "UTC",
                lifeDomainId = career.id,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
        )

        val summary = MissionEvaluationSummary.create(
            startDate = "2026-11-16",
            endDate = "2026-11-22",
            domains = listOf(career, archivedHealth),
            timeBlocks = blocks,
            actualActivities = activities,
        )

        assertEquals(120L, summary.totalActualMinutes)
        assertEquals(90L, summary.totalPlannedMinutes)
        assertEquals(3, summary.totalCompletedActivities)

        val careerItem = summary.missionBreakdown.first { it.lifeDomainId == career.id }
        assertEquals(60L, careerItem.actualMinutes)
        assertEquals(90L, careerItem.plannedMinutes)
        assertEquals(1, careerItem.completedActivityCount)
        assertEquals(50, careerItem.shareOfActualPercent)

        val archivedItem = summary.missionBreakdown.first { it.lifeDomainId == archivedHealth.id }
        assertTrue(archivedItem.isArchived)
        assertEquals("Health (Archived)", archivedItem.domainName)
        assertEquals(30L, archivedItem.actualMinutes)
        assertEquals(25, archivedItem.shareOfActualPercent)

        val unassignedItem = summary.missionBreakdown.first { it.lifeDomainId == null }
        assertTrue(unassignedItem.isUnassigned)
        assertEquals("Unassigned", unassignedItem.domainName)
        assertEquals(30L, unassignedItem.actualMinutes)
        assertEquals(25, unassignedItem.shareOfActualPercent)
    }
}
