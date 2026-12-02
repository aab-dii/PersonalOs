package com.personalos.domain.model

import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SuggestedLifeDomains
import java.time.format.DateTimeParseException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class P3GrowthDomainTest {

    @Test
    fun suggestedLifeDomains_containsEightApprovedStarterDomains() {
        var counter = 0
        val domains = SuggestedLifeDomains.createStarterDomains(nowMillis = 1_000L) {
            "dom-${++counter}"
        }
        assertEquals(8, domains.size)
        assertEquals("Career & Professional", domains.first().name)
        assertEquals("Contribution & Legacy", domains.last().name)
        assertEquals(7, domains.last().sortOrder)
        assertTrue(domains.all { it.mission == null && it.description == null })
    }

    @Test
    fun lifeDomain_storesSeparateMissionAndDescription() {
        val domain = LifeDomain(
            id = "dom-career",
            name = "Career & Professional",
            mission = "Build purposeful engineering systems",
            description = "Software craft, collaboration, and career growth",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertEquals("Build purposeful engineering systems", domain.mission)
        assertEquals("Software craft, collaboration, and career growth", domain.description)
    }

    @Test
    fun lifeDomainArchiveAndUnarchive_preservesNonDestructiveMetadata() {
        val domain = LifeDomain(
            id = "dom-1",
            name = "Wellbeing",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val archived = domain.archive(2_000L)
        assertTrue(archived.isArchived)
        assertEquals(2_000L, archived.archivedAt)

        val restored = archived.unarchive(3_000L)
        assertFalse(restored.isArchived)
        assertNull(restored.archivedAt)
    }

    @Test
    fun goalWithMilestones_computesFractionAndAllowsOptionalLifeDomain() {
        val goal = Goal(
            id = "goal-1",
            title = "Build Personal OS MVP",
            lifeDomainId = null, // Flexible by design
            status = GoalStatus.ACTIVE,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val m1 = Milestone(
            id = "ms-1",
            goalId = "goal-1",
            title = "Ship P2",
            isCompleted = true,
            completedAt = 2_000L,
            sortOrder = 0,
            createdAt = 1_000L,
            updatedAt = 2_000L,
        )
        val m2 = Milestone(
            id = "ms-2",
            goalId = "goal-1",
            title = "Ship P3",
            isCompleted = false,
            sortOrder = 1,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val aggregate = GoalWithMilestones(goal, listOf(m1, m2))
        assertEquals(1, aggregate.completedCount)
        assertEquals(2, aggregate.totalCount)
        assertEquals(0.5f, aggregate.progressFraction, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun learningItem_rejectsOutOfRangeProgress() {
        LearningItem(
            id = "learn-1",
            topic = "Room Migrations",
            status = LearningStatus.IN_PROGRESS,
            progressPercent = 120,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
    }

    @Test(expected = DateTimeParseException::class)
    fun reflectionEntry_rejectsInvalidIsoDate() {
        ReflectionEntry(
            id = "ref-1",
            date = "17-11-2026",
            templateType = ReflectionTemplateType.DAILY_REFLECTION,
            title = "Evening Check-in",
            responseContent = "Steady focus.",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
    }
}
